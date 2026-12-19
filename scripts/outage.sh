#!/usr/bin/env bash
# Opera Cloud stops and comes back: does the monitoring turn red, and green again by itself?
# Usage: scripts/outage.sh   (stop the demo first, it uses the same ports)
set -euo pipefail
cd "$(dirname "$0")/.."
export COMPOSE_PROJECT_NAME=starter-outage COMPOSE_PROFILES=monitoring
trap 'docker compose down -v --remove-orphans >/dev/null 2>&1 || true' EXIT

ringing() {
  curl -fsS -m 5 'http://127.0.0.1:9090/api/v1/alerts' |
    tr '{' '\n' | grep '"state":"firing"' -B 2 | sed -n 's/.*"alertname":"\([A-Za-z]*\)".*/\1/p' | sort -u | tr '\n' ' '
}
wait_until() { # what, seconds, command...
  local what=$1 left=$2 start=$SECONDS; shift 2
  until "$@" >/dev/null 2>&1; do
    left=$((left - 1))
    if [ "$left" -le 0 ]; then echo "  FAIL  $what. Ringing now: $(ringing || true)"; exit 1; fi
    sleep 1
  done
  echo "  ok    $what ($((SECONDS - start)) s)"
}
rings() { ringing | grep -qw "$1"; }
quiet() { [ -z "$(ringing)" ]; }
sees_the_app() { curl -fsS -m 5 'http://127.0.0.1:9090/api/v1/query?query=sum(bookings_received_total)>2' | grep -q '"value"'; }

docker compose up -d --build --quiet-pull >/dev/null 2>&1
echo "All is well"
wait_until "Prometheus sees bookings" 120 sees_the_app
wait_until "no alarm rings" 60 quiet
wait_until "the page is there" 60 curl -fsS -m 5 http://127.0.0.1:3000/api/dashboards/uid/flow
echo "Opera Cloud stops"
docker compose stop fake-opera >/dev/null 2>&1
wait_until "the alarm for the connection rings" 120 rings NotConnectedToOperaCloud
wait_until "the alarm for missing bookings rings" 120 rings NoBookings
echo "Opera Cloud is back"
docker compose start fake-opera >/dev/null 2>&1
wait_until "all alarms stop by themselves" 120 quiet
echo "All checks passed"
