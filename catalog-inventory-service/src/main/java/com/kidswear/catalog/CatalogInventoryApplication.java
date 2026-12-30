package com.kidswear.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication enables Spring Boot auto-configuration and scans
// this package and all sub-packages (like controller/) for components.
@SpringBootApplication
public class CatalogInventoryApplication {

    // Main entry point that boots the embedded web server and starts the microservice.
    public static void main(String[] args) {
        SpringApplication.run(CatalogInventoryApplication.class, args);
    }
}
