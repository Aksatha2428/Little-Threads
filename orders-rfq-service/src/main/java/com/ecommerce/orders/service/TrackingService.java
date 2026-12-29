package com.ecommerce.orders.service;

import com.ecommerce.orders.dto.request.UpdateTrackingStageRequest;
import com.ecommerce.orders.dto.response.OrderTrackingResponse;
import com.ecommerce.orders.dto.response.TrackingEventResponse;
import com.ecommerce.orders.entity.Order;
import com.ecommerce.orders.entity.OrderTrackingEvent;
import com.ecommerce.orders.enums.OrderStatus;
import com.ecommerce.orders.exception.InvalidStateTransitionException;
import com.ecommerce.orders.exception.ResourceNotFoundException;
import com.ecommerce.orders.mapper.OrderMapper;
import com.ecommerce.orders.repository.OrderRepository;
import com.ecommerce.orders.repository.OrderTrackingEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TrackingService {

    private static final List<OrderStatus> LIFECYCLE_STAGES = List.of(
            OrderStatus.PENDING_PAYMENT,
            OrderStatus.PARTIALLY_PAID,
            OrderStatus.CONFIRMED,
            OrderStatus.IN_PRODUCTION,
            OrderStatus.QUALITY_CHECK,
            OrderStatus.PACKED,
            OrderStatus.DISPATCHED,
            OrderStatus.DELIVERED
    );

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PENDING_PAYMENT, Set.of(OrderStatus.PARTIALLY_PAID, OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.PARTIALLY_PAID, Set.of(OrderStatus.CONFIRMED, OrderStatus.IN_PRODUCTION),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.IN_PRODUCTION, OrderStatus.QUALITY_CHECK, OrderStatus.PACKED),
            OrderStatus.IN_PRODUCTION, Set.of(OrderStatus.QUALITY_CHECK),
            OrderStatus.QUALITY_CHECK, Set.of(OrderStatus.PACKED, OrderStatus.IN_PRODUCTION),
            OrderStatus.PACKED, Set.of(OrderStatus.DISPATCHED),
            OrderStatus.DISPATCHED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    private final OrderRepository orderRepository;
    private final OrderTrackingEventRepository trackingRepository;
    private final RequestIdentityService identityService;
    private final OrderMapper orderMapper;

    public TrackingService(
            OrderRepository orderRepository,
            OrderTrackingEventRepository trackingRepository,
            RequestIdentityService identityService,
            OrderMapper orderMapper
    ) {
        this.orderRepository = orderRepository;
        this.trackingRepository = trackingRepository;
        this.identityService = identityService;
        this.orderMapper = orderMapper;
    }

    @Transactional
    public TrackingEventResponse recordEvent(
            Long orderId,
            OrderStatus stage,
            String location,
            String trackingNumber,
            String remarks,
            String updatedBy
    ) {
        OrderTrackingEvent saved = trackingRepository.save(
                new OrderTrackingEvent(orderId, stage, location, trackingNumber, remarks, updatedBy)
        );
        return orderMapper.toTrackingEventResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse getTracking(Long orderId, UserContext user) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        identityService.requireOwnerOrAdmin(user, order.getUserId());

        List<TrackingEventResponse> events = trackingRepository
                .findByOrderIdOrderByCreatedAtAscTrackingIdAsc(orderId)
                .stream()
                .map(orderMapper::toTrackingEventResponse)
                .toList();

        return new OrderTrackingResponse(
                order.getOrderId(),
                order.getOrderNumber(),
                order.getOrderType(),
                order.getStatus(),
                LIFECYCLE_STAGES,
                events
        );
    }

    @Transactional
    public TrackingEventResponse advanceStage(Long orderId, UpdateTrackingStageRequest request, UserContext user) {
        identityService.requireAdmin(user);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        OrderStatus current = order.getStatus();
        OrderStatus target = request.stage();
        Set<OrderStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, Set.of());
        if (!allowed.contains(target)) {
            throw new InvalidStateTransitionException(String.format(
                    "Cannot transition order %s from %s to %s",
                    order.getOrderNumber(), current, target
            ));
        }

        order.setStatus(target);
        orderRepository.save(order);

        return recordEvent(
                order.getOrderId(),
                target,
                request.location(),
                request.trackingNumber(),
                request.remarks(),
                user.userId()
        );
    }
}
