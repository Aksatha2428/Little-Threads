package com.kidswear.billing.invoice;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "billing.seller")
public class BillingSellerProperties {
    private String name = "Your Company Pvt Ltd";
    private String gstin = "";
    private String stateCode = "";
    private String address = "";
}
