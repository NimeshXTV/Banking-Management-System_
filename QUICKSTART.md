# Quick Start Guide

## Running the Application

1. **Navigate to the project directory:**
   ```bash
   cd banking-system
   ```

2. **Run with Maven:**
   ```bash
   mvn spring-boot:run
   ```

3. **Test the API:**
   
   Open your browser and go to: `http://localhost:8080`
   
   You'll see the API documentation with all available endpoints.

## Quick Test Scenario

### Step 1: Create Two Accounts

**Account 1 - Alice:**
```bash
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{
    "accountHolderName": "Alice Johnson",
    "email": "alice@example.com",
    "initialDeposit": 5000.00,
    "accountType": "SAVINGS"
  }'
```

**Account 2 - Bob:**
```bash
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{
    "accountHolderName": "Bob Smith",
    "email": "bob@example.com",
    "initialDeposit": 3000.00,
    "accountType": "CURRENT"
  }'
```

### Step 2: View All Accounts
```bash
curl http://localhost:8080/api/accounts
```

Note the account numbers generated for both accounts.

### Step 3: Deposit Money to Alice's Account
```bash
curl -X POST http://localhost:8080/api/accounts/1/deposit \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 1000.00,
    "description": "Bonus payment"
  }'
```

### Step 4: Transfer from Alice to Bob
```bash
curl -X POST http://localhost:8080/api/accounts/1/transfer \
  -H "Content-Type: application/json" \
  -d '{
    "targetAccountNumber": "ACC[Bob_Account_Number]",
    "amount": 500.00,
    "description": "Loan repayment"
  }'
```
Replace `[Bob_Account_Number]` with Bob's actual account number from Step 2.

### Step 5: Check Transaction History
```bash
curl http://localhost:8080/api/accounts/1/transactions
curl http://localhost:8080/api/accounts/2/transactions
```

### Step 6: Check Balances
```bash
curl http://localhost:8080/api/accounts/1/balance
curl http://localhost:8080/api/accounts/2/balance
```

## Using Postman

1. Import the endpoints into Postman
2. Set base URL: `http://localhost:8080`
3. Use the same JSON payloads as shown above

## Accessing H2 Database Console

1. Open browser: `http://localhost:8080/h2-console`
2. Enter connection details:
   - JDBC URL: `jdbc:h2:mem:bankingdb`
   - Username: `sa`
   - Password: (leave empty)
3. Click "Connect"
4. Run SQL queries:
   ```sql
   SELECT * FROM accounts;
   SELECT * FROM transactions;
   ```

## Common Issues

**Port already in use:**
- Change port in `application.properties`: `server.port=8081`

**Maven not found:**
- Install Maven or use the Maven wrapper: `./mvnw spring-boot:run`

**Java version mismatch:**
- Ensure Java 17+ is installed: `java -version`

## Next Steps

1. Try creating more accounts
2. Test insufficient balance scenarios
3. Explore the H2 console to see data changes
4. Add more features based on the suggestions in README.md

Enjoy learning Spring Boot! 🚀
