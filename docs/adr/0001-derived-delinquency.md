# ADR 0001: Derive delinquency instead of persisting OVERDUE

- Status: Accepted

## Context

An agreement can become overdue solely because time passes. Persisting `OVERDUE` in the lifecycle
column would allow stored state to become stale without a command or transaction.

## Decision

Persist only `DRAFT`, `ACTIVE`, `CLOSED`, and `CANCELLED`. Derive `CURRENT`, `OVERDUE`, or
`NOT_APPLICABLE` at read time from lifecycle, due dates, paid amounts, and an explicit `asOfDate`.

## Consequences

Reads always expose current delinquency without a scheduler. Historical as-of delinquency is not an MVP
guarantee and would require a ledger or temporal model later.

