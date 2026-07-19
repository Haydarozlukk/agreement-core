# Agreement Core

**English** | [Türkçe](README.tr.md)

Agreement Core is a domain-focused backend for managing installment agreements, payment allocation,
remaining balances, and agreement lifecycle transitions with explicit financial consistency rules.

This is intentionally not a generic CRUD demo. Its primary goal is to demonstrate domain modelling,
deterministic financial calculations, transaction boundaries, idempotency, concurrency handling, and
testable business rules in a modular Spring Boot application.

## Why this project exists

Installment-based agreements look simple until partial payments, rounding, overdue balances, duplicate
requests, and concurrent updates are introduced. Agreement Core makes these rules explicit and keeps
them in a framework-independent domain model.

## MVP scope

The first release supports:

- Creating customers
- Creating draft agreements
- Generating a monthly installment schedule
- Activating a valid agreement
- Cancelling a draft agreement
- Recording partial or full payments
- Allocating payments to the oldest open installment first
- Calculating remaining balance and current delinquency
- Inspecting installments and immutable payment allocations

## Deliberate non-goals

The MVP does not include authentication, Kafka, Redis, microservices, payment gateways, webhooks,
interest, penalties, currency conversion, early-settlement discounts, refunds, chargebacks, accounting
ledger entries, document storage, notifications, or active-agreement amendments.

These capabilities are deferred so the first release can prove the correctness of the agreement and
payment domain. The exclusions are architectural sequencing decisions, not assumptions that these
features are unimportant in production.

## Core business rules

- Agreement amount and installment count must be positive.
- The MVP supports TRY, USD, and EUR, each with a two-decimal monetary scale.
- A single agreement and all of its payments use the same currency.
- A schedule is monthly and starts on the explicitly supplied first due date.
- Schedule generation is allowed only once for a draft agreement.
- Installment amounts always add up exactly to the agreement total.
- The first installments are rounded down; the exact remainder is assigned to the final installment.
- A draft, closed, or cancelled agreement cannot accept payment.
- Payments are allocated to open installments by due date and then sequence number.
- Partial payments are supported; overpayments are rejected.
- An external payment reference can be recorded only once.
- A future-dated payment is rejected.
- Closing an agreement and recording its payment allocations form one database transaction.

## Status model

Lifecycle and delinquency are deliberately separate concepts.

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> ACTIVE: activate
    DRAFT --> CANCELLED: cancel
    ACTIVE --> CLOSED: remaining balance reaches zero
    CLOSED --> [*]
    CANCELLED --> [*]
```

Persisted lifecycle states are `DRAFT`, `ACTIVE`, `CLOSED`, and `CANCELLED`. `OVERDUE` is not persisted:
it is a current-date view derived from open installments. An active agreement is overdue when at least
one installment has `dueDate < asOfDate` and a positive remaining amount.

## Aggregate boundaries

```mermaid
flowchart LR
    C["Customer aggregate"]
    A["Agreement aggregate<br/>Agreement + Installments"]
    P["Payment aggregate<br/>Payment + PaymentAllocations"]
    C -- CustomerId --> A
    A -- AgreementId --> P
    P -- InstallmentId --> A
```

- `Agreement` owns the bounded installment plan and protects its financial invariants.
- `Payment` owns immutable allocation history and does not enlarge the Agreement object graph.
- Aggregate references cross boundaries by identifiers only.
- A payment use case updates Agreement and inserts Payment atomically in one PostgreSQL transaction.

## Financial example

```text
Agreement total: 1,000.00 TRY

Installments:
1. 333.33 TRY
2. 333.33 TRY
3. 333.34 TRY

Payment: 500.00 TRY

Result:
1. PAID             333.33 TRY
2. PARTIALLY_PAID   166.67 TRY
3. PENDING            0.00 TRY

Remaining balance: 500.00 TRY
```

## Architecture

The project starts as a single-module modular monolith:

```text
com.agreementcore
├── agreement
│   ├── domain
│   ├── application
│   ├── infrastructure
│   └── api
├── customer
│   └── domain
├── payment
│   ├── domain
│   ├── application
│   ├── infrastructure
│   └── api
└── shared
    └── domain
```

The dependency direction is `API -> Application -> Domain`; infrastructure implements ports owned by
the application/domain side. The domain model has no Spring or persistence annotations.

## Technology

- Java 21
- Spring Boot 4.1
- Maven
- Spring Web, Bean Validation, and RFC 9457 Problem Details
- Spring Data JPA, PostgreSQL, and Flyway
- JUnit 5, AssertJ, H2, and PostgreSQL Testcontainers
- Docker Compose and GitHub Actions

## Running locally

Prerequisites: JDK 21+ and Docker for the local PostgreSQL container. The Maven Wrapper is included.

```bash
docker compose up -d
./mvnw test
./mvnw spring-boot:run
```

On Windows PowerShell, use `./mvnw.cmd` instead.

The application uses `jdbc:postgresql://localhost:5432/agreement_core` with `agreement_core` as the
default username and password. Override `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for another
environment. Hibernate validates the schema; Flyway is the only component allowed to create or change it.

## API workflow

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/customers` | Create a customer |
| `GET` | `/api/customers/{id}` | Get a customer |
| `POST` | `/api/agreements` | Create a draft agreement |
| `POST` | `/api/agreements/{id}/installment-schedule` | Generate its monthly schedule once |
| `POST` | `/api/agreements/{id}/activate` | Activate a valid draft |
| `POST` | `/api/agreements/{id}/cancel` | Cancel a draft with a reason |
| `GET` | `/api/agreements/{id}` | Get balance, lifecycle, delinquency, and installments |
| `GET` | `/api/customers/{id}/agreements` | List a customer's agreements |
| `POST` | `/api/agreements/{id}/payments` | Record and allocate a payment |
| `GET` | `/api/agreements/{id}/payments` | Page through immutable payment history |

An executable request sequence is available in [`docs/api-examples.http`](docs/api-examples.http).
Business-rule failures use `application/problem+json` with a stable `errorCode`. Optimistic locking and
unique-record conflicts return HTTP 409; well-formed commands that violate domain rules return HTTP 422.

## Test strategy

- Pure domain tests cover rounding, month-end dates, lifecycle rules, partial/full allocation, overpayment,
  derived delinquency, currency safety, and future-dated payments.
- A transactional application test executes customer creation through persisted partial payment using the
  same Flyway migration and repository adapters as the application.
- A PostgreSQL Testcontainers test validates the migration against the real database engine. It is skipped
  automatically on machines without Docker and runs in GitHub Actions.
- The H2 database exists only in the test profile for fast local feedback; production configuration always
  targets PostgreSQL.

## Architecture decisions

The decisions behind the model are recorded in [`docs/adr`](docs/adr):

- Derived delinquency instead of a persisted `OVERDUE` lifecycle state
- Separate Agreement and Payment aggregates
- Monetary precision and schedule rounding
- Idempotency and concurrency strategy
- Deliberate MVP exclusions
- Monthly due-date policy

## Roadmap

1. **Completed MVP:** domain core, application use cases, PostgreSQL/Flyway persistence, REST API,
   Problem Details, Docker Compose, CI, executable API examples, and layered tests
2. **Next:** OpenAPI UI, coverage reporting, richer query pagination, and operational health metrics
3. **Later capabilities:** security and audit actors, reversals, amendments, provider integration,
   outbox-backed events, and notifications
