#!/usr/bin/env bash
# Makes the real output that the video shows. Takes long, so it runs before the recording. Stop the demo first.
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose build -q # or the runs would test the app of some earlier day
scripts/crash.sh before after | tee demo/real/crash.txt
scripts/bad-change.sh all | sed $'s/\x1b\\[[0-9;]*m//g' | tee demo/real/bad-changes.txt
scripts/check.sh tests >/dev/null
grep -hoE 'Tests run: [0-9]+, Failures: 0, Errors: 0' target/checks/tests.log | tail -1 | tee demo/real/tests.txt
scripts/load.sh | tee demo/real/load.txt
# demo/real/osv-first.txt is history: the first run of the library scanner, before it got the full list from Maven.
