package com.ecommerce.gateway.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class rateTestController {
   @GetMapping("/greet")
   public String getGreeting() {
       return "Hello, Welcome to the REST API!";
   }
}