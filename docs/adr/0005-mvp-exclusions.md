# ADR 0005: Defer distributed and secondary capabilities

- Status: Accepted

## Context

Security, messaging, caching, gateways, reversals, accounting, document storage, notifications, and complex
amendments are important production concerns but do not validate the initial agreement-allocation model.

## Decision

Keep the first release as a modular monolith focused on lifecycle, schedule generation, payment allocation,
financial consistency, persistence constraints, and tests. Record excluded capabilities in the roadmap.

## Consequences

The repository can demonstrate depth rather than many unfinished integrations. It must not be described as
production-ready until security and operational controls are added.

