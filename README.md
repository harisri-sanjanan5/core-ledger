# core-ledger

[![CI](https://github.com/harisri-sanjanan5/core-ledger/actions/workflows/ci.yml/badge.svg)](https://github.com/harisri-sanjanan5/core-ledger/actions/workflows/ci.yml)
[![CodeQL](https://github.com/harisri-sanjanan5/core-ledger/actions/workflows/codeql.yml/badge.svg)](https://github.com/harisri-sanjanan5/core-ledger/actions/workflows/codeql.yml)

**Aurenor Bank's core ledger.** A double-entry book of record for customer deposit accounts and the general
ledger: balanced, append-only journal entries; ledger and available balances; holds; statements; and a trial
balance that always balances. It also feeds **INTACCR**, a 1998 COBOL end-of-day interest batch that is being
modernised.

> Aurenor Bank is fictional and all data is synthetic. This estate is built and maintained with AI coding agents
> under human review.

```mermaid
flowchart LR
    PH[payments-hub] -->|POST /journal-entries| API
    DBP[digital-banking-portal] -->|GET /accounts<br/>GET /transactions| API
    subgraph Ledger[core-ledger]
        API[REST API] --> LS[LedgerService<br/>posting rules]
        LS --> DB[(journal_entry<br/>posting<br/>account_hold)]
        API -->|GET /batch/acctbal| X[ACCTBAL file]
    end
    X --> COB[INTACCR<br/>COBOL EOD batch]
    COB --> ACR[ACCRUAL file]
```

## Posting rules

Every journal entry is checked before it is written:

| Rule | Refusal |
|---|---|
| Debits equal credits, per currency | `UNBALANCED` |
| At least two postings, positive amounts, at most two decimals | `INVALID_ENTRY` |
| Every account exists, in the posting currency | `UNKNOWN_ACCOUNT`, `CURRENCY_MISMATCH` |
| Closed accounts take nothing; blocked accounts take credits only | `ACCOUNT_NOT_ACTIVE` |
| A customer account is never debited below its available balance | `INSUFFICIENT_FUNDS` (ISO 20022 AM04) |
| An external reference is posted once; a retry returns the original | `IDEMPOTENCY_CONFLICT` if content differs |

Entries are never updated or deleted. Corrections are reversing entries.

## Run it

```bash
mvn spring-boot:run                 # :8081, in-memory H2 with synthetic December 2026 data
docker compose up --build           # with PostgreSQL on :5433
legacy/intaccr/test.sh              # the COBOL batch (needs GnuCOBOL)
```

API docs: <http://localhost:8081/swagger-ui.html>

| Endpoint | Purpose |
|---|---|
| `GET /api/v1/accounts?customerId=` | A customer's accounts with ledger and available balances |
| `GET /api/v1/accounts/{n}` | One account |
| `GET /api/v1/accounts/{n}/transactions` | Statement lines, newest first, with running balance |
| `POST /api/v1/journal-entries` | Post a balanced entry (idempotent on `externalReference`) |
| `GET` / `POST /api/v1/accounts/{n}/holds` | List or place holds |
| `DELETE /api/v1/holds/{id}` | Release a hold |
| `GET /api/v1/trial-balance` | Whole-ledger trial balance |
| `GET /api/v1/batch/acctbal` | Input file for the INTACCR batch |

Money is returned as decimal strings (`"1284317.42"`), so no client parses balances into floating point.

## Legacy modernisation

`legacy/intaccr/` holds the COBOL program, its copybook, synthetic input and golden output. CI compiles it with
GnuCOBOL and checks the output byte for byte. The modernisation plan: port the logic to Java inside core-ledger,
prove parity against the golden files, post accruals as journal entries, then retire the batch.
See [ADR 0002](docs/adr/0002-strangle-legacy-batch.md).

## Working with agents

[AGENTS.md](AGENTS.md) defines what agents may change. The ledger rules are never relaxed to make a test pass.

## License

Demo use only; all rights reserved. See [LICENSE](LICENSE).
