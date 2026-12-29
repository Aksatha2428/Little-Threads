package com.ecommerce.orders.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "orders")
public class OrderProperties {

    private BigDecimal gstLowRate = new BigDecimal("0.05");
    private BigDecimal gstHighRate = new BigDecimal("0.12");
    private BigDecimal gstPriceThreshold = new BigDecimal("1000.00");
    private String uploadDir = "./uploads/designs";

    public BigDecimal getGstLowRate() {
        return gstLowRate;
    }

    public void setGstLowRate(BigDecimal gstLowRate) {
        this.gstLowRate = gstLowRate;
    }

    public BigDecimal getGstHighRate() {
        return gstHighRate;
    }

    public void setGstHighRate(BigDecimal gstHighRate) {
        this.gstHighRate = gstHighRate;
    }

    public BigDecimal getGstPriceThreshold() {
        return gstPriceThreshold;
    }

    public void setGstPriceThreshold(BigDecimal gstPriceThreshold) {
        this.gstPriceThreshold = gstPriceThreshold;
    }

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }
}
