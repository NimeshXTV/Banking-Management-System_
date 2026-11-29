package com.banking.service;

import com.banking.dto.AccountDTO;
import com.banking.entity.Account;
import com.banking.entity.Transaction;
import com.banking.exception.AccountNotFoundException;
import com.banking.exception.DuplicateAccountException;
import com.banking.exception.InsufficientBalanceException;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AccountService — critical money-movement paths.
 * Repositories are mocked; no Spring context or database involved.
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private AccountService accountService;

    private Account account;

    /** Builds a persisted-looking account (timestamps set, as @PrePersist would) */
    private Account buildAccount(Long id, String accountNumber, String email, BigDecimal balance) {
        Account a = new Account();
        a.setId(id);
        a.setAccountNumber(accountNumber);
        a.setAccountHolderName("Test User");
        a.setEmail(email);
        a.setBalance(balance);
        a.setAccountType(Account.AccountType.SAVINGS);
        a.setActive(true);
        a.setCreatedAt(LocalDateTime.now());
        a.setUpdatedAt(LocalDateTime.now());
        return a;
    }

    @BeforeEach
    void setUp() {
        account = buildAccount(1L, "A-1234567890", "test@example.com", new BigDecimal("1000.00"));
    }

    // ---------- createAccount ----------

    @Test
    @DisplayName("createAccount: success returns response and records initial deposit")
    void createAccount_success() {
        AccountDTO.CreateAccountRequest request = new AccountDTO.CreateAccountRequest(
                "Test User", "test@example.com", new BigDecimal("1000.00"), Account.AccountType.SAVINGS);

        when(accountRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> {
            Account a = inv.getArgument(0);
            a.setId(1L);
            a.setCreatedAt(LocalDateTime.now());
            a.setUpdatedAt(LocalDateTime.now());
            return a;
        });

        AccountDTO.AccountResponse response = accountService.createAccount(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("1000.00"), response.getBalance());
        assertEquals("test@example.com", response.getEmail());
        assertTrue(response.getAccountNumber().startsWith("A-"));
        // Initial deposit must be recorded as a transaction
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("createAccount: account number uses the configured branch prefix")
    void createAccount_usesBranchPrefix() {
        ReflectionTestUtils.setField(accountService, "branchId", "B");
        AccountDTO.CreateAccountRequest request = new AccountDTO.CreateAccountRequest(
                "Branch B User", "branch-b@example.com", new BigDecimal("500.00"), Account.AccountType.SAVINGS);

        when(accountRepository.existsByEmail("branch-b@example.com")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> {
            Account saved = inv.getArgument(0);
            saved.setId(1L);
            saved.setCreatedAt(LocalDateTime.now());
            saved.setUpdatedAt(LocalDateTime.now());
            return saved;
        });

        AccountDTO.AccountResponse response = accountService.createAccount(request);

        assertTrue(response.getAccountNumber().startsWith("B-"));
    }

    @Test
    @DisplayName("createAccount: duplicate email throws DuplicateAccountException")
    void createAccount_duplicateEmail_throws() {
        AccountDTO.CreateAccountRequest request = new AccountDTO.CreateAccountRequest(
                "Test User", "test@example.com", new BigDecimal("1000.00"), Account.AccountType.SAVINGS);

        when(accountRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThrows(DuplicateAccountException.class, () -> accountService.createAccount(request));
        verify(accountRepository, never()).save(any());
    }

    // ---------- deposit ----------

    @Test
    @DisplayName("deposit: success increases balance and records transaction")
    void deposit_success() {
        AccountDTO.DepositRequest request = new AccountDTO.DepositRequest(new BigDecimal("500.00"), "Salary");

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        AccountDTO.AccountResponse response = accountService.deposit(1L, request);

        assertEquals(new BigDecimal("1500.00"), response.getBalance());
        verify(transactionRepository).save(argThat(t ->
                t.getTransactionType() == Transaction.TransactionType.DEPOSIT
                        && t.getAmount().compareTo(new BigDecimal("500.00")) == 0));
    }

    @Test
    @DisplayName("deposit: unknown account throws AccountNotFoundException")
    void deposit_accountNotFound_throws() {
        when(accountRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        AccountDTO.DepositRequest request = new AccountDTO.DepositRequest(new BigDecimal("500.00"), null);
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit(99L, request));
    }

    // ---------- withdraw ----------

    @Test
    @DisplayName("withdraw: success decreases balance and records transaction")
    void withdraw_success() {
        AccountDTO.WithdrawalRequest request = new AccountDTO.WithdrawalRequest(new BigDecimal("200.00"), "ATM");

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        AccountDTO.AccountResponse response = accountService.withdraw(1L, request);

        assertEquals(new BigDecimal("800.00"), response.getBalance());
        verify(transactionRepository).save(argThat(t ->
                t.getTransactionType() == Transaction.TransactionType.WITHDRAWAL));
    }

    @Test
    @DisplayName("withdraw: amount over balance throws InsufficientBalanceException, no save happens")
    void withdraw_insufficientBalance_throws() {
        AccountDTO.WithdrawalRequest request = new AccountDTO.WithdrawalRequest(new BigDecimal("10000.00"), null);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));

        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(1L, request));
        // Balance must remain untouched
        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    // ---------- transfer ----------

    @Test
    @DisplayName("transfer: success moves money and records both sides of the audit trail")
    void transfer_success() {
        Account target = buildAccount(2L, "A-0987654321", "bob@example.com", new BigDecimal("500.00"));
        AccountDTO.TransferRequest request = new AccountDTO.TransferRequest(
                "A-0987654321", new BigDecimal("300.00"), "Rent");

        when(accountRepository.findByAccountNumber("A-0987654321")).thenReturn(Optional.of(target));
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));

        String result = accountService.transfer(1L, request);

        assertTrue(result.contains("Transfer successful"));
        assertEquals(new BigDecimal("700.00"), account.getBalance());  // 1000 - 300
        assertEquals(new BigDecimal("800.00"), target.getBalance());   // 500 + 300
        // Two transaction records: TRANSFER_OUT for source, TRANSFER_IN for target
        verify(transactionRepository, times(2)).save(any(Transaction.class));
    }

    @Test
    @DisplayName("transfer: same source and target account throws IllegalArgumentException")
    void transfer_sameAccount_throws() {
        AccountDTO.TransferRequest request = new AccountDTO.TransferRequest(
                "A-1234567890", new BigDecimal("300.00"), null);

        when(accountRepository.findByAccountNumber("A-1234567890")).thenReturn(Optional.of(account));

        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(1L, request));
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("transfer: insufficient balance throws and no money moves")
    void transfer_insufficientBalance_throws() {
        Account target = buildAccount(2L, "A-0987654321", "bob@example.com", new BigDecimal("500.00"));
        AccountDTO.TransferRequest request = new AccountDTO.TransferRequest(
                "A-0987654321", new BigDecimal("10000.00"), null);

        when(accountRepository.findByAccountNumber("A-0987654321")).thenReturn(Optional.of(target));
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));

        assertThrows(InsufficientBalanceException.class, () -> accountService.transfer(1L, request));
        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        assertEquals(new BigDecimal("500.00"), target.getBalance());
        verify(transactionRepository, never()).save(any());
    }

    // ---------- deleteAccount ----------

    @Test
    @DisplayName("deleteAccount: zero balance deletes successfully")
    void deleteAccount_success() {
        account.setBalance(BigDecimal.ZERO);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        assertDoesNotThrow(() -> accountService.deleteAccount(1L));
        verify(accountRepository).delete(account);
    }

    @Test
    @DisplayName("deleteAccount: positive balance throws IllegalStateException, account kept")
    void deleteAccount_positiveBalance_throws() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        assertThrows(IllegalStateException.class, () -> accountService.deleteAccount(1L));
        verify(accountRepository, never()).delete(any());
    }
}
