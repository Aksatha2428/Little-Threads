package com.ecommerce.orders.controller;

import com.ecommerce.orders.dto.request.CheckoutRequest;
import com.ecommerce.orders.dto.request.ConfirmPaymentRequest;
import com.ecommerce.orders.dto.request.UpdateTrackingStageRequest;
import com.ecommerce.orders.dto.response.OrderResponse;
import com.ecommerce.orders.dto.response.OrderTrackingResponse;
import com.ecommerce.orders.dto.response.TrackingEventResponse;
import com.ecommerce.orders.service.OrderService;
import com.ecommerce.orders.service.RequestIdentityService;
import com.ecommerce.orders.service.TrackingService;
import com.ecommerce.orders.service.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/orders", "/orders"})
@Tag(name = "Orders & Tracking", description = "B2C/B2B order checkout, order history, cancellation, payments, and manufacturing stage tracking")
public class OrderController {

    private final OrderService orderService;
    private final TrackingService trackingService;
    private final RequestIdentityService identityService;

    public OrderController(
            OrderService orderService,
            TrackingService trackingService,
            RequestIdentityService identityService
    ) {
        this.orderService = orderService;
        this.trackingService = trackingService;
        this.identityService = identityService;
    }

    @PostMapping("/checkout")
    @Operation(summary = "Checkout items, reserve inventory transactionally, and create an order")
    public ResponseEntity<OrderResponse> checkout(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @Valid @RequestBody CheckoutRequest request
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.checkout(request, user));
    }

    @GetMapping
    @Operation(summary = "Get all orders belonging to the logged-in customer")
    public ResponseEntity<List<OrderResponse>> getMyOrders(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(orderService.getMyOrders(user));
    }

    @GetMapping("/admin/all")
    @Operation(summary = "Admin: list all orders across customers")
    public ResponseEntity<List<OrderResponse>> getAllOrders(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(orderService.getAllOrders(user));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get details of a single order")
    public ResponseEntity<OrderResponse> getOrderById(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long orderId
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(orderService.getOrderById(orderId, user));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel an eligible unpaid order and release reserved stock")
    public ResponseEntity<OrderResponse> cancelOrder(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long orderId
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(orderService.cancelOrder(orderId, user));
    }

    @PostMapping("/{orderId}/payment-confirm")
    @Operation(summary = "Record an advance or full payment against an order")
    public ResponseEntity<OrderResponse> confirmPayment(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long orderId,
            @Valid @RequestBody ConfirmPaymentRequest request
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(orderService.confirmPayment(orderId, request, user));
    }

    @GetMapping("/{orderId}/tracking")
    @Operation(summary = "View manufacturing and delivery tracking timeline for an order")
    public ResponseEntity<OrderTrackingResponse> getTracking(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long orderId
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(trackingService.getTracking(orderId, user));
    }

    @PostMapping("/{orderId}/tracking")
    @Operation(summary = "Admin: advance an order through production, QC, packing, dispatch, and delivery stages")
    public ResponseEntity<TrackingEventResponse> advanceTrackingStage(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateTrackingStageRequest request
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(trackingService.advanceStage(orderId, request, user));
    }
}
