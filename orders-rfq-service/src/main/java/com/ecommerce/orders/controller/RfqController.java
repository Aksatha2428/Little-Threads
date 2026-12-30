package com.ecommerce.orders.controller;

import com.ecommerce.orders.dto.request.AcceptRfqRequest;
import com.ecommerce.orders.dto.request.CreateRfqRequest;
import com.ecommerce.orders.dto.request.RejectRfqRequest;
import com.ecommerce.orders.dto.request.SubmitRfqQuoteRequest;
import com.ecommerce.orders.dto.response.FileUploadResponse;
import com.ecommerce.orders.dto.response.OrderResponse;
import com.ecommerce.orders.dto.response.RfqResponse;
import com.ecommerce.orders.service.RequestIdentityService;
import com.ecommerce.orders.service.RfqService;
import com.ecommerce.orders.service.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping({"/api/rfq", "/rfq"})
@Tag(name = "Custom Orders (RFQ)", description = "Submit custom garment requirements, upload designs, quote RFQs, and accept/reject quotations")
public class RfqController {

    private final RfqService rfqService;
    private final RequestIdentityService identityService;

    public RfqController(RfqService rfqService, RequestIdentityService identityService) {
        this.rfqService = rfqService;
        this.identityService = identityService;
    }

    @PostMapping
    @Operation(summary = "Submit a custom garment manufacturing RFQ")
    public ResponseEntity<RfqResponse> createRfq(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @Valid @RequestBody CreateRfqRequest request
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.status(HttpStatus.CREATED).body(rfqService.createRfq(request, user));
    }

    @PostMapping(value = "/designs/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a custom design or logo file for an RFQ")
    public ResponseEntity<FileUploadResponse> uploadDesign(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestParam("file") MultipartFile file
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.status(HttpStatus.CREATED).body(rfqService.uploadDesign(file, user));
    }

    @GetMapping("/designs/{filename:.+}")
    @Operation(summary = "Download or view an uploaded RFQ design file")
    public ResponseEntity<Resource> getDesignFile(@PathVariable String filename) {
        Resource resource = rfqService.loadDesign(filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping
    @Operation(summary = "List RFQs submitted by the logged-in customer")
    public ResponseEntity<List<RfqResponse>> getMyRfqs(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(rfqService.getMyRfqs(user));
    }

    @GetMapping("/admin/all")
    @Operation(summary = "Admin: list all custom order RFQs across customers")
    public ResponseEntity<List<RfqResponse>> getAllRfqs(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(rfqService.getAllRfqs(user));
    }

    @GetMapping("/{rfqId}")
    @Operation(summary = "Get details of a single RFQ")
    public ResponseEntity<RfqResponse> getRfqById(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long rfqId
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(rfqService.getRfqById(rfqId, user));
    }

    @PostMapping("/{rfqId}/quote")
    @Operation(summary = "Admin: submit a price quotation and lead time for an RFQ")
    public ResponseEntity<RfqResponse> submitQuote(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long rfqId,
            @Valid @RequestBody SubmitRfqQuoteRequest request
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(rfqService.submitQuote(rfqId, request, user));
    }

    @PostMapping("/{rfqId}/accept")
    @Operation(summary = "Customer: accept a quotation and automatically create a B2B_CUSTOM order")
    public ResponseEntity<OrderResponse> acceptQuote(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long rfqId,
            @Valid @RequestBody(required = false) AcceptRfqRequest request
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.status(HttpStatus.CREATED).body(rfqService.acceptQuote(rfqId, request, user));
    }

    @PostMapping("/{rfqId}/reject")
    @Operation(summary = "Customer: reject a quotation")
    public ResponseEntity<RfqResponse> rejectQuote(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @PathVariable Long rfqId,
            @Valid @RequestBody(required = false) RejectRfqRequest request
    ) {
        UserContext user = identityService.resolve(userId, userRole);
        return ResponseEntity.ok(rfqService.rejectQuote(rfqId, request, user));
    }
}
