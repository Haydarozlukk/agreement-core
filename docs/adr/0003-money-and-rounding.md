# ADR 0003: Use scale-two Money and explicit schedule rounding

- Status: Accepted

## Context

Binary floating point cannot represent all decimal monetary values exactly. Equal installment division can
also lose or create minor units through rounding.

## Decision

Use `BigDecimal` behind a `Money` value object. The MVP supports TRY, USD, and EUR with scale 2 and
`HALF_UP` normalization. Schedule generation divides the first installments with scale 2 and `DOWN`, then
assigns the exact remainder to the final installment.

The agreement amount must contain at least one minor unit per installment. All generated installment values
must be positive and use the agreement currency.

## Consequences

Installment totals exactly equal agreement totals. Currencies with zero or three fraction digits are outside
the MVP and must be introduced through an explicit currency policy later.

