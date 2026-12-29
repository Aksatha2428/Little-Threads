package com.ecommerce.orders.repository;

import com.ecommerce.orders.entity.OrderTrackingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderTrackingEventRepository extends JpaRepository<OrderTrackingEvent, Long> {

    List<OrderTrackingEvent> findByOrderIdOrderByCreatedAtAscTrackingIdAsc(Long orderId);
}
