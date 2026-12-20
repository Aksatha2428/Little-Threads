package com.ecommerce.identity.repository;

import com.ecommerce.identity.entity.B2BProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface B2BProfileRepository extends JpaRepository<B2BProfile, UUID> {

    Optional<B2BProfile> findByUserId(UUID userId);

    boolean existsByGstin(String gstin);
}
