# ADR 0002: Retire the INTACCR COBOL batch by strangling it

- Status: Accepted
- Date: 2026-05-11

## Context

Daily interest accrual runs in INTACCR, a COBOL program from 1998. Its input now comes from core-ledger, but its
output is posted by an operations script. Few people can change it, and it has no tests beyond a manual check.

## Decision

1. Put INTACCR under a golden-file test in CI first (done: `legacy/intaccr/test.sh`), so behaviour is pinned.
2. Implement the same calculation in Java inside core-ledger, and prove parity against the golden files and a
   month of synthetic inputs.
3. Run both in parallel for one month-end; investigate every difference.
4. Switch posting to the Java implementation; keep INTACCR runnable for one quarter; then delete it.

Known defects in INTACCR are fixed **in COBOL first**, with the golden files updated and every changed line
explained, so the Java port targets corrected behaviour rather than copying defects.

## Consequences

- Modernisation is incremental and reversible at every step.
- The golden files become the specification; changes to them need finance sign-off.
