# ADR 0004: Combine optimistic locking with database uniqueness

- Status: Accepted

## Context

Concurrent payments can overwrite installment balances, and two requests can race after both pass an
application-level duplicate-reference check.

## Decision

Use an Agreement version for optimistic locking and a database unique constraint for external payment
references. The application performs an early duplicate check for a clear error but treats the database
constraint as the final guarantee. An optimistic conflict returns HTTP 409; the server does not silently retry.

## Consequences

Lost updates and duplicate payments are prevented. Clients must reread current state before retrying a
conflicting payment.

