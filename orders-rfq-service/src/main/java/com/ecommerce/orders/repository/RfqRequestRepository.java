package com.ecommerce.orders.repository;

import com.ecommerce.orders.entity.RfqRequest;
import com.ecommerce.orders.enums.RfqStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RfqRequestRepository extends JpaRepository<RfqRequest, Long> {

    List<RfqRequest> findByUserIdOrderByCreatedAtDesc(String userId);

    List<RfqRequest> findAllByOrderByCreatedAtDesc();

    List<RfqRequest> findByStatusOrderByCreatedAtDesc(RfqStatus status);

    Optional<RfqRequest> findByRfqNumber(String rfqNumber);
}
