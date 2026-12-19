#!/usr/bin/env bash
# The crash, before and after: kills the app while Opera keeps sending, starts it again and counts.
#   before     the version that kept its position in memory (git tag before-crash-fix)
#   after      this version
#   takeover   this version with two copies: the listening one is killed and never comes back
# Usage: scripts/crash.sh [before|after|takeover]...   (default: all three)
set -euo pipefail
cd "$(dirname "$0")/.."
export COMPOSE_PROJECT_NAME=starter-crash PAUSE_MS=400
READY=http://127.0.0.1:8080/actuator/health/readiness
STANDBY=starter-crash-standby
result=0

cleanup() {
  docker rm -f "$STANDBY" >/dev/null 2>&1 || true
  docker compose down -v --remove-orphans >/dev/null 2>&1 || true
}
trap cleanup EXIT

consoles() { docker compose logs --no-log-prefix app; docker logs "$STANDBY" 2>&1 || true; }
printed() { consoles | sed -n 's/.*IN   OHIP .*reservation=R-//p'; }
sent() { docker compose logs --no-log-prefix fake-opera | sed -n 's/.*sent R-//p'; }
highest() { "$1" | sort -n | tail -1; }

wait_until() { # what, seconds, command...
  local what=$1 left=$2; shift 2
  until "$@" >/dev/null 2>&1; do
    left=$((left - 1))
    if [ "$left" -le 0 ]; then echo "gave up waiting: $what"; consoles | tail -20; exit 1; fi
    sleep 1
  done
}
printed_at_least() { [ "$(printed | wc -l)" -ge "$1" ]; }
sent_up_to() { [ "$(highest sent)" -ge "$1" ]; }
printed_beyond() { [ "$(highest printed)" -gt "$1" ]; }

count() { # compares what Opera sent with what the app printed
  local first=$1 last=$2 work missing doubled
  work=$(mktemp -d)
  seq "$first" "$last" | sort > "$work/sent"
  printed | awk -v a="$first" -v b="$last" '$1 >= a && $1 <= b' | sort > "$work/printed"
  missing=$(sort -u "$work/printed" | comm -23 "$work/sent" - | wc -l | tr -d ' ')
  doubled=$(uniq -d "$work/printed" | wc -l | tr -d ' ')
  rm -r "$work"
  echo "  Opera sent $((last - first + 1)) bookings. Missing: $missing. Doubled: $doubled."
  if [ "$missing" = 0 ] && [ "$doubled" = 0 ]; then lost=no; else lost=yes; fi
}

scene() { # name, image, is it expected to lose bookings
  echo "$1"
  cleanup
  APP_IMAGE=$2 docker compose up -d --no-build >/dev/null 2>&1
  wait_until "the app is ready" 90 curl -fsS -m 3 "$READY"
  wait_until "the first bookings" 30 printed_at_least 3
  local first last victim
  victim=$(docker compose ps -q app)
  first=$(printed | sort -n | head -1)
  if [ "$1" = takeover ]; then
    docker compose run -d --no-deps --name "$STANDBY" app >/dev/null 2>&1
    wait_until "the second copy" 60 sh -c "docker logs $STANDBY 2>&1 | grep -q 'Started StarterApplication'"
  fi
  # By id: "docker compose kill app" would also stop the second copy.
  docker kill "$victim" >/dev/null
  if [ "$1" = takeover ] && [ "$(docker inspect -f '{{.State.Running}}' "$STANDBY")" != true ]; then
    echo "  the second copy is not running"; exit 1
  fi
  echo "  Killed the app. Opera keeps sending."
  last=$(($(highest sent) + 8))
  wait_until "more bookings" 60 sent_up_to "$last"
  if [ "$1" != takeover ]; then docker start "$victim" >/dev/null; fi
  wait_until "the app to catch up" 90 printed_beyond "$last"
  count "$first" "$last"
  if [ "$lost" = "$3" ]; then echo "  As expected."; else echo "  NOT AS EXPECTED"; result=1; fi
}

for name in "${@:-before after takeover}"; do for one in $name; do
  case $one in
    before)
      git archive before-crash-fix | docker build -q -t starter-app:before --target app - >/dev/null
      scene before starter-app:before yes ;;
    after | takeover) scene "$one" starter-app no ;;
    *) echo "unknown scene: $one"; exit 2 ;;
  esac
done; done
exit "$result"
