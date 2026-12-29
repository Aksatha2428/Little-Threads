package com.kidswear.catalog.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

// @Entity marks this class as a JPA entity mapped to a database table.
// @Table specifies the exact table name ("categories") in PostgreSQL.
@Entity
@Table(name = "categories")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Category {

    // @Id marks the primary key; GenerationType.IDENTITY lets PostgreSQL BIGSERIAL auto-generate it.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @Column maps this field to the "name" column with NOT NULL, UNIQUE, and max length 100.
    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    // @Column maps this field to the "slug" column for URL-friendly names (NOT NULL, UNIQUE, max 120 chars).
    @Column(name = "slug", nullable = false, unique = true, length = 120)
    private String slug;

    // @Column maps this field to the nullable TEXT "description" column.
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // @Column maps "created_at" (TIMESTAMP NOT NULL) and prevents accidental updates after creation.
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // Required by JPA/Hibernate to instantiate the entity via reflection.
    public Category() {
    }

    public Category(String name, String slug, String description) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
