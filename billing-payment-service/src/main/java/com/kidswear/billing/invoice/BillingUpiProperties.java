package com.kidswear.billing.invoice;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "billing.upi")
public class BillingUpiProperties {
    private String vpa = "littlethreads@upi";
    private String payeeName = "Little Threads";
}
