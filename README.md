# Banking Management System

A REST API for managing bank accounts — account creation, deposits, withdrawals, transfers, and transaction history — built with Spring Boot 3 and PostgreSQL.

## Features

- Create and manage accounts (savings, current, fixed deposit)
- Deposit, withdraw, and transfer funds between accounts
- Full transaction history per account, with running before/after balances
- Auto-generated unique account numbers
- Request validation with clear, field-level error messages
- Interactive API docs via Swagger UI
- **Concurrency-safe balance updates** — see [Concurrency & Data Integrity](#concurrency--data-integrity) below

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2 (Web, Data JPA, Validation) |
| Database | PostgreSQL (H2 available for quick local runs) |
| API Docs | springdoc-openapi / Swagger UI |
| Build | Maven |
| Boilerplate | Lombok |

## Architecture

```
Controller  →  Service  →  Repository  →  Database
 (HTTP,        (business     (Spring Data
  validation)   rules,        JPA)
                @Transactional)
```

- **`controller/`** — REST endpoints, request validation, HTTP status mapping
- **`service/`** — business logic: balance checks, transaction recording, transfer orchestration
- **`repository/`** — Spring Data JPA repositories for `Account` and `Transaction`
- **`entity/`** — JPA entities mapped to the `accounts` and `transactions` tables
- **`dto/`** — request/response shapes, decoupled from the entities
- **`exception/`** — domain exceptions plus a `@RestControllerAdvice` global handler

## Getting Started

### Prerequisites
- Java 17+
- Maven (or use the included `./mvnw` wrapper)
- PostgreSQL running locally, **or** switch to the bundled H2 in-memory database for zero-setup runs

### Run with PostgreSQL (default)

The app expects Postgres on `localhost:5434` (see `src/main/resources/application.properties`). Using Docker:

```bash
docker run --name banking-postgres -e POSTGRES_DB=bankingdb \
  -e POSTGRES_USER=banking -e POSTGRES_PASSWORD=banking123 \
  -p 5434:5432 -d postgres
```

Then start the app:

```bash
mvn spring-boot:run
```

### Run with H2 instead

For a quick local run with no external database, point `application.properties` at H2:

```properties
spring.datasource.url=jdbc:h2:mem:bankingdb
spring.datasource.driverClassName=org.h2.Driver
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
```

The H2 console is available at `http://localhost:8080/h2-console`.

### Explore the API

- Root endpoint (lists all routes): `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

See [QUICKSTART.md](QUICKSTART.md) for a full curl-based walkthrough (create accounts, deposit, transfer, check history).

## API Overview

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/accounts` | Create a new account |
| GET | `/api/accounts` | List all accounts |
| GET | `/api/accounts/{id}` | Get account by ID |
| GET | `/api/accounts/number/{accountNumber}` | Get account by account number |
| POST | `/api/accounts/{id}/deposit` | Deposit funds |
| POST | `/api/accounts/{id}/withdraw` | Withdraw funds |
| POST | `/api/accounts/{id}/transfer` | Transfer funds to another account |
| GET | `/api/accounts/{id}/transactions` | Get transaction history |
| GET | `/api/accounts/{id}/balance` | Get current balance |
| DELETE | `/api/accounts/{id}` | Delete an account (must have zero balance) |

## Concurrency & Data Integrity

Account balance updates use pessimistic row-level locking through JPA's
`PESSIMISTIC_WRITE` lock mode. The `AccountRepository` exposes a
`findByIdForUpdate()` query that acquires a database row lock before an account
balance is updated.

The locking behavior was validated with a PostgreSQL concurrency test. The test
creates an account with an initial balance of $1 and submits 1,000 concurrent
$10 deposits using 20 worker threads.

The test verifies:

- Expected final balance: $10,001
- Actual final balance: $10,001.00
- Expected transaction records: 1,001
- Actual transaction records: 1,001

The test passes, demonstrating that concurrent deposits preserve both the
account balance and the corresponding transaction records.

Transfers acquire locks in a consistent account-ID order to avoid deadlocks
between opposing transfers.

## Project Structure

See [PROJECT_STRUCTURE.md](PROJECT_STRUCTURE.md) for the full file layout and layer-by-layer responsibilities.

## Running Tests

```bash
mvn test
```

## Possible Extensions

- Authentication/authorization (Spring Security, JWT)
- Interest calculation and scheduled account maintenance
- Pagination on list/history endpoints
- Optimistic locking (`@Version`) as an alternative/complement to the current pessimistic locking
