# ADR 0008: Derived, informational late-payment penalty

- Status: Accepted

## Context

Real installment lenders charge a penalty on overdue balances. The user chose a fixed daily rate
(amount owed × rate × days late) over a flat fee. The question is whether that penalty becomes part
of what the customer actually owes, or stays informational.

## Decision

`Agreement.accruedPenalty(asOfDate, dailyRate)` is derived at read time, the same way
`delinquencyStatus(asOfDate)` already is (ADR 0001) — nothing is persisted, and it is deliberately
**not** added to `remainingBalance()`. It sums, over every overdue installment,
`remainingAmount × dailyRate × daysLate`.

## Consequences

The API can show "what this customer would owe in penalties today" without touching the
installment-sum invariant that `Agreement.validateInstallmentPlan()` enforces everywhere else, and
without deciding — ahead of a real product/legal call — whether penalties compound, cap, or get
waived. Making the penalty collectible later is a bigger change: it would need its own installment-like
tracking (or a new line item type) rather than being folded into existing installment amounts, plus a
real decision on legal maximums, which varies by jurisdiction and isn't something to hardcode from
here.
