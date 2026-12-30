package com.kidswear.catalog.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// @Entity marks this class as a JPA entity mapped to the "product_variants" table in PostgreSQL.
@Entity
@Table(name = "product_variants")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @ManyToOne links each SKU variant back to its parent Product via the "product_id" foreign key.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "sku", nullable = false, unique = true, length = 100)
    private String sku;

    @Column(name = "size", nullable = false, length = 20)
    private String size;

    @Column(name = "color", nullable = false, length = 50)
    private String color;

    // BigDecimal is used for exact currency math (precision = 10, scale = 2 matches DECIMAL(10, 2)).
    @Column(name = "retail_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal retailPrice;

    @Column(name = "b2b_bulk_price", precision = 10, scale = 2)
    private BigDecimal b2bBulkPrice;

    @Column(name = "min_b2b_qty")
    private Integer minB2bQty = 10;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Required by JPA/Hibernate to instantiate the entity via reflection.
    public ProductVariant() {
    }

    public ProductVariant(
            Product product,
            String sku,
            String size,
            String color,
            BigDecimal retailPrice,
            BigDecimal b2bBulkPrice,
            Integer minB2bQty,
            String imageUrl) {
        this.product = product;
        this.sku = sku;
        this.size = size;
        this.color = color;
        this.retailPrice = retailPrice;
        this.b2bBulkPrice = b2bBulkPrice;
        this.minB2bQty = minB2bQty != null ? minB2bQty : 10;
        this.imageUrl = imageUrl;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.minB2bQty == null) {
            this.minB2bQty = 10;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public BigDecimal getRetailPrice() {
        return retailPrice;
    }

    public void setRetailPrice(BigDecimal retailPrice) {
        this.retailPrice = retailPrice;
    }

    public BigDecimal getB2bBulkPrice() {
        return b2bBulkPrice;
    }

    public void setB2bBulkPrice(BigDecimal b2bBulkPrice) {
        this.b2bBulkPrice = b2bBulkPrice;
    }

    public Integer getMinB2bQty() {
        return minB2bQty;
    }

    public void setMinB2bQty(Integer minB2bQty) {
        this.minB2bQty = minB2bQty;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
