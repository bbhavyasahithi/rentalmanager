#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/tests" "$tmp/contracts"
cp tests/check_fixtures.py "$tmp/tests/"
cp contracts/{rent-fixtures,dashboard-fixtures}.json "$tmp/contracts/"
python3 - "$tmp/contracts/rent-fixtures.json" <<'PY'
import json,sys,pathlib
p=pathlib.Path(sys.argv[1])
d=json.loads(p.read_text());d['rent'][0]['expected_paise']+=1;p.write_text(json.dumps(d))
PY
set +e
python3 "$tmp/tests/check_fixtures.py" > evidence/intentional-fixture-red.log 2>&1
ec=$?
set -e
test "$ec" -eq 1
grep -q 'AssertionError: 1000000 != 1000001' evidence/intentional-fixture-red.log
echo 'Controlled one-paise wrong expected value rejected; exit 1. Baseline fixtures untouched.' 
