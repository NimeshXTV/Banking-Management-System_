package com.banking.controller;

import com.banking.dto.AccountDTO;
import com.banking.dto.TransactionDTO;
import com.banking.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {
    
    private final AccountService accountService;
    
    @PostMapping
    public ResponseEntity<AccountDTO.AccountResponse> createAccount(
            @Valid @RequestBody AccountDTO.CreateAccountRequest request) {
        AccountDTO.AccountResponse response = accountService.createAccount(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<AccountDTO.AccountResponse> getAccountById(@PathVariable Long id) {
        AccountDTO.AccountResponse response = accountService.getAccountById(id);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<AccountDTO.AccountResponse> getAccountByAccountNumber(
            @PathVariable String accountNumber) {
        AccountDTO.AccountResponse response = accountService.getAccountByAccountNumber(accountNumber);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping
    public ResponseEntity<List<AccountDTO.AccountResponse>> getAllAccounts() {
        List<AccountDTO.AccountResponse> accounts = accountService.getAllAccounts();
        return ResponseEntity.ok(accounts);
    }
    
    @PostMapping("/{id}/deposit")
    public ResponseEntity<AccountDTO.AccountResponse> deposit(
            @PathVariable Long id,
            @Valid @RequestBody AccountDTO.DepositRequest request) {
        AccountDTO.AccountResponse response = accountService.deposit(id, request);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/{id}/withdraw")
    public ResponseEntity<AccountDTO.AccountResponse> withdraw(
            @PathVariable Long id,
            @Valid @RequestBody AccountDTO.WithdrawalRequest request) {
        AccountDTO.AccountResponse response = accountService.withdraw(id, request);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/{id}/transfer")
    public ResponseEntity<Map<String, String>> transfer(
            @PathVariable Long id,
            @Valid @RequestBody AccountDTO.TransferRequest request) {
        String message = accountService.transfer(id, request);
        Map<String, String> response = new HashMap<>();
        response.put("message", message);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionDTO>> getAccountTransactions(@PathVariable Long id) {
        List<TransactionDTO> transactions = accountService.getAccountTransactions(id);
        return ResponseEntity.ok(transactions);
    }
    
    @GetMapping("/{id}/balance")
    public ResponseEntity<Map<String, BigDecimal>> getAccountBalance(@PathVariable Long id) {
        BigDecimal balance = accountService.getAccountBalance(id);
        Map<String, BigDecimal> response = new HashMap<>();
        response.put("balance", balance);
        return ResponseEntity.ok(response);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAccount(@PathVariable Long id) {
        accountService.deleteAccount(id);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Account deleted successfully");
        return ResponseEntity.ok(response);
    }
}
