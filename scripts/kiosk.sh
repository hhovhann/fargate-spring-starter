#!/usr/bin/env bash
# Does Opera 5.6 take a payment only from the kiosk it knows? Sends the same one with the right and with a wrong password.
# Usage: scripts/kiosk.sh [--no-build]   (stop the demo first, it uses the same ports)
set -euo pipefail
cd "$(dirname "$0")/.."
# No guest pays meanwhile: the bill has to show only the payment we send.
export COMPOSE_PROJECT_NAME=starter-kiosk PAUSE_MS=500 GUEST_PAYS=false
APP=http://127.0.0.1:8080
work=$(mktemp -d)
result=0

compose() { docker compose -f docker-compose.yml -f "$work/login.yml" "$@"; }
cleanup() { compose down -v --remove-orphans >/dev/null 2>&1 || true; }
trap 'cleanup; rm -rf "$work"' EXIT

answers() { compose logs --no-log-prefix app | sed -n 's/.*\(OUT  OWS .*\)/\1/p'; }
opera() { compose logs --no-log-prefix fake-opera; }
bookings() { opera | grep -c 'sent R-' || true; }
on_the_bill() { opera | sed -n 's/.*payments on bills \([0-9]*\).*/\1/p' | tail -1; }

wait_until() { # what, seconds, command...
  local what=$1 left=$2; shift 2
  until "$@" >/dev/null 2>&1; do
    left=$((left - 1))
    if [ "$left" -le 0 ]; then echo "gave up waiting: $what"; compose logs --tail 20 app; exit 1; fi
    sleep 1
  done
}
answered() { answers | grep -qF -- "$1"; }
sent_more_than() { [ "$(bookings)" -gt "$1" ]; }

scene() { # name, password, the last answer we wait for, payments that have to be on the bill
  echo "$1"
  cleanup
  echo "services: { app: { environment: { OWS_PASSWORD: \"$2\" } } }" >"$work/login.yml"
  compose up -d --no-build --quiet-pull >/dev/null 2>&1
  wait_until "the app is ready" 90 curl -fsS -m 3 "$APP/actuator/health/readiness"
  curl -fsS -m 10 -o /dev/null -H 'X-Api-Key: demo-key-payments' -H 'Content-Type: application/json' \
    --data-binary @samples/payment-onprem.json "$APP/api/payments"
  wait_until "Opera to answer" 40 answered "$3"
  answers | sed "/$3/q" | sed 's/^/  /'
  # The fake Opera writes what is on its bills after each booking it sends.
  wait_until "Opera to look at its bills" 30 sent_more_than "$(($(bookings) + 1))"
  local bill
  bill=$(on_the_bill)
  echo "  On the guest's bill: ${bill:-0}"
  if [ "${bill:-0}" = "$4" ]; then echo "  As expected."; else echo "  NOT AS EXPECTED"; result=1; fi
}

if [ "${1:-}" != "--no-build" ]; then docker compose build -q; fi
scene "right password" demo-ows-password "result=POSTED attempt=1" 1
scene "wrong password" not-the-password "result=FAILED attempt=2" 0
exit "$result"
