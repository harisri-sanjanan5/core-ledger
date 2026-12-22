# Security policy

`core-ledger` is a demonstration service for a fictional bank and holds only synthetic data.

## Reporting a vulnerability

Use **Security → Report a vulnerability** on this repository. Do not open a public issue.

## Controls in this repository

| Control | Where |
|---|---|
| CodeQL (Java) on every PR and weekly | `.github/workflows/codeql.yml` |
| Dependabot version and security updates | `.github/dependabot.yml` |
| Secret scanning and push protection | Repository settings |
| Protected `main`: PR, passing checks, CODEOWNER review | Repository rulesets |
| Balanced, append-only journal; no overdrafts | `application/LedgerService.java`, `domain/JournalEntry.java` |
| Serializable transactions for postings and holds | `adapter/web/LedgerOperations.java` |
| Legacy batch output verified byte for byte in CI | `legacy/intaccr/test.sh` |

## Known limitations (tracked as issues)

- The API has no authentication yet; it is intended to run behind the bank's internal gateway.
- Append-only is enforced by the application, not yet by database permissions.
