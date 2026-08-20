# Banking Management System - Project Structure

## Complete File Structure

```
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
    │   │   │   ├── AccountRepository.java       # Account data operations
    │   │   │   └── TransactionRepository.java   # Transaction data operations
    │   │   │
    │   │   ├── model/                           # Entity Classes (Database Models)
    │   │   │   ├── Account.java                 # Account entity
    │   │   │   └── Transaction.java             # Transaction entity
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
    │       └── application.properties           # Application configuration
    │
    └── test/
        └── java/com/banking/                    # Test directory (ready for tests)
```

## Layer Responsibilities

### 1. Controller Layer (`controller/`)
**Purpose:** Handle HTTP requests and responses
- Receive API requests
- Validate input using @Valid
- Call service layer methods
- Return appropriate HTTP responses
- Map DTOs to/from JSON

**Files:**
- `AccountController.java` - All account-related endpoints
- `HomeController.java` - Welcome page with API info

### 2. Service Layer (`service/`)
**Purpose:** Implement business logic
- Process banking operations
- Enforce business rules (balance checks, validation)
- Coordinate between controllers and repositories
- Handle transactions with @Transactional
- Transform entities to DTOs

**Files:**
- `AccountService.java` - All banking business logic

### 3. Repository Layer (`repository/`)
**Purpose:** Database operations
- Extend JpaRepository for CRUD operations
- Define custom query methods
- No business logic, just data access

**Files:**
- `AccountRepository.java` - Account data operations
- `TransactionRepository.java` - Transaction data operations

### 4. Model Layer (`model/`)
**Purpose:** Database entities
- Map to database tables using JPA annotations
- Define relationships and constraints
- Include validation rules

**Files:**
- `Account.java` - Accounts table entity
- `Transaction.java` - Transactions table entity

### 5. DTO Layer (`dto/`)
**Purpose:** API request/response objects
- Separate internal models from API contracts
- Include only necessary fields
- Add validation annotations

**Files:**
- `AccountDTO.java` - Nested DTOs for account operations
- `TransactionDTO.java` - Transaction response format

### 6. Exception Layer (`exception/`)
**Purpose:** Error handling
- Custom exceptions for specific errors
- Global exception handler for consistent error responses
- Proper HTTP status codes

**Files:**
- Custom exception classes
- `GlobalExceptionHandler.java` - Centralized error handling

## Data Flow

### Example: Deposit Operation

```
1. Client Request
   ↓
2. AccountController.deposit()
   - Validates request (@Valid)
   - Extracts path variable (id)
   ↓
3. AccountService.deposit()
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

## Key Design Patterns

### 1. Repository Pattern
- Abstraction over data access
- JpaRepository provides CRUD operations

### 2. Service Layer Pattern
- Business logic separated from controllers
- Reusable across different controllers

### 3. DTO Pattern
- Decouples API from internal models
- Controls what data is exposed

### 4. Dependency Injection
- @RequiredArgsConstructor (Lombok)
- Spring manages object creation

### 5. Transaction Management
- @Transactional ensures data consistency
- Automatic rollback on errors

## Configuration Files

### pom.xml
- Defines project dependencies
- Spring Boot, JPA, H2, Validation, Lombok
- Build configuration

### application.properties
- Server configuration (port)
- Database configuration (H2)
- JPA/Hibernate settings
- Logging levels

## Annotations Reference

### Entity Annotations
- `@Entity` - Marks class as JPA entity
- `@Table` - Specifies table name
- `@Id` - Primary key
- `@GeneratedValue` - Auto-generated values
- `@Column` - Column properties
- `@Enumerated` - For enum types

### Spring Annotations
- `@SpringBootApplication` - Main app configuration
- `@RestController` - REST controller
- `@Service` - Service layer component
- `@Repository` - Data access component
- `@RequestMapping` - Base URL mapping
- `@GetMapping`, `@PostMapping`, etc. - HTTP methods
- `@PathVariable` - Extract URL variables
- `@RequestBody` - Parse JSON body
- `@Valid` - Enable validation
- `@Transactional` - Transaction management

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

## Testing Tips

1. **Manual Testing:**
   - Use curl commands (see QUICKSTART.md)
   - Use Postman or Insomnia
   - Access H2 console for database verification

2. **Unit Testing (TODO):**
   - Test service methods
   - Mock repositories
   - Verify business logic

3. **Integration Testing (TODO):**
   - Test API endpoints
   - Verify database operations
   - Test error scenarios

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
   - Write comprehensive tests
   - Add monitoring (Actuator)

4. **Business Features:**
   - Loan management
   - Fixed deposits
   - Recurring deposits
   - Bill payments
   - Card management

---

This structure follows Spring Boot best practices and provides a solid foundation for learning enterprise application development.
