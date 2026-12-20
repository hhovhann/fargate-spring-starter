#!/usr/bin/env bash
# End to end: starts the real images, sends every sample and checks the console.
# Usage: scripts/e2e.sh            builds the images first
#        scripts/e2e.sh --no-build uses the images that are there
set -euo pipefail
cd "$(dirname "$0")/.."
export COMPOSE_PROJECT_NAME=starter-e2e
APP=http://127.0.0.1:8080
failures=0

cleanup() { docker compose down -v --remove-orphans >/dev/null 2>&1 || true; }
trap cleanup EXIT

console() { docker compose logs --no-log-prefix app; }
ok() { echo "  ok    $1"; }
bad() { echo "  FAIL  $1"; failures=$((failures + 1)); }

wait_until() { # what, seconds, command...
  local what=$1 left=$2; shift 2
  until "$@" >/dev/null 2>&1; do
    left=$((left - 1))
    if [ "$left" -le 0 ]; then bad "$what"; return 0; fi
    sleep 1
  done
  ok "$what"
}
printed() { console | grep -qF -- "$1"; }
paid_by_a_guest() { console | grep -F "OUT  OHIP" | grep -qE "card=VISA \*{4} 4242 approval=G[A-Za-z0-9]+ result=POSTED"; }
times() { console | grep -cF -- "$1" || true; }
expect() { # what, expected status, curl arguments...
  local what=$1 status=$2 got; shift 2
  got=$(curl -sS -m 15 -o /dev/null -w '%{http_code}' "$@" || true)
  if [ "$got" = "$status" ]; then ok "$what ($got)"; else bad "$what: expected $status, got $got"; fi
}
post() { # what, expected status, path, content type, body
  local key=demo-key-payments
  if [ "$3" = /opera/onprem/bookings ]; then key=demo-key-opera; fi
  expect "$1" "$2" -H "X-Api-Key: $key" -H "Content-Type: $4" --data-binary "$5" "$APP$3"
}

if [ "${1:-}" != "--no-build" ]; then docker compose build -q; fi
docker compose up -d --no-build --quiet-pull

echo "Start"
wait_until "the app is ready" 90 curl -fsS -m 3 "$APP/actuator/health/readiness"

echo "Image $(docker inspect --format '{{.Image}}' "$(docker compose ps -q app)")"

echo "Bookings"
wait_until "a booking from Opera Cloud is printed" 30 printed "IN   OHIP  event="
post "a booking from Opera 5.6 is accepted" 200 /opera/onprem/bookings text/xml @samples/booking-onprem.xml
wait_until "and printed" 5 printed "IN   OXI   event=NEW_RESERVATION    hotel=DEMO2 reservation=R-2001"
post "broken XML is refused" 400 /opera/onprem/bookings text/xml "<broken"

echo "Payments"
post "a payment for a Cloud hotel is accepted" 202 /api/payments application/json @samples/payment-cloud.json
wait_until "and posted through OHIP" 10 printed "OUT  OHIP  payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=POSTED"
post "the same payment again is accepted" 202 /api/payments application/json @samples/payment-cloud.json
post "a payment for a 5.6 hotel is accepted" 202 /api/payments application/json @samples/payment-onprem.json
wait_until "and posted through OWS" 10 printed "OUT  OWS   payment hotel=DEMO2 reservation=R-2001 amount=80.00 EUR card=MASTERCARD **** 5678 approval=B67890 result=POSTED"
if [ "$(times 'approval=A12345 result=')" = 1 ]; then ok "the repeated payment was sent once"; else bad "the repeated payment was sent again"; fi
post "a payment with a card number is refused" 400 /api/payments application/json \
  '{"transactionId":"T-3","hotel":"DEMO1","reservation":"R-1","amount":1,"currency":"EUR","cardNumber":"4111111111111111"}'

echo "The whole circle"
wait_until "a new booking goes on to the payment system" 40 printed "OUT  PAY   booking event=NEW_RESERVATION    hotel=DEMO1"
wait_until "the guest pays, and the payment is on the bill" 40 paid_by_a_guest

echo "Overview"
if curl -fsS -m 10 -H "X-Api-Key: demo-key-support" "$APP/api/messages" | grep -q '"T-1".*"POSTED"\|"POSTED".*"T-1"'; then ok "the saved payment is shown as posted"; else bad "the saved payment is not shown"; fi

echo "Keys"
expect "a payment without a key is refused" 401 -H "Content-Type: application/json" \
  --data-binary @samples/payment-cloud.json "$APP/api/payments"
expect "a wrong key is refused" 401 -H "X-Api-Key: demo-key-nobody" "$APP/api/messages"
expect "the payment key cannot read the messages" 403 -H "X-Api-Key: demo-key-payments" "$APP/api/messages"
wait_until "and that is in the audit log" 5 printed \
  "AUDIT refused caller=payments endpoint=GET /api/messages reason=no permission"
expect "the API page opens without a key" 200 -L "$APP/swagger-ui.html"

echo "Private data"
if [ "$(times 'Sample Guest')" = 0 ] && [ "$(times '4111111111111111')" = 0 ] && [ "$(times 'demo-key')" = 0 ] &&
  [ "$(times 'demo-ows-password')" = 0 ]; then
  ok "no guest name, card number, key or password on the console"
else
  bad "private data on the console"
fi

if [ "$failures" -gt 0 ]; then echo "$failures check(s) failed. Last lines of the console:"; console | tail -20; exit 1; fi
echo "All checks passed"
