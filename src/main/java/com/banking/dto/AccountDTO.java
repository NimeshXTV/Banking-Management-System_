package com.banking.dto;

import com.banking.entity.Account;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

public class AccountDTO {
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateAccountRequest {
        @NotBlank(message = "Account holder name is required")
        private String accountHolderName;
        
        @Email(message = "Email should be valid")
        @NotBlank(message = "Email is required")
        private String email;
        
        @NotNull(message = "Initial deposit is required")
        @Positive(message = "Initial deposit must be positive")
        private BigDecimal initialDeposit;
        
        @NotNull(message = "Account type is required")
        private Account.AccountType accountType;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountResponse {
        private Long id;
        private String accountNumber;
        private String accountHolderName;
        private String email;
        private BigDecimal balance;
        private Account.AccountType accountType;
        private Boolean active;
        private String createdAt;
        private String updatedAt;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DepositRequest {
        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be positive")
        private BigDecimal amount;
        
        private String description;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WithdrawalRequest {
        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be positive")
        private BigDecimal amount;
        
        private String description;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransferRequest {
        @NotBlank(message = "Target account number is required")
        private String targetAccountNumber;
        
        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be positive")
        private BigDecimal amount;
        
        private String description;
    }
}
