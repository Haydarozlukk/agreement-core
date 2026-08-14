# ADR 0007: Stateless JWT authentication with two staff roles

- Status: Accepted

## Context

The MVP exposed every endpoint without authentication (ADR 0005). Moving toward a deployable
application that manages real customer and payment data means every endpoint must require an
authenticated actor before this can go anywhere near production traffic.

## Decision

Authenticate staff (not customers — there is no customer-facing login) with a self-issued, stateless
JWT: `POST /api/auth/login` verifies a username/password against a bcrypt hash and returns a signed
token; a servlet filter reads `Authorization: Bearer` on every subsequent request. No sessions, no
cookies, no CSRF surface. Two roles: `ADMIN` (can also manage staff accounts) and `OPERATOR`
(day-to-day customers/agreements/payments). Login is rate-limited per username+IP with an in-memory
sliding window. The first `ADMIN` account is created at startup from environment variables
(`ADMIN_BOOTSTRAP_USERNAME`/`ADMIN_BOOTSTRAP_PASSWORD`) when no account exists yet, since account
creation itself requires an `ADMIN` token. Mutating requests are recorded to an `audit_log` table
(actor, method, path, status) for after-the-fact review.

## Consequences

Every business endpoint now requires a valid token; 401/403 responses are shaped as the same RFC 9457
problem+json used elsewhere, even though they originate from the security filter chain rather than
`ApiExceptionHandler`. The JWT secret must be at least 32 characters and is read from `JWT_SECRET`;
the application fails fast at startup if it is missing or too short, rather than booting with a weak
key. Because sessions are stateless, a compromised token cannot be revoked before it expires
(`JWT_EXPIRATION_MINUTES`, default 60) — there is no token blocklist yet. The login rate limiter is
in-memory and per-process; it protects a single backend instance and would need a shared store
(e.g. Redis) if this ever runs as more than one replica.
