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

Every endpoint requires a staff JWT (see [Authentication](#authentication)); there is no
customer-facing login. A React admin app in [`frontend/`](frontend) consumes the same API.

## Deliberate non-goals

The MVP does not include Kafka, Redis, microservices, payment gateways, webhooks, interest,
penalties, currency conversion, early-settlement discounts, refunds, chargebacks, accounting ledger
entries, document storage, notifications, or active-agreement amendments.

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
├── user
│   ├── domain
│   ├── application
│   ├── infrastructure
│   └── api
└── shared
    ├── domain
    ├── application
    └── infrastructure
```

The dependency direction is `API -> Application -> Domain`; infrastructure implements ports owned by
the application/domain side. The domain model has no Spring or persistence annotations.

## Technology

- Java 21
- Spring Boot 4.1, Spring Security (stateless JWT)
- Maven
- Spring Web, Bean Validation, and RFC 9457 Problem Details
- Spring Data JPA, PostgreSQL, and Flyway
- springdoc-openapi (Swagger UI, authenticated)
- JUnit 5, AssertJ, MockMvc, H2, and PostgreSQL Testcontainers
- React + Vite + TypeScript admin frontend ([`frontend/`](frontend))
- Docker Compose, Docker (production images + Caddy reverse proxy), and GitHub Actions (CI + CD)

## Authentication

Every `/api/**` endpoint (other than `/api/auth/login` and `/actuator/health`) requires a bearer JWT
obtained from `POST /api/auth/login`. Two staff roles exist: `ADMIN` (also manages staff accounts via
`/api/users`) and `OPERATOR` (day-to-day customers/agreements/payments). The first `ADMIN` account is
created at startup from `ADMIN_BOOTSTRAP_USERNAME`/`ADMIN_BOOTSTRAP_PASSWORD` when none exists yet.
Login attempts are rate-limited per username+IP, and every mutating request is recorded to an
`audit_log` table. See [ADR 0007](docs/adr/0007-authentication-and-authorization.md) for the full
rationale.

## Running locally

Prerequisites: JDK 21+, Node 20+, and Docker for the local PostgreSQL container. The Maven Wrapper is
included.

```bash
docker compose up -d
JWT_SECRET=$(openssl rand -base64 48) \
ADMIN_BOOTSTRAP_USERNAME=admin \
ADMIN_BOOTSTRAP_PASSWORD=change-this-dev-password \
  ./mvnw spring-boot:run
```

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

The frontend dev server proxies `/api/**` to `http://localhost:8080`, so open the printed Vite URL
(typically `http://localhost:5173`) and sign in with the bootstrap admin credentials above.

On Windows PowerShell, use `./mvnw.cmd`, and set the environment variables with `$env:NAME = "value"`
instead of the `NAME=value` prefix form.

The backend uses `jdbc:postgresql://localhost:5432/agreement_core` with `agreement_core` as the
default database username and password. Override `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for
another environment. Hibernate validates the schema; Flyway is the only component allowed to create
or change it. Run `./mvnw test` (no extra environment variables needed — the test profile supplies
its own) to run the full suite.

## Deploying

[`docs/deployment.md`](docs/deployment.md) is a runbook for running the backend, frontend, and
Postgres together on a server via `docker-compose.prod.yml`, with Caddy handling automatic HTTPS for
a real domain. `.github/workflows/cd.yml` builds and publishes both images to GHCR on every push to
`main`.

## API workflow

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/auth/login` | Authenticate and receive a JWT |
| `POST` | `/api/users` | Create a staff account (ADMIN only) |
| `GET` | `/api/users` | List staff accounts (ADMIN only) |
| `POST` | `/api/customers` | Create a customer |
| `GET` | `/api/customers/{id}` | Get a customer |
| `GET` | `/api/customers` | Search/list customers (paginated) |
| `POST` | `/api/agreements` | Create a draft agreement |
| `POST` | `/api/agreements/{id}/installment-schedule` | Generate its monthly schedule once |
| `POST` | `/api/agreements/{id}/activate` | Activate a valid draft |
| `POST` | `/api/agreements/{id}/cancel` | Cancel a draft with a reason |
| `GET` | `/api/agreements/{id}` | Get balance, lifecycle, delinquency, and installments |
| `GET` | `/api/agreements` | List agreements (paginated) |
| `GET` | `/api/customers/{id}/agreements` | List a customer's agreements |
| `POST` | `/api/agreements/{id}/payments` | Record and allocate a payment |
| `GET` | `/api/agreements/{id}/payments` | Page through immutable payment history |

An executable request sequence is available in [`docs/api-examples.http`](docs/api-examples.http).
Business-rule failures use `application/problem+json` with a stable `errorCode`. Optimistic locking and
unique-record conflicts return HTTP 409; well-formed commands that violate domain rules return HTTP
422; missing/invalid tokens return 401 and role violations return 403 in the same problem+json shape.
Swagger UI is available at `/swagger-ui.html` (authenticated).

## Test strategy

- Pure domain tests cover rounding, month-end dates, lifecycle rules, partial/full allocation, overpayment,
  derived delinquency, currency safety, and future-dated payments.
- A transactional application test executes customer creation through persisted partial payment using the
  same Flyway migration and repository adapters as the application, including the new listing endpoints.
- A `MockMvc`-based security test drives the real filter chain: unauthenticated rejection, invalid
  credentials, a full login-to-authenticated-request round trip, role enforcement (`ADMIN` vs
  `OPERATOR`), and login rate-limiting.
- Unit tests cover JWT issuance/parsing/tampering and the login rate limiter's lockout window.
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
- Stateless JWT authentication with two staff roles

## Roadmap

1. **Completed MVP:** domain core, application use cases, PostgreSQL/Flyway persistence, REST API,
   Problem Details, Docker Compose, CI, executable API examples, and layered tests
2. **Completed:** JWT authentication and RBAC, audit logging, login rate limiting, OpenAPI/Swagger UI,
   paginated customer/agreement listing, a React admin frontend, and production Docker/Compose/CD
   deployment artifacts
3. **Next:** coverage reporting, richer query filters, a token revocation/blocklist, and operational
   metrics beyond `/actuator/health`
4. **Later capabilities:** reversals, amendments, provider integration, outbox-backed events, and
   notifications
