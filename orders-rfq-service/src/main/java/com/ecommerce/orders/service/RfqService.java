package com.ecommerce.orders.service;

import com.ecommerce.orders.config.OrderProperties;
import com.ecommerce.orders.dto.request.AcceptRfqRequest;
import com.ecommerce.orders.dto.request.CreateRfqRequest;
import com.ecommerce.orders.dto.request.RejectRfqRequest;
import com.ecommerce.orders.dto.request.SubmitRfqQuoteRequest;
import com.ecommerce.orders.dto.response.FileUploadResponse;
import com.ecommerce.orders.dto.response.OrderResponse;
import com.ecommerce.orders.dto.response.RfqResponse;
import com.ecommerce.orders.entity.Order;
import com.ecommerce.orders.entity.RfqRequest;
import com.ecommerce.orders.enums.OrderStatus;
import com.ecommerce.orders.enums.OrderType;
import com.ecommerce.orders.enums.RfqStatus;
import com.ecommerce.orders.exception.BadRequestException;
import com.ecommerce.orders.exception.InvalidStateTransitionException;
import com.ecommerce.orders.exception.ResourceNotFoundException;
import com.ecommerce.orders.mapper.OrderMapper;
import com.ecommerce.orders.repository.OrderRepository;
import com.ecommerce.orders.repository.RfqRequestRepository;
import com.ecommerce.orders.util.OrderNumberGenerator;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class RfqService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "pdf", "svg");

    private final RfqRequestRepository rfqRepository;
    private final OrderRepository orderRepository;
    private final TrackingService trackingService;
    private final RequestIdentityService identityService;
    private final OrderMapper orderMapper;
    private final OrderProperties orderProperties;

    public RfqService(
            RfqRequestRepository rfqRepository,
            OrderRepository orderRepository,
            TrackingService trackingService,
            RequestIdentityService identityService,
            OrderMapper orderMapper,
            OrderProperties orderProperties
    ) {
        this.rfqRepository = rfqRepository;
        this.orderRepository = orderRepository;
        this.trackingService = trackingService;
        this.identityService = identityService;
        this.orderMapper = orderMapper;
        this.orderProperties = orderProperties;
    }

    public FileUploadResponse uploadDesign(MultipartFile file, UserContext user) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Design file must not be empty");
        }
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "design.png";
        String ext = extractExtension(original);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Unsupported file type ." + ext + ". Allowed: " + ALLOWED_EXTENSIONS);
        }

        String storedName = "rfq-" + user.userId().replaceAll("[^a-zA-Z0-9_-]", "_")
                + "-" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;

        try {
            Path dir = Paths.get(orderProperties.getUploadDir()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName).normalize();
            if (!target.startsWith(dir)) {
                throw new BadRequestException("Invalid file destination");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return new FileUploadResponse(
                    storedName,
                    "/api/rfq/designs/" + storedName,
                    file.getContentType(),
                    file.getSize()
            );
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store design file: " + ex.getMessage(), ex);
        }
    }

    public Resource loadDesign(String filename) {
        try {
            Path dir = Paths.get(orderProperties.getUploadDir()).toAbsolutePath().normalize();
            Path target = dir.resolve(filename).normalize();
            if (!target.startsWith(dir) || !Files.exists(target)) {
                throw new ResourceNotFoundException("Design file not found: " + filename);
            }
            return new UrlResource(target.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Design file not found: " + filename);
        }
    }

    @Transactional
    public RfqResponse createRfq(CreateRfqRequest request, UserContext user) {
        RfqRequest rfq = new RfqRequest();
        rfq.setRfqNumber(OrderNumberGenerator.nextRfqNumber());
        rfq.setUserId(user.userId());
        rfq.setTitle(request.title().trim());
        rfq.setGarmentType(request.garmentType().trim());
        rfq.setFabric(request.fabric().trim());
        rfq.setColors(request.colors().trim());
        rfq.setSizeBreakdown(request.sizeBreakdown().trim());
        rfq.setLogoUrl(request.logoUrl());
        rfq.setDesignFileUrl(request.designFileUrl());
        rfq.setQuantity(request.quantity());
        rfq.setTargetUnitPrice(request.targetUnitPrice());
        rfq.setCustomerNotes(request.customerNotes());
        rfq.setStatus(RfqStatus.SUBMITTED);

        return orderMapper.toRfqResponse(rfqRepository.save(rfq));
    }

    @Transactional(readOnly = true)
    public List<RfqResponse> getMyRfqs(UserContext user) {
        return rfqRepository.findByUserIdOrderByCreatedAtDesc(user.userId()).stream()
                .map(orderMapper::toRfqResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RfqResponse> getAllRfqs(UserContext user) {
        identityService.requireAdmin(user);
        return rfqRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(orderMapper::toRfqResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RfqResponse getRfqById(Long rfqId, UserContext user) {
        RfqRequest rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found: " + rfqId));
        identityService.requireOwnerOrAdmin(user, rfq.getUserId());
        return orderMapper.toRfqResponse(rfq);
    }

    @Transactional
    public RfqResponse submitQuote(Long rfqId, SubmitRfqQuoteRequest request, UserContext user) {
        identityService.requireAdmin(user);

        RfqRequest rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found: " + rfqId));

        if (rfq.getStatus() == RfqStatus.ACCEPTED || rfq.getStatus() == RfqStatus.REJECTED) {
            throw new InvalidStateTransitionException("Cannot quote an RFQ that is already " + rfq.getStatus());
        }

        BigDecimal unitPrice = request.quotedUnitPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(rfq.getQuantity())).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = subtotal.multiply(request.quotedTaxRate())
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal requiredAdvance = totalAmount.multiply(request.advancePercentage())
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);

        rfq.setQuotedUnitPrice(unitPrice);
        rfq.setQuotedTaxRate(request.quotedTaxRate().setScale(2, RoundingMode.HALF_UP));
        rfq.setQuotedSubtotal(subtotal);
        rfq.setQuotedTaxAmount(taxAmount);
        rfq.setQuotedTotalAmount(totalAmount);
        rfq.setAdvancePercentage(request.advancePercentage().setScale(2, RoundingMode.HALF_UP));
        rfq.setRequiredAdvanceAmount(requiredAdvance);
        rfq.setEstimatedLeadDays(request.estimatedLeadDays());
        rfq.setValidUntil(request.validUntil());
        rfq.setAdminNotes(request.adminNotes());
        rfq.setStatus(RfqStatus.QUOTED);

        return orderMapper.toRfqResponse(rfqRepository.save(rfq));
    }

    @Transactional
    public OrderResponse acceptQuote(Long rfqId, AcceptRfqRequest request, UserContext user) {
        RfqRequest rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found: " + rfqId));
        identityService.requireOwnerOrAdmin(user, rfq.getUserId());

        if (rfq.getStatus() != RfqStatus.QUOTED) {
            throw new InvalidStateTransitionException(
                    "Only QUOTED RFQs can be accepted (current status: " + rfq.getStatus() + ")"
            );
        }
        if (rfq.getValidUntil() != null && rfq.getValidUntil().isBefore(LocalDate.now(ZoneOffset.UTC))) {
            rfq.setStatus(RfqStatus.EXPIRED);
            rfqRepository.save(rfq);
            throw new InvalidStateTransitionException("Quotation expired on " + rfq.getValidUntil());
        }

        Order order = new Order();
        order.setUserId(rfq.getUserId());
        order.setOrderNumber(OrderNumberGenerator.nextOrderNumber());
        order.setOrderType(OrderType.B2B_CUSTOM);
        order.setSubtotal(rfq.getQuotedSubtotal());
        order.setTaxAmount(rfq.getQuotedTaxAmount());
        order.setTotalAmount(rfq.getQuotedTotalAmount());
        order.setAdvancePaid(ZERO);
        order.setBalanceDue(rfq.getQuotedTotalAmount());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setRfqId(rfq.getRfqId());
        if (request != null) {
            order.setShippingAddress(request.shippingAddress());
            order.setNotes(request.notes());
        }

        Order savedOrder = orderRepository.save(order);

        rfq.setStatus(RfqStatus.ACCEPTED);
        rfq.setConvertedOrderId(savedOrder.getOrderId());
        rfqRepository.save(rfq);

        trackingService.recordEvent(
                savedOrder.getOrderId(),
                OrderStatus.PENDING_PAYMENT,
                "Custom Manufacturing Desk",
                null,
                String.format("RFQ %s quotation accepted (%s, qty=%d). Awaiting advance payment of %s",
                        rfq.getRfqNumber(), rfq.getTitle(), rfq.getQuantity(), rfq.getRequiredAdvanceAmount()),
                user.userId()
        );

        return orderMapper.toOrderResponse(savedOrder, Map.of());
    }

    @Transactional
    public RfqResponse rejectQuote(Long rfqId, RejectRfqRequest request, UserContext user) {
        RfqRequest rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found: " + rfqId));
        identityService.requireOwnerOrAdmin(user, rfq.getUserId());

        if (rfq.getStatus() != RfqStatus.QUOTED) {
            throw new InvalidStateTransitionException(
                    "Only QUOTED RFQs can be rejected (current status: " + rfq.getStatus() + ")"
            );
        }

        rfq.setStatus(RfqStatus.REJECTED);
        if (request != null && request.reason() != null && !request.reason().isBlank()) {
            String existing = rfq.getCustomerNotes();
            String suffix = "Rejection reason: " + request.reason().trim();
            rfq.setCustomerNotes(existing == null || existing.isBlank() ? suffix : existing + "\n" + suffix);
        }
        return orderMapper.toRfqResponse(rfqRepository.save(rfq));
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }
}
