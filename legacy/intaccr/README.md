# INTACCR: daily credit-interest accrual (legacy batch)

COBOL batch program that has run at end of day since 1998. It computes one day of credit interest for every
interest-bearing deposit account. Since 2026 its input is produced by core-ledger
(`GET /api/v1/batch/acctbal`) instead of the old core banking system.

**Status: scheduled for modernisation.** The target is a Java implementation inside core-ledger that posts
accruals as journal entries, with output proven identical to this program before cut-over.

```
core-ledger ──GET /batch/acctbal──▶ ACCTBAL ──▶ INTACCR ──▶ ACCRUAL ──▶ (posted by operations)
```

## Files

| Path | Purpose |
|---|---|
| `src/INTACCR.cbl` | The program (fixed-format COBOL 85, GnuCOBOL 3.x compatible) |
| `copybooks/ACCTREC.cpy` | Input record layout, shared with the Java exporter |
| `data/ACCTBAL.DAT` | Synthetic input for one business day |
| `expected/` | Golden output and control totals for that input |
| `run.sh` | Compile and run (the JCL equivalent) |
| `test.sh` | Run and diff against the golden files; used by CI |

## Record layouts

**ACCTBAL** (input, 39 bytes): account `X(10)`, product `X(04)`, balance `9(13)V99`, annual rate `9V9(06)`,
day-count basis `9(03)` (360 or 365). Implied decimals, no sign.

**ACCRUAL** (output, 37 bytes): account, run date `YYYYMMDD`, product, daily accrual `9(09).99`, space-separated.

## Run it

```bash
sudo apt-get install -y gnucobol   # or: brew install gnucobol
./test.sh
```

## Return codes

| RC | Meaning |
|---|---|
| 0 | Normal |
| 4 | Some records skipped (invalid day-count basis); see `W001` messages |
| 16 | Missing `RUN_DATE` or file error |
