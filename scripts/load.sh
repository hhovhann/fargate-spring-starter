#!/usr/bin/env bash
# Many payments at once to several copies of the app: none may be lost, none may be on a bill twice.
# Usage: scripts/load.sh [payments] [copies]   (default 2000 and 6. It needs no ports, so the demo can keep running)
set -euo pipefail
cd "$(dirname "$0")/.."
export PAYMENTS=${1:-2000} COPIES=${2:-6} COMPOSE_PROJECT_NAME=starter-load PAUSE_MS=500
compose() { docker compose -f docker-compose.yml -f load/compose.yml "$@"; }
trap 'compose --profile load down -v --remove-orphans >/dev/null 2>&1 || true' EXIT
failures=0

expect() { # what, expected, got
  if [ "$2" = "$3" ]; then echo "  ok    $1: $3"; else echo "  FAIL  $1: expected $2, got $3"; failures=$((failures + 1)); fi
}
wait_until() { # what, seconds, command...
  local what=$1 left=$2; shift 2
  until "$@" >/dev/null 2>&1; do
    left=$((left - 1))
    if [ "$left" -le 0 ]; then echo "gave up waiting: $what"; compose logs --tail 20 app; exit 1; fi
    sleep 1
  done
}
all_ready() { [ "$(compose logs app | grep -c 'Started StarterApplication')" = "$COPIES" ]; }
database() { compose exec -T mysql mysql -ustarter -pstarter starter -N -e "$1" 2>/dev/null; }
nothing_waits() { [ "$(database "select count(*) from payment where state = 'PENDING'")" = 0 ]; }
bills() { compose logs --no-log-prefix fake-opera | sed -n "s/.*payments on bills \\([0-9]*\\) different \\([0-9]*\\)/\\$1/p" | tail -1; }
all_on_bills() { [ "$(bills 1)" -ge "$PAYMENTS" ]; }
printed() { compose logs --no-log-prefix ${2:-app} | grep -cF -- "$1" || true; }

compose up -d --build --quiet-pull >/dev/null 2>&1
wait_until "$COPIES copies of the app" 180 all_ready
echo "$PAYMENTS payments, every fifth one sent twice, to $COPIES copies of the app"
start=$SECONDS
result=$(compose --profile load run --rm --no-deps load 2>/dev/null | grep '^calls') || { echo "  FAIL  not every call was accepted: $result"; exit 1; }
wait_until "every payment to be sent to Opera" 600 nothing_waits
seconds=$((SECONDS - start))
wait_until "Opera to count them" 30 all_on_bills

read -r _ calls _ persecond _ p95 <<<"$result"
expect "calls accepted" $((PAYMENTS + (PAYMENTS + 4) / 5)) "$calls"
expect "payments saved as posted" "$PAYMENTS" "$(database "select count(*) from payment where state = 'POSTED'")"
# Only the calls to Opera: since bookings go on to the payment system, they are printed with OUT as well.
expect "payments sent to Opera" "$PAYMENTS" "$(($(printed 'OUT  OHIP') + $(printed 'OUT  OWS')))"
expect "payments on the bills" "$PAYMENTS" "$(bills 1)"
expect "different payments on the bills" "$PAYMENTS" "$(bills 2)"
for copy in $(compose ps -q app); do
  taken=$(docker logs "$copy" 2>&1 | grep -c 'IN   PAY' || true)
  if [ "$taken" -gt 0 ]; then echo "  ok    one copy took $taken"; else echo "  FAIL  one copy took nothing"; failures=$((failures + 1)); fi
done
echo "This laptop took $persecond calls a second, 95 of 100 within $p95 ms. All were at Opera after $seconds seconds."
echo "It shows that $COPIES copies work together. The speed on AWS will differ."
[ "$failures" = 0 ] && echo "All checks passed"
