package com.ecommerce.orders.service;

import com.ecommerce.orders.config.OrderProperties;
import com.ecommerce.orders.dto.request.CheckoutItemRequest;
import com.ecommerce.orders.dto.request.CheckoutRequest;
import com.ecommerce.orders.dto.request.ConfirmPaymentRequest;
import com.ecommerce.orders.dto.response.OrderResponse;
import com.ecommerce.orders.entity.Order;
import com.ecommerce.orders.entity.OrderItem;
import com.ecommerce.orders.entity.SkuInventory;
import com.ecommerce.orders.enums.OrderStatus;
import com.ecommerce.orders.enums.OrderType;
import com.ecommerce.orders.exception.BadRequestException;
import com.ecommerce.orders.exception.ForbiddenOperationException;
import com.ecommerce.orders.exception.InvalidStateTransitionException;
import com.ecommerce.orders.exception.ResourceNotFoundException;
import com.ecommerce.orders.mapper.OrderMapper;
import com.ecommerce.orders.repository.OrderRepository;
import com.ecommerce.orders.util.OrderNumberGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final TrackingService trackingService;
    private final RequestIdentityService identityService;
    private final OrderMapper orderMapper;
    private final OrderProperties orderProperties;

    public OrderService(
            OrderRepository orderRepository,
            InventoryService inventoryService,
            TrackingService trackingService,
            RequestIdentityService identityService,
            OrderMapper orderMapper,
            OrderProperties orderProperties
    ) {
        this.orderRepository = orderRepository;
        this.inventoryService = inventoryService;
        this.trackingService = trackingService;
        this.identityService = identityService;
        this.orderMapper = orderMapper;
        this.orderProperties = orderProperties;
    }

    @Transactional
    public OrderResponse checkout(CheckoutRequest request, UserContext user) {
        OrderType orderType = resolveCheckoutOrderType(request.orderType(), user);

        // Merge duplicate SKU lines and sort by skuId for deadlock-free pessimistic locking
        TreeMap<Long, Integer> mergedQuantities = new TreeMap<>();
        for (CheckoutItemRequest item : request.items()) {
            mergedQuantities.merge(item.skuId(), item.quantity(), Integer::sum);
        }

        Map<Long, SkuInventory> lockedSkus = inventoryService.reserveStock(mergedQuantities);

        Order order = new Order();
        order.setUserId(user.userId());
        order.setOrderNumber(OrderNumberGenerator.nextOrderNumber());
        order.setOrderType(orderType);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setShippingAddress(request.shippingAddress());
        order.setNotes(request.notes());

        BigDecimal subtotal = ZERO;
        BigDecimal taxTotal = ZERO;

        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            SkuInventory sku = lockedSkus.get(entry.getKey());
            int qty = entry.getValue();

            BigDecimal unitPrice = resolveUnitPrice(sku, orderType, qty);
            OrderItem item = new OrderItem(sku.getProductId(), sku.getSkuId(), qty, unitPrice);
            order.addItem(item);

            subtotal = subtotal.add(item.getLineTotal());
            BigDecimal gstRate = unitPrice.compareTo(orderProperties.getGstPriceThreshold()) <= 0
                    ? orderProperties.getGstLowRate()
                    : orderProperties.getGstHighRate();
            BigDecimal lineTax = item.getLineTotal().multiply(gstRate).setScale(2, RoundingMode.HALF_UP);
            taxTotal = taxTotal.add(lineTax);
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        taxTotal = taxTotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(taxTotal).setScale(2, RoundingMode.HALF_UP);

        order.setSubtotal(subtotal);
        order.setTaxAmount(taxTotal);
        order.setTotalAmount(totalAmount);
        order.setAdvancePaid(ZERO);
        order.setBalanceDue(totalAmount);

        Order saved = orderRepository.save(order);

        trackingService.recordEvent(
                saved.getOrderId(),
                OrderStatus.PENDING_PAYMENT,
                "Order Desk",
                null,
                "Order created and stock reserved (" + saved.getOrderType() + ")",
                user.userId()
        );

        return orderMapper.toOrderResponse(saved, lockedSkus);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(UserContext user) {
        List<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(user.userId());
        return mapOrdersWithSkus(orders);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders(UserContext user) {
        identityService.requireAdmin(user);
        List<Order> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        return mapOrdersWithSkus(orders);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, UserContext user) {
        Order order = orderRepository.findWithItemsByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        identityService.requireOwnerOrAdmin(user, order.getUserId());

        Set<Long> skuIds = order.getItems().stream()
                .map(OrderItem::getSkuId)
                .collect(Collectors.toSet());
        Map<Long, SkuInventory> skuLookup = inventoryService.getSkuMap(skuIds);
        return orderMapper.toOrderResponse(order, skuLookup);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, UserContext user) {
        Order order = orderRepository.findWithItemsByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        identityService.requireOwnerOrAdmin(user, order.getUserId());

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || order.getAdvancePaid().compareTo(BigDecimal.ZERO) > 0) {
            throw new InvalidStateTransitionException(String.format(
                    "Order %s cannot be cancelled (status=%s, advancePaid=%s). Only unpaid PENDING_PAYMENT orders can be cancelled.",
                    order.getOrderNumber(), order.getStatus(), order.getAdvancePaid()
            ));
        }

        inventoryService.releaseStock(order.getItems());
        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);

        trackingService.recordEvent(
                saved.getOrderId(),
                OrderStatus.CANCELLED,
                "Order Desk",
                null,
                "Unpaid order cancelled and reserved stock released",
                user.userId()
        );

        Set<Long> skuIds = saved.getItems().stream().map(OrderItem::getSkuId).collect(Collectors.toSet());
        return orderMapper.toOrderResponse(saved, inventoryService.getSkuMap(skuIds));
    }

    @Transactional
    public OrderResponse confirmPayment(Long orderId, ConfirmPaymentRequest request, UserContext user) {
        Order order = orderRepository.findWithItemsByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        identityService.requireOwnerOrAdmin(user, order.getUserId());

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidStateTransitionException("Cannot record payment on a cancelled order");
        }
        if (order.getBalanceDue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidStateTransitionException("Order is already fully paid");
        }

        BigDecimal paymentAmount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (paymentAmount.compareTo(order.getBalanceDue()) > 0) {
            throw new BadRequestException(String.format(
                    "Payment amount %s exceeds balance due %s",
                    paymentAmount, order.getBalanceDue()
            ));
        }

        BigDecimal newAdvance = order.getAdvancePaid().add(paymentAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance = order.getTotalAmount().subtract(newAdvance).setScale(2, RoundingMode.HALF_UP);
        order.setAdvancePaid(newAdvance);
        order.setBalanceDue(newBalance);

        OrderStatus nextStatus;
        if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
            nextStatus = (order.getStatus() == OrderStatus.PENDING_PAYMENT || order.getStatus() == OrderStatus.PARTIALLY_PAID)
                    ? OrderStatus.CONFIRMED
                    : order.getStatus();
        } else {
            nextStatus = order.getStatus() == OrderStatus.PENDING_PAYMENT
                    ? OrderStatus.PARTIALLY_PAID
                    : order.getStatus();
        }
        order.setStatus(nextStatus);

        Order saved = orderRepository.save(order);

        String refNote = (request.paymentReference() != null && !request.paymentReference().isBlank())
                ? " (Ref: " + request.paymentReference().trim() + ")"
                : "";
        trackingService.recordEvent(
                saved.getOrderId(),
                nextStatus,
                "Billing & Payments",
                null,
                "Payment of " + paymentAmount + " confirmed" + refNote + ". Balance due: " + newBalance,
                user.userId()
        );

        Set<Long> skuIds = saved.getItems().stream().map(OrderItem::getSkuId).collect(Collectors.toSet());
        return orderMapper.toOrderResponse(saved, inventoryService.getSkuMap(skuIds));
    }

    private OrderType resolveCheckoutOrderType(OrderType requested, UserContext user) {
        OrderType resolved = requested != null ? requested : (user.isB2B() ? OrderType.B2B_STOCK : OrderType.B2C_RETAIL);
        if (resolved == OrderType.B2B_CUSTOM) {
            throw new BadRequestException("Custom manufacturing orders must be submitted through the RFQ workflow (/api/rfq)");
        }
        if (resolved == OrderType.B2B_STOCK && !user.isB2B() && !user.isAdmin()) {
            throw new ForbiddenOperationException("B2B role is required to place B2B_STOCK wholesale orders");
        }
        return resolved;
    }

    private BigDecimal resolveUnitPrice(SkuInventory sku, OrderType orderType, int quantity) {
        if (orderType == OrderType.B2B_STOCK && quantity >= sku.getMinB2bQty()) {
            return sku.getB2bBulkPrice().setScale(2, RoundingMode.HALF_UP);
        }
        return sku.getRetailPrice().setScale(2, RoundingMode.HALF_UP);
    }

    private List<OrderResponse> mapOrdersWithSkus(List<Order> orders) {
        Set<Long> skuIds = orders.stream()
                .flatMap(o -> o.getItems().stream())
                .map(OrderItem::getSkuId)
                .collect(Collectors.toSet());
        Map<Long, SkuInventory> skuLookup = inventoryService.getSkuMap(skuIds);
        return orders.stream()
                .map(o -> orderMapper.toOrderResponse(o, skuLookup))
                .toList();
    }
}
