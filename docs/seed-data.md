# Synthetic seed data

`V2__chart_of_accounts.sql` and `V3__synthetic_december_activity.sql` are generated so that every journal entry
balances and customer CUST-1001 (Brightwater Orchard Supply Co) shows exactly the balances and transactions used by
digital-banking-portal's demo mode.

| Customer | Account | Product | Ledger balance (21 Dec 2026) |
|---|---|---|---|
| CUST-1001 | 4001002001 Operating | DDA1, 0.50% / 360 | 1,284,317.42 |
| CUST-1001 | 4001002101 Payroll | DDA1, no interest | 412,880.00 |
| CUST-1001 | 4001002201 Tax reserve | SAV1, 4.25% / 365 | 250,000.00 |
| CUST-1002..1008 | 4001002002..008 | DDA1 | opening balances only |
| CUST-1005 | 4001002305 Treasury reserve | SAV1, 4.375% / 365 | 5,000,000.00 |
| CUST-1098 | 4001003000 | blocked | 12,500.00 |
| CUST-1099 | 4001002999 | closed | 0.00 |

The operating account carries two holds: a 13,200.00 card authorisation (expires 28 Dec 2026) and a 5,000.00
cheque hold (expired 15 Dec 2026).

All names, numbers and amounts are invented. Account numbers match payments-hub's synthetic accounts, so the two
services can be run together.

Applied migrations are never edited. To change seed data, add a new migration.
