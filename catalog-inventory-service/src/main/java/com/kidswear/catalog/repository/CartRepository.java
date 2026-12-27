package com.kidswear.catalog.repository;

import com.kidswear.catalog.entity.Cart;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data JPA repository for looking up a shopper's Cart by userId.
public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findByUserId(String userId);
}
