package com.ecommerce.orders.repository;

import com.ecommerce.orders.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "items")
    List<Order> findByUserIdOrderByCreatedAtDesc(String userId);

    @EntityGraph(attributePaths = "items")
    List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "items")
    @Query("SELECT o FROM Order o WHERE o.orderId = :orderId")
    Optional<Order> findWithItemsByOrderId(@Param("orderId") Long orderId);

    Optional<Order> findByOrderNumber(String orderNumber);
}
