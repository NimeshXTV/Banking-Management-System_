package com.banking.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class HomeController {
    
    @GetMapping("/")
    public Map<String, Object> home() {
        Map<String, Object> response = new HashMap<>();
        response.put("application", "Banking Management System");
        response.put("version", "1.0.0");
        response.put("status", "running");
        
        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("Create Account", "POST /api/accounts");
        endpoints.put("Get All Accounts", "GET /api/accounts");
        endpoints.put("Get Account by ID", "GET /api/accounts/{id}");
        endpoints.put("Get Account by Number", "GET /api/accounts/number/{accountNumber}");
        endpoints.put("Deposit", "POST /api/accounts/{id}/deposit");
        endpoints.put("Withdraw", "POST /api/accounts/{id}/withdraw");
        endpoints.put("Transfer", "POST /api/accounts/{id}/transfer");
        endpoints.put("Get Transactions", "GET /api/accounts/{id}/transactions");
        endpoints.put("Get Balance", "GET /api/accounts/{id}/balance");
        endpoints.put("Delete Account", "DELETE /api/accounts/{id}");
        
        response.put("endpoints", endpoints);
        response.put("h2_console", "http://localhost:8080/h2-console");
        
        return response;
    }
}
