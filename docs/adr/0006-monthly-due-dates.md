# ADR 0006: Generate monthly due dates from the first due date

- Status: Accepted

## Context

Adding one month iteratively can drift after a short month. For example, January 31 to February 28 and then
one more month would produce March 28.

## Decision

The MVP accepts an explicit `firstDueDate` and supports monthly schedules only. Installment `n` uses
`firstDueDate.plusMonths(n - 1)` rather than adding a month to the previous installment.

## Consequences

Month-end behavior is deterministic: January 31 produces February 28 and March 31. Other frequencies and
business-calendar adjustments remain roadmap items.

