# ADR 0001: Append-only double-entry ledger with balances derived from postings

- Status: Accepted
- Date: 2026-02-16

## Context

The ledger is the book of record. Auditors must be able to reconstruct any balance at any time, and upstream
systems (payments-hub, card settlement, billing) retry on timeouts.

## Decision

- Every change is a journal entry of two or more postings that balance per currency.
- Entries are immutable. Corrections are reversing entries.
- Balances are derived from postings, not stored as mutable columns.
- Each entry carries a unique `externalReference` from its source, making posting idempotent.
- Posting and hold placement run at SERIALIZABLE isolation so concurrent debits cannot overdraw an account.

## Consequences

- Any balance can be recomputed and explained line by line.
- Deriving balances by scanning postings gets slower as history grows; balance snapshots will be needed before
  production volumes (tracked as an issue).
- Serializable transactions can fail under contention; callers retry with the same external reference.
