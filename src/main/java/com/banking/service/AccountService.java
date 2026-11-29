package com.banking.service;

import com.banking.dto.AccountDTO;
import com.banking.dto.TransactionDTO;
import com.banking.exception.AccountNotFoundException;
import com.banking.exception.DuplicateAccountException;
import com.banking.exception.InsufficientBalanceException;
import com.banking.entity.Account;
import com.banking.entity.Transaction;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {
    
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    @Value("${bank.branch.id:A}")
    private String branchId = "A";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @Transactional
    public AccountDTO.AccountResponse createAccount(AccountDTO.CreateAccountRequest request) {
        log.info("Creating new account for: {}", request.getAccountHolderName());
        
        // Check for duplicate email
        if (accountRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateAccountException("Account with email " + request.getEmail() + " already exists");
        }
        
        // Generate unique account number
        String accountNumber = generateAccountNumber();
        while (accountRepository.existsByAccountNumber(accountNumber)) {
            accountNumber = generateAccountNumber();
        }
        
        // Create account
        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setAccountHolderName(request.getAccountHolderName());
        account.setEmail(request.getEmail());
        account.setBalance(request.getInitialDeposit());
        account.setAccountType(request.getAccountType());
        account.setActive(true);
        
        Account savedAccount = accountRepository.save(account);
        
        // Record initial deposit transaction
        if (request.getInitialDeposit().compareTo(BigDecimal.ZERO) > 0) {
            Transaction transaction = new Transaction();
            transaction.setAccountId(savedAccount.getId());
            transaction.setTransactionType(Transaction.TransactionType.DEPOSIT);
            transaction.setAmount(request.getInitialDeposit());
            transaction.setBalanceBefore(BigDecimal.ZERO);
            transaction.setBalanceAfter(request.getInitialDeposit());
            transaction.setDescription("Initial deposit");
            transactionRepository.save(transaction);
        }
        
        log.info("Account created successfully: {}", accountNumber);
        return mapToAccountResponse(savedAccount);
    }
    
    public AccountDTO.AccountResponse getAccountById(Long id) {
        Account account = accountRepository.findById(id)
            .orElseThrow(() -> new AccountNotFoundException("Account with ID " + id + " not found"));
        return mapToAccountResponse(account);
    }
    
    public AccountDTO.AccountResponse getAccountByAccountNumber(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
            .orElseThrow(() -> new AccountNotFoundException("Account with number " + accountNumber + " not found"));
        return mapToAccountResponse(account);
    }
    
    public List<AccountDTO.AccountResponse> getAllAccounts() {
        return accountRepository.findAll().stream()
            .map(this::mapToAccountResponse)
            .collect(Collectors.toList());
    }
    
    @Transactional
    public AccountDTO.AccountResponse deposit(Long accountId, AccountDTO.DepositRequest request) {
        log.info("Processing deposit for account ID: {}", accountId);

        Account account = accountRepository.findByIdForUpdate(accountId)
            .orElseThrow(() -> new AccountNotFoundException("Account with ID " + accountId + " not found"));
        
        BigDecimal oldBalance = account.getBalance();
        BigDecimal newBalance = oldBalance.add(request.getAmount());
        account.setBalance(newBalance);
        
        Account updatedAccount = accountRepository.save(account);
        
        // Record transaction
        Transaction transaction = new Transaction();
        transaction.setAccountId(accountId);
        transaction.setTransactionType(Transaction.TransactionType.DEPOSIT);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceBefore(oldBalance);
        transaction.setBalanceAfter(newBalance);
        transaction.setDescription(request.getDescription() != null ? request.getDescription() : "Deposit");
        transactionRepository.save(transaction);
        
        log.info("Deposit successful. New balance: {}", newBalance);
        return mapToAccountResponse(updatedAccount);
    }
    
    @Transactional
    public AccountDTO.AccountResponse withdraw(Long accountId, AccountDTO.WithdrawalRequest request) {
        log.info("Processing withdrawal for account ID: {}", accountId);

        Account account = accountRepository.findByIdForUpdate(accountId)
            .orElseThrow(() -> new AccountNotFoundException("Account with ID " + accountId + " not found"));
        
        BigDecimal oldBalance = account.getBalance();
        
        if (oldBalance.compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance. Current balance: " + oldBalance);
        }
        
        BigDecimal newBalance = oldBalance.subtract(request.getAmount());
        account.setBalance(newBalance);
        
        Account updatedAccount = accountRepository.save(account);
        
        // Record transaction
        Transaction transaction = new Transaction();
        transaction.setAccountId(accountId);
        transaction.setTransactionType(Transaction.TransactionType.WITHDRAWAL);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceBefore(oldBalance);
        transaction.setBalanceAfter(newBalance);
        transaction.setDescription(request.getDescription() != null ? request.getDescription() : "Withdrawal");
        transactionRepository.save(transaction);
        
        log.info("Withdrawal successful. New balance: {}", newBalance);
        return mapToAccountResponse(updatedAccount);
    }
    
    @Transactional
    public String transfer(Long sourceAccountId, AccountDTO.TransferRequest request) {
        log.info("Processing transfer from account ID: {} to account number: {}",
                 sourceAccountId, request.getTargetAccountNumber());

        // Look up target account id first (no lock yet - just need the id to decide lock order)
        Account targetLookup = accountRepository.findByAccountNumber(request.getTargetAccountNumber())
            .orElseThrow(() -> new AccountNotFoundException("Target account not found"));

        if (sourceAccountId.equals(targetLookup.getId())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        // Acquire row locks in a consistent order (lower id first) to avoid deadlocks
        // between concurrent transfers going in opposite directions
        Long lowerId = Math.min(sourceAccountId, targetLookup.getId());
        Long higherId = Math.max(sourceAccountId, targetLookup.getId());

        Account first = accountRepository.findByIdForUpdate(lowerId)
            .orElseThrow(() -> new AccountNotFoundException("Account not found"));
        Account second = accountRepository.findByIdForUpdate(higherId)
            .orElseThrow(() -> new AccountNotFoundException("Account not found"));

        Account sourceAccount = sourceAccountId.equals(lowerId) ? first : second;
        Account targetAccount = sourceAccountId.equals(lowerId) ? second : first;

        // Check sufficient balance
        if (sourceAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance for transfer");
        }
        
        // Perform transfer
        BigDecimal sourceOldBalance = sourceAccount.getBalance();
        BigDecimal sourceNewBalance = sourceOldBalance.subtract(request.getAmount());
        sourceAccount.setBalance(sourceNewBalance);
        
        BigDecimal targetOldBalance = targetAccount.getBalance();
        BigDecimal targetNewBalance = targetOldBalance.add(request.getAmount());
        targetAccount.setBalance(targetNewBalance);
        
        accountRepository.save(sourceAccount);
        accountRepository.save(targetAccount);
        
        // Record source transaction
        Transaction sourceTransaction = new Transaction();
        sourceTransaction.setAccountId(sourceAccountId);
        sourceTransaction.setTransactionType(Transaction.TransactionType.TRANSFER_OUT);
        sourceTransaction.setAmount(request.getAmount());
        sourceTransaction.setBalanceBefore(sourceOldBalance);
        sourceTransaction.setBalanceAfter(sourceNewBalance);
        sourceTransaction.setTargetAccountId(targetAccount.getId());
        sourceTransaction.setDescription(request.getDescription() != null ? 
                                        request.getDescription() : "Transfer to " + request.getTargetAccountNumber());
        transactionRepository.save(sourceTransaction);
        
        // Record target transaction
        Transaction targetTransaction = new Transaction();
        targetTransaction.setAccountId(targetAccount.getId());
        targetTransaction.setTransactionType(Transaction.TransactionType.TRANSFER_IN);
        targetTransaction.setAmount(request.getAmount());
        targetTransaction.setBalanceBefore(targetOldBalance);
        targetTransaction.setBalanceAfter(targetNewBalance);
        targetTransaction.setTargetAccountId(sourceAccountId);
        targetTransaction.setDescription(request.getDescription() != null ? 
                                        request.getDescription() : "Transfer from " + sourceAccount.getAccountNumber());
        transactionRepository.save(targetTransaction);
        
        log.info("Transfer successful from {} to {}", sourceAccount.getAccountNumber(), 
                 targetAccount.getAccountNumber());
        return "Transfer successful. New balance: " + sourceNewBalance;
    }
    
    public List<TransactionDTO> getAccountTransactions(Long accountId) {
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new AccountNotFoundException("Account with ID " + accountId + " not found"));
        
        List<Transaction> transactions = transactionRepository.findByAccountIdOrderByTransactionDateDesc(accountId);
        return transactions.stream()
            .map(this::mapToTransactionDTO)
            .collect(Collectors.toList());
    }
    
    public BigDecimal getAccountBalance(Long accountId) {
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new AccountNotFoundException("Account with ID " + accountId + " not found"));
        return account.getBalance();
    }
    
    @Transactional
    public void deleteAccount(Long accountId) {
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new AccountNotFoundException("Account with ID " + accountId + " not found"));
        
        if (account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("Cannot delete account with positive balance");
        }
        
        accountRepository.delete(account);
        log.info("Account deleted: {}", account.getAccountNumber());
    }
    
    // Helper methods
    private String generateAccountNumber() {
        Random random = new Random();
        StringBuilder accountNumber = new StringBuilder(branchId.toUpperCase(Locale.ROOT)).append("-");
        for (int i = 0; i < 10; i++) {
            accountNumber.append(random.nextInt(10));
        }
        return accountNumber.toString();
    }
    
    private AccountDTO.AccountResponse mapToAccountResponse(Account account) {
        return new AccountDTO.AccountResponse(
            account.getId(),
            account.getAccountNumber(),
            account.getAccountHolderName(),
            account.getEmail(),
            account.getBalance(),
            account.getAccountType(),
            account.getActive(),
            account.getCreatedAt().format(DATE_FORMATTER),
            account.getUpdatedAt().format(DATE_FORMATTER)
        );
    }
    
    private TransactionDTO mapToTransactionDTO(Transaction transaction) {
        return new TransactionDTO(
            transaction.getId(),
            transaction.getAccountId(),
            transaction.getTransactionType(),
            transaction.getAmount(),
            transaction.getBalanceBefore(),
            transaction.getBalanceAfter(),
            transaction.getTargetAccountId(),
            transaction.getDescription(),
            transaction.getTransactionDate().format(DATE_FORMATTER)
        );
    }
}
