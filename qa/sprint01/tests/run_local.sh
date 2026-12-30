#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PYTHONDONTWRITEBYTECODE=1
mkdir -p evidence
run() {
  local name="$1"; shift
  printf '%s COMMAND:' "$name" | tee -a evidence/run-summary.txt
  printf ' %q' "$@" | tee -a evidence/run-summary.txt
  printf '\n' | tee -a evidence/run-summary.txt
  local ec=0
  "$@" >"evidence/$name.log" 2>&1 || ec=$?
  cat "evidence/$name.log"
  echo "$name EXIT=$ec" | tee -a evidence/run-summary.txt
  return "$ec"
}
: > evidence/run-summary.txt
run reconcile python3 tests/reconcile.py
run snapshot python3 tests/audit_snapshot.py
run fixtures python3 tests/check_fixtures.py
run gate-unit python3 -m unittest discover -s tests -p test_report_gate.py -v
# Intentionally red, synthetic XML. Must reject nonexecuted reports.
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
printf 'fixture.Class#works\n' > "$tmp/required.txt"
printf '<testsuite tests="0"/>\n' > "$tmp/empty.xml"
set +e
python3 tests/report_gate.py --required "$tmp/required.txt" "$tmp/empty.xml" > evidence/intentional-red.log 2>&1
ec=$?
set -e
cat evidence/intentional-red.log
echo "intentional-red EXIT=$ec (expected 1)" | tee -a evidence/run-summary.txt
test "$ec" -eq 1
# Actual baseline has no local JUnit evidence. This step must fail closed, not generate a pass.
set +e
python3 tests/report_gate.py --required "$tmp/required.txt" "$tmp/no-actual-report.xml" > evidence/missing-report-red.log 2>&1
ec=$?
set -e
cat evidence/missing-report-red.log
echo "missing-report-red EXIT=$ec (expected 1)" | tee -a evidence/run-summary.txt
test "$ec" -eq 1
echo 'LOCAL QA ASSET CHECKS FINISHED. PRODUCT TESTS NOT EXECUTED.' | tee -a evidence/run-summary.txt
