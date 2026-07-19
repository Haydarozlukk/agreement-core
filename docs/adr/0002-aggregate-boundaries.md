# ADR 0002: Separate Agreement and Payment aggregates

- Status: Accepted

## Context

Agreement must protect the installment-plan total and current paid amounts. Loading an unbounded payment
history whenever Agreement changes would make the aggregate grow indefinitely.

## Decision

Agreement owns Installments. Payment is a separate aggregate and owns PaymentAllocations. Cross-aggregate
references use IDs only. The record-payment application use case may update both aggregates in one local
database transaction.

## Consequences

Agreement remains bounded while Payment provides immutable allocation history. The application service is
responsible for orchestration and transactionality.

