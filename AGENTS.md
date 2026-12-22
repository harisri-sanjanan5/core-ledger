# AGENTS.md

Rules for AI coding agents working in `core-ledger`, Aurenor Bank's book of record for customer and general-ledger
balances. The ledger must always balance, and history must never change.

## What an agent may do

- Pick up issues labelled `agent-ready`. One issue per branch (`agent/<issue>-<slug>`), one branch per PR.
- Change code, tests and docs needed for the issue; add new Flyway migrations.
- Work on the legacy COBOL batch in `legacy/` when an issue asks for it, keeping the golden test green or updating
  the golden files with an explanation of every changed line.

## What an agent must not do

- Merge, approve or dismiss reviews; push to `main`; force-push.
- Update or delete journal entries or postings, in code or in SQL. Corrections are new reversing entries.
- Bypass `LedgerService` to write postings (for example, direct SQL inserts in application code).
- Relax a posting rule (balancing, currency match, account status, available-balance check) to make a test pass.
- Use `double` or `float` for money, or round without an explicit `RoundingMode`.
- Edit applied migrations (`V1`-`V3`). Regenerate seed data only through `docs/seed-data.md`.
- Modify `.github/workflows`, `CODEOWNERS` or this file unless the issue explicitly asks for it.

## Build and verify

```bash
mvn -B verify                   # unit + integration tests (H2 + Flyway + synthetic data)
docker compose up --build       # service on :8081, Postgres on :5433
legacy/intaccr/test.sh          # needs GnuCOBOL: compiles INTACCR and diffs against golden output
```

## Code map

| Path | Responsibility | Spring? |
|---|---|---|
| `domain` | Accounts, categories, journal entries, postings, holds, ledger rules | No |
| `application` | `LedgerService` (posting, balances, statements, holds, trial balance), `LedgerStore` port | No |
| `adapter.persistence` | JPA entities and the store implementation | Yes |
| `adapter.web` | REST API, transaction boundary, batch export | Yes |
| `legacy/intaccr` | COBOL end-of-day interest accrual (modernisation target) | n/a |

## Accounting conventions

- Customer deposits are **liabilities**: a credit increases the customer's balance.
- Assets and expenses are debit-normal; liabilities, equity and income are credit-normal.
- Available balance = ledger balance minus active holds. No overdrafts.
- `externalReference` makes posting idempotent: a retry returns the original entry; different content is refused.
