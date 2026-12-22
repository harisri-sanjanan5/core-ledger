#!/usr/bin/env bash
# Compile and run INTACCR, the way the EOD scheduler does (the JCL equivalent).
#   DD_ACCTBAL  input balances   (default data/ACCTBAL.DAT)
#   DD_ACCRUAL  output accruals  (default out/ACCRUAL.DAT)
#   RUN_DATE    business date    (default 20261221)
# Requires GnuCOBOL 3.x (`cobc`).
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build out

cobc -x -std=default -I copybooks -o build/intaccr src/INTACCR.cbl

export DD_ACCTBAL="${DD_ACCTBAL:-data/ACCTBAL.DAT}"
export DD_ACCRUAL="${DD_ACCRUAL:-out/ACCRUAL.DAT}"
export RUN_DATE="${RUN_DATE:-20261221}"

set +e
./build/intaccr | tee out/SYSOUT.txt
rc=${PIPESTATUS[0]}
set -e
echo "INTACCR ended with return code ${rc}"
# RC 4 means records were skipped with warnings; treat 0 and 4 as success like the scheduler does.
[ "${rc}" -le 4 ]
