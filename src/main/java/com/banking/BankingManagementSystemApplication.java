package com.banking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class BankingManagementSystemApplication {
    
    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(
                BankingManagementSystemApplication.class, args);
        String branchId = context.getEnvironment().getProperty("bank.branch.id", "A");
        String serverPort = context.getEnvironment().getProperty("server.port", "8080");

        System.out.println("\n===========================================");
        System.out.println("Banking Branch " + branchId + " is running!");
        System.out.println("API: http://localhost:" + serverPort);
        System.out.println("Swagger UI: http://localhost:" + serverPort + "/swagger-ui/index.html");
        System.out.println("===========================================\n");
    }
}
