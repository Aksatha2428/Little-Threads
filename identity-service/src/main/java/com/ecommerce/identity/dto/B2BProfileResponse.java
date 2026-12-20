package com.ecommerce.identity.dto;

import com.ecommerce.identity.entity.KycStatus;

import java.util.UUID;

public record B2BProfileResponse(
        UUID id,
        String companyName,
        String gstin,
        String billingAddress,
        String stateCode,
        KycStatus kycStatus
) {
}
