package com.ecommerce.identity.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RateTest {
    @GetMapping("/rate-test")
    public String rateTest() {
        return "I'm Dinesh";
    }
}
