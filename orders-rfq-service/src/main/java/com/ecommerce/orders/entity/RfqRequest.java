package com.ecommerce.orders.entity;

import com.ecommerce.orders.enums.RfqStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(
        name = "rfq_requests",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_rfq_number", columnNames = "rfq_number")
        }
)
public class RfqRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rfq_id", nullable = false, updatable = false)
    private Long rfqId;

    @Column(name = "rfq_number", nullable = false, unique = true, length = 50)
    private String rfqNumber;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "garment_type", nullable = false, length = 100)
    private String garmentType;

    @Column(name = "fabric", nullable = false, length = 100)
    private String fabric;

    @Column(name = "colors", nullable = false, length = 200)
    private String colors;

    @Column(name = "size_breakdown", nullable = false, columnDefinition = "TEXT")
    private String sizeBreakdown;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "design_file_url", length = 500)
    private String designFileUrl;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "target_unit_price", precision = 12, scale = 2)
    private BigDecimal targetUnitPrice;

    @Column(name = "customer_notes", columnDefinition = "TEXT")
    private String customerNotes;

    @Column(name = "quoted_unit_price", precision = 12, scale = 2)
    private BigDecimal quotedUnitPrice;

    @Column(name = "quoted_tax_rate", precision = 5, scale = 2)
    private BigDecimal quotedTaxRate;

    @Column(name = "quoted_subtotal", precision = 12, scale = 2)
    private BigDecimal quotedSubtotal;

    @Column(name = "quoted_tax_amount", precision = 12, scale = 2)
    private BigDecimal quotedTaxAmount;

    @Column(name = "quoted_total_amount", precision = 12, scale = 2)
    private BigDecimal quotedTotalAmount;

    @Column(name = "advance_percentage", precision = 5, scale = 2)
    private BigDecimal advancePercentage;

    @Column(name = "required_advance_amount", precision = 12, scale = 2)
    private BigDecimal requiredAdvanceAmount;

    @Column(name = "estimated_lead_days")
    private Integer estimatedLeadDays;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(name = "admin_notes", columnDefinition = "TEXT")
    private String adminNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RfqStatus status = RfqStatus.SUBMITTED;

    @Column(name = "converted_order_id")
    private Long convertedOrderId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public RfqRequest() {
    }

    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        if (this.updatedAt == null) {
            this.updatedAt = now;
        }
        if (this.status == null) {
            this.status = RfqStatus.SUBMITTED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public Long getRfqId() {
        return rfqId;
    }

    public void setRfqId(Long rfqId) {
        this.rfqId = rfqId;
    }

    public String getRfqNumber() {
        return rfqNumber;
    }

    public void setRfqNumber(String rfqNumber) {
        this.rfqNumber = rfqNumber;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getGarmentType() {
        return garmentType;
    }

    public void setGarmentType(String garmentType) {
        this.garmentType = garmentType;
    }

    public String getFabric() {
        return fabric;
    }

    public void setFabric(String fabric) {
        this.fabric = fabric;
    }

    public String getColors() {
        return colors;
    }

    public void setColors(String colors) {
        this.colors = colors;
    }

    public String getSizeBreakdown() {
        return sizeBreakdown;
    }

    public void setSizeBreakdown(String sizeBreakdown) {
        this.sizeBreakdown = sizeBreakdown;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public String getDesignFileUrl() {
        return designFileUrl;
    }

    public void setDesignFileUrl(String designFileUrl) {
        this.designFileUrl = designFileUrl;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getTargetUnitPrice() {
        return targetUnitPrice;
    }

    public void setTargetUnitPrice(BigDecimal targetUnitPrice) {
        this.targetUnitPrice = targetUnitPrice;
    }

    public String getCustomerNotes() {
        return customerNotes;
    }

    public void setCustomerNotes(String customerNotes) {
        this.customerNotes = customerNotes;
    }

    public BigDecimal getQuotedUnitPrice() {
        return quotedUnitPrice;
    }

    public void setQuotedUnitPrice(BigDecimal quotedUnitPrice) {
        this.quotedUnitPrice = quotedUnitPrice;
    }

    public BigDecimal getQuotedTaxRate() {
        return quotedTaxRate;
    }

    public void setQuotedTaxRate(BigDecimal quotedTaxRate) {
        this.quotedTaxRate = quotedTaxRate;
    }

    public BigDecimal getQuotedSubtotal() {
        return quotedSubtotal;
    }

    public void setQuotedSubtotal(BigDecimal quotedSubtotal) {
        this.quotedSubtotal = quotedSubtotal;
    }

    public BigDecimal getQuotedTaxAmount() {
        return quotedTaxAmount;
    }

    public void setQuotedTaxAmount(BigDecimal quotedTaxAmount) {
        this.quotedTaxAmount = quotedTaxAmount;
    }

    public BigDecimal getQuotedTotalAmount() {
        return quotedTotalAmount;
    }

    public void setQuotedTotalAmount(BigDecimal quotedTotalAmount) {
        this.quotedTotalAmount = quotedTotalAmount;
    }

    public BigDecimal getAdvancePercentage() {
        return advancePercentage;
    }

    public void setAdvancePercentage(BigDecimal advancePercentage) {
        this.advancePercentage = advancePercentage;
    }

    public BigDecimal getRequiredAdvanceAmount() {
        return requiredAdvanceAmount;
    }

    public void setRequiredAdvanceAmount(BigDecimal requiredAdvanceAmount) {
        this.requiredAdvanceAmount = requiredAdvanceAmount;
    }

    public Integer getEstimatedLeadDays() {
        return estimatedLeadDays;
    }

    public void setEstimatedLeadDays(Integer estimatedLeadDays) {
        this.estimatedLeadDays = estimatedLeadDays;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    public String getAdminNotes() {
        return adminNotes;
    }

    public void setAdminNotes(String adminNotes) {
        this.adminNotes = adminNotes;
    }

    public RfqStatus getStatus() {
        return status;
    }

    public void setStatus(RfqStatus status) {
        this.status = status;
    }

    public Long getConvertedOrderId() {
        return convertedOrderId;
    }

    public void setConvertedOrderId(Long convertedOrderId) {
        this.convertedOrderId = convertedOrderId;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
