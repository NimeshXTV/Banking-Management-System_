package com.banking;

import com.banking.dto.AccountDTO;
import com.banking.entity.Account;
import com.banking.repository.TransactionRepository;
import com.banking.service.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class AccountConcurrencyTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    void concurrentDepositsShouldPreserveEveryUpdate() throws Exception {

        // Create a test account with $1 initial balance
        AccountDTO.CreateAccountRequest request =
                new AccountDTO.CreateAccountRequest(
                        "Concurrency Test",
                        "concurrency-" + System.nanoTime() + "@example.com",
                        BigDecimal.ONE,
                        Account.AccountType.SAVINGS
                );

        AccountDTO.AccountResponse account =
                accountService.createAccount(request);

        Long accountId = account.getId();

        System.out.println("Test account ID: " + accountId);
        System.out.println("Initial balance: " + account.getBalance());

        int numberOfDeposits = 1_000;
        BigDecimal depositAmount = BigDecimal.TEN;

        ExecutorService executor =
                Executors.newFixedThreadPool(20);

        CountDownLatch startSignal =
                new CountDownLatch(1);

        List<Future<?>> futures =
                new ArrayList<>();

        for (int i = 0; i < numberOfDeposits; i++) {
            futures.add(
                    executor.submit(() -> {

                        startSignal.await();

                        AccountDTO.DepositRequest depositRequest =
                                new AccountDTO.DepositRequest(
                                        depositAmount,
                                        "Concurrency test"
                                );

                        accountService.deposit(
                                accountId,
                                depositRequest
                        );

                        return null;
                    })
            );
        }

        System.out.println("Submitted " + numberOfDeposits + " deposit tasks");

        startSignal.countDown();

        for (Future<?> future : futures) {
            future.get();
        }

        executor.shutdown();

        // Initial balance = $1
        // 1,000 deposits × $10 = $10,000
        // Expected final balance = $10,001

        BigDecimal expectedBalance = BigDecimal.ONE.add(depositAmount.multiply(BigDecimal.valueOf(numberOfDeposits)));

        AccountDTO.AccountResponse finalAccount = accountService.getAccountById(accountId);

        System.out.println("Expected balance: " + expectedBalance);

        System.out.println("Actual balance:   " + finalAccount.getBalance());

        // Verify
        assertEquals(0, expectedBalance.compareTo(finalAccount.getBalance()));

        int expectedTransactionCount = numberOfDeposits + 1;

        int actualTransactionCount =
                transactionRepository
                        .findByAccountIdOrderByTransactionDateDesc(accountId)
                        .size();

        System.out.println("Expected transactions: " + expectedTransactionCount);

        System.out.println("Actual transactions:   " + actualTransactionCount);

        assertEquals(expectedTransactionCount, actualTransactionCount);
    }
}