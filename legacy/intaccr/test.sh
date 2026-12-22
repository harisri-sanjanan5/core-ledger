#!/usr/bin/env bash
# Golden-file regression test for INTACCR: output and control totals must match expected/ exactly.
set -euo pipefail
cd "$(dirname "$0")"

./run.sh

echo "--- comparing ACCRUAL output with expected/ACCRUAL.DAT"
diff -u expected/ACCRUAL.DAT out/ACCRUAL.DAT

echo "--- comparing control totals with expected/SYSOUT.TOTALS"
grep '^INTACCR I00' out/SYSOUT.txt > out/SYSOUT.TOTALS
diff -u expected/SYSOUT.TOTALS out/SYSOUT.TOTALS

echo "INTACCR golden test passed"
