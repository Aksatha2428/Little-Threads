package com.ecommerce.orders.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ordersRfqOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Little-Threads Orders, RFQ & Tracking API")
                        .version("1.0.0")
                        .description("Member 3 microservice managing B2C/B2B Order Checkout, Custom Garment RFQs, and Manufacturing Stage Tracking."));
    }
}
