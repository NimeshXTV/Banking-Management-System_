# Banking Management System - Project Structure

## Complete File Structure

```text
banking-system/
│
├── pom.xml                                      # Maven configuration
├── .gitignore                                   # Git ignore rules
├── README.md                                    # Comprehensive documentation
├── QUICKSTART.md                                # Quick start guide
│
└── src/
    ├── main/
    │   ├── java/com/banking/
    │   │   │
    │   │   ├── BankingManagementSystemApplication.java    # Main Spring Boot application
    │   │   │
    │   │   ├── controller/                      # REST Controllers
    │   │   │   ├── AccountController.java       # Account operations endpoints
    │   │   │   └── HomeController.java          # Welcome/info endpoint
    │   │   │
    │   │   ├── service/                         # Business Logic Layer
    │   │   │   └── AccountService.java          # Core banking operations
    │   │   │
    │   │   ├── repository/                      # Data Access Layer
    │   │   │   ├── AccountRepository.java       # Account data operations and row locking
    │   │   │   └── TransactionRepository.java   # Transaction data operations
    │   │   │
    │   │   ├── entity/                          # Entity Classes (Database Models)
    │   │   │   ├── Account.java                  # Account entity
    │   │   │   └── Transaction.java              # Transaction entity
    │   │   │
    │   │   ├── dto/                             # Data Transfer Objects
    │   │   │   ├── AccountDTO.java              # Account request/response DTOs
    │   │   │   └── TransactionDTO.java          # Transaction response DTO
    │   │   │
    │   │   └── exception/                       # Exception Handling
    │   │       ├── AccountNotFoundException.java
    │   │       ├── InsufficientBalanceException.java
    │   │       ├── DuplicateAccountException.java
    │   │       └── GlobalExceptionHandler.java  # Global error handler
    │   │
    │   └── resources/
    │       └── application.properties           # Application and database configuration
    │
    └── test/
        └── java/com/banking/
            ├── AccountConcurrencyTest.java
            ├── BankingManagementSystemApplicationTests.java
            └── service/
                └── AccountServiceTest.java
```

## Layer Responsibilities

### 1. Controller Layer (`controller/`)

**Purpose:** Handle HTTP requests and responses

- Receive API requests
- Validate input using `@Valid`
- Call service layer methods
- Return appropriate HTTP responses
- Map DTOs to/from JSON

**Files:**

- `AccountController.java` - All account-related endpoints
- `HomeController.java` - Welcome page with API info

### 2. Service Layer (`service/`)

**Purpose:** Implement business logic

- Process banking operations
- Enforce business rules such as balance checks
- Coordinate between controllers and repositories
- Handle transactions with `@Transactional`
- Transform entities to DTOs
- Coordinate account and transaction updates

**Files:**

- `AccountService.java` - All banking business logic

### 3. Repository Layer (`repository/`)

**Purpose:** Database operations

- Extend `JpaRepository` for CRUD operations
- Define custom query methods
- Provide account and transaction data access
- Provide pessimistic row locking for account updates
- No business logic, just data access

**Files:**

- `AccountRepository.java` - Account data operations and `PESSIMISTIC_WRITE` row locking
- `TransactionRepository.java` - Transaction data operations and transaction history queries

### 4. Entity Layer (`entity/`)

**Purpose:** Database entities

- Map Java classes to database tables using JPA annotations
- Define relationships and constraints
- Represent account and transaction data

**Files:**

- `Account.java` - Accounts table entity
- `Transaction.java` - Transactions table entity

### 5. DTO Layer (`dto/`)

**Purpose:** API request/response objects

- Separate internal models from API contracts
- Include only necessary fields
- Add validation annotations

**Files:**

- `AccountDTO.java` - Nested DTOs for account creation and banking operations
- `TransactionDTO.java` - Transaction response format

### 6. Exception Layer (`exception/`)

**Purpose:** Error handling

- Custom exceptions for specific errors
- Global exception handler for consistent error responses
- Proper HTTP status codes
- Field-level validation error responses

**Files:**

- `AccountNotFoundException.java`
- `InsufficientBalanceException.java`
- `DuplicateAccountException.java`
- `GlobalExceptionHandler.java` - Centralized error handling

## Data Flow

### Example: Deposit Operation

```text
1. Client Request
   ↓
2. AccountController.deposit()
   - Validates request (@Valid)
   - Extracts path variable (id)
   ↓
3. AccountService.deposit()
   - Acquires the account row for update
   - Finds account from repository
   - Validates business rules
   - Updates balance
   - Saves transaction record
   - Returns DTO
   ↓
4. AccountController
   - Returns ResponseEntity with DTO
   ↓
5. Client Response (JSON)
```

### Concurrent Deposit Flow

```text
Multiple concurrent requests
          ↓
   AccountService.deposit()
          ↓
 AccountRepository.findByIdForUpdate()
          ↓
 PESSIMISTIC_WRITE row lock
          ↓
 One update at a time for the same account
          ↓
 Balance + transaction record updated
```

## Key Design Patterns

### 1. Repository Pattern

- Abstraction over data access
- `JpaRepository` provides CRUD operations
- Custom repository methods provide account and transaction queries
- Row-level locking is handled at the repository layer

### 2. Service Layer Pattern

- Business logic separated from controllers
- Reusable across different controllers
- Coordinates account balance and transaction updates

### 3. DTO Pattern

- Decouples API from internal models
- Controls what data is exposed
- Provides validation for incoming requests

### 4. Dependency Injection

- Spring manages object creation and dependencies
- Lombok can generate required constructors
- Services and repositories are injected where required

### 5. Transaction Management

- `@Transactional` ensures related database operations execute within a transaction
- Automatic rollback on transaction failure
- Used to maintain consistency between account balances and transaction records

### 6. Pessimistic Locking

- `PESSIMISTIC_WRITE` is used when an account balance is updated
- The database row is locked before the balance is read and modified
- Prevents concurrent updates to the same account from overwriting each other
- Allows operations on different account rows to proceed independently

## Concurrency Testing

### `AccountConcurrencyTest.java`

The project includes a concurrency test that validates account balance updates under simultaneous deposits.

The test:

- Creates an account with an initial balance of `$1`
- Submits `1,000` deposit operations
- Uses a fixed thread pool with `20` worker threads
- Deposits `$10` for each operation
- Waits for all concurrent operations to complete
- Verifies the final account balance
- Verifies the number of persisted transaction records

Expected result:

```text
Initial balance:        $1
Deposits:               1,000
Deposit amount:         $10
Expected final balance: $10,001
Expected transactions:  1,001
```

The test verifies that the actual balance and transaction count match the expected values.

## Configuration Files

### `pom.xml`

Defines project dependencies and build configuration:

- Spring Boot 3.2
- Spring Web
- Spring Data JPA
- PostgreSQL Driver
- H2
- Validation
- Lombok
- Spring Boot Test
- Springdoc OpenAPI

### `application.properties`

Contains:

- Application name
- Server port
- PostgreSQL datasource configuration
- JPA/Hibernate configuration
- SQL logging
- Application logging levels

The default configuration connects to PostgreSQL on:

```text
localhost:5434
```

## Annotations Reference

### Entity Annotations

- `@Entity` - Marks class as JPA entity
- `@Table` - Specifies table name
- `@Id` - Primary key
- `@GeneratedValue` - Auto-generated values
- `@Column` - Column properties
- `@Enumerated` - For enum types

### Spring Annotations

- `@SpringBootApplication` - Main application configuration
- `@RestController` - REST controller
- `@Service` - Service layer component
- `@Repository` - Data access component
- `@RequestMapping` - Base URL mapping
- `@GetMapping`, `@PostMapping`, etc. - HTTP methods
- `@PathVariable` - Extract URL variables
- `@RequestBody` - Parse JSON body
- `@Valid` - Enable validation
- `@Transactional` - Transaction management

### JPA Locking Annotations

- `@Lock` - Specifies the lock mode for a repository query
- `LockModeType.PESSIMISTIC_WRITE` - Acquires a database write lock on the selected row

### Validation Annotations

- `@NotNull` - Field cannot be null
- `@NotBlank` - String cannot be blank
- `@Email` - Valid email format
- `@Positive` - Number must be positive

### Lombok Annotations

- `@Data` - Getters, setters, toString, equals, hashCode
- `@NoArgsConstructor` - No-argument constructor
- `@AllArgsConstructor` - All-argument constructor
- `@RequiredArgsConstructor` - Constructor for final fields
- `@Slf4j` - Logger instance

## Database Schema

### Accounts Table

```sql
CREATE TABLE accounts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    account_number VARCHAR(20) UNIQUE NOT NULL,
    account_holder_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    balance DECIMAL(15,2) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
```

### Transactions Table

```sql
CREATE TABLE transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    account_id BIGINT NOT NULL,
    transaction_type VARCHAR(20) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    balance_before DECIMAL(15,2),
    balance_after DECIMAL(15,2),
    target_account_id BIGINT,
    description VARCHAR(500),
    transaction_date TIMESTAMP NOT NULL
);
```

## Testing

### Automated Tests

The project currently includes:

- `AccountServiceTest.java` - Account service tests
- `AccountConcurrencyTest.java` - Concurrent deposit consistency test
- `BankingManagementSystemApplicationTests.java` - Spring Boot application context test

### Concurrency Test

Run the concurrency test with:

```bash
mvn -Dtest=AccountConcurrencyTest test
```

The test uses the configured PostgreSQL database and verifies concurrent deposits against the persisted account balance and transaction records.

### Full Test Suite

Run all tests with:

```bash
mvn test
```

### Manual Testing

1. Use curl commands from `QUICKSTART.md`
2. Use Postman or Insomnia
3. Use Swagger UI to explore the API
4. Inspect PostgreSQL data when verifying account and transaction state

## Extension Ideas

1. **Security:**
    - Add Spring Security
    - Implement JWT authentication
    - Role-based access control

2. **Advanced Features:**
    - Interest calculation
    - Scheduled tasks for maintenance
    - Account statements (PDF)
    - Email notifications
    - Multi-currency support

3. **Technical Improvements:**
    - Add caching (Redis)
    - Implement pagination
    - Add API documentation (Swagger)
    - Add more comprehensive tests
    - Add monitoring (Actuator)
    - Explore optimistic locking with `@Version` as an alternative to pessimistic locking

4. **Business Features:**
    - Loan management
    - Fixed deposits
    - Recurring deposits
    - Bill payments
    - Card management

---