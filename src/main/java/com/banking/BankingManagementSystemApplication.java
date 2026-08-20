package com.banking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BankingManagementSystemApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(BankingManagementSystemApplication.class, args);
        System.out.println("\n===========================================");
        System.out.println("Banking Management System is running!");
        System.out.println("API Documentation: http://localhost:8080");
        System.out.println("H2 Console: http://localhost:8080/h2-console");
        System.out.println("Swagger UI: http://localhost:8080/swagger-ui.html");
        System.out.println("===========================================\n");
    }
}
