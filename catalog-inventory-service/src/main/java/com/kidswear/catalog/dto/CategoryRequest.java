package com.kidswear.catalog.dto;

// A DTO (Data Transfer Object) carries only the fields a client should send in an API request.
// Using a DTO instead of exposing the @Entity directly protects internal database fields (like id or createdAt).
//
// A Java record automatically generates a constructor, equals(), hashCode(), toString(),
// and read-only accessor methods: name(), slug(), and description().
public record CategoryRequest(
        String name,
        String slug,
        String description
) {
}
