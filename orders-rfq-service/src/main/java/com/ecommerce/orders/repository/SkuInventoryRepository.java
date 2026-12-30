package com.ecommerce.orders.repository;

import com.ecommerce.orders.entity.SkuInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SkuInventoryRepository extends JpaRepository<SkuInventory, Long> {

    List<SkuInventory> findAllByOrderBySkuIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SkuInventory s WHERE s.skuId = :skuId")
    Optional<SkuInventory> findBySkuIdForUpdate(@Param("skuId") Long skuId);
}
