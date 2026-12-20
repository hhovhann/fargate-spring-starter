#!/usr/bin/env bash
# Every check a change has to pass, the same on a laptop and on GitHub. Needs only Docker.
# Usage: scripts/check.sh [build|tests|security|infrastructure|image|e2e]...   (default: all)
# What each check printed is kept in target/checks.
set -uo pipefail
cd "$(dirname "$0")/.."

# Every tool with its version and the fingerprint of exactly that version: a version can be moved, a fingerprint not.
MAVEN=$(sed -n 's/^FROM \(.*\) AS build$/\1/p' Dockerfile)
SEMGREP=semgrep/semgrep:1.190.0@sha256:7addb2e70ff1a67e571b3b5ace219c6148b3cb0ba533008a6e1cf5d6ef164402
GITLEAKS=ghcr.io/gitleaks/gitleaks:v8.30.1@sha256:c00b6bd0aeb3071cbcb79009cb16a60dd9e0a7c60e2be9ab65d25e6bc8abbb7f
OSV=ghcr.io/google/osv-scanner:v2.8.0@sha256:ac5adadd5ad1bedcb2b09b68f7955084237754dbcc2cb77220fdb05d3d71cb7e
ZIZMOR=ghcr.io/zizmorcore/zizmor:1.33.1@sha256:ecd3ffe6158de1322e05a044ed43749bee12b1dccb7e1a7859bc6ac4b2a1c516
TERRAFORM=hashicorp/terraform:1.17.3@sha256:6d6999dfef9c3b8c2e2b34bd13cd8c5f856b17565933d505c62add4893891a0f
PROMETHEUS=$(sed -n 's/^ *image: \(prom\/prometheus:.*\)$/\1/p' docker-compose.yml)
TRIVY=aquasec/trivy:0.77.0@sha256:6c905f47039ccead7e05e9c452b9a880e02d5a410d7eb6b70fa71fd9f7f54a36

ALL="build tests security infrastructure image e2e"
APP_IMAGE=${APP_IMAGE:-starter-app}
export APP_IMAGE
out=$PWD/target/checks
M2=${M2:-starter-m2} # where Maven keeps what it downloaded: a Docker volume, or a folder that GitHub keeps
work=$(mktemp -d)
src=$work/src # the project as git sees it. Nobody writes here
trap 'rm -rf "$work" 2>/dev/null' EXIT

# ---------- Helpers ----------

# The tools are public, so nobody's saved login is used: an old one would be refused.
get() {
  docker image inspect "$1" >/dev/null 2>&1 && return
  local host
  host=$(docker context inspect --format '{{.Endpoints.docker.Host}}') || return
  DOCKER_HOST=$host DOCKER_CONFIG=$work/login docker pull -q "$1"
}
# Runs a tool on the copy of the project, without our settings and without the notes git ignores.
tool() { # image, docker options... -- arguments...
  local image=$1 options=(); shift
  while [ "$1" != -- ]; do options+=("$1"); shift; done; shift
  get "$image" && docker run --rm -v "$src:/src:ro" -w /src ${options[@]+"${options[@]}"} "$image" "$@"
}
# Each Maven works on its own copy. They share the downloaded libraries, so they have to lock them.
maven() { # name of the copy, arguments...
  local copy=$work/$1; shift
  [ -d "$copy" ] || cp -R "$src" "$copy" || return
  get "$MAVEN" && docker run --rm -v "$copy:/src" -w /src -v "$M2:/root/.m2" \
    -v /var/run/docker.sock:/var/run/docker.sock --add-host host.docker.internal:host-gateway \
    -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal "$MAVEN" mvn -B -ntp \
    -Daether.syncContext.named.factory=file-lock -Daether.syncContext.named.nameMapper=file-gav "$@"
}
together() { # runs each function at the same time, and fails if one fails
  local pids=() failed=0 one
  for one in "$@"; do "$one" & pids+=($!); done
  for one in "${pids[@]}"; do wait "$one" || failed=1; done
  return "$failed"
}

# ---------- The checks ----------

build() { maven build -Dtest=ArchitectureTest -Dsurefire.failIfNoSpecifiedTests=false verify; }

tests() { maven tests verify; }

security() { together code keys libraries workflows; }
# Comments in the code cannot switch off a finding: an exception needs a reason and an end date.
code() {
  tool "$SEMGREP" -- semgrep scan --error --metrics=off --disable-nosem --no-git-ignore \
    --config p/java --config p/security-audit --config p/owasp-top-ten app fake-opera
}
keys() {
  tool "$GITLEAKS" -- dir --no-banner --redact --verbose --ignore-gitleaks-allow . || return
  # A key that was removed later is still in the history for everybody to read.
  tool "$GITLEAKS" -v "$PWD/.git:/repo/.git:ro" -w /repo -- git --config /src/.gitleaks.toml --no-banner --redact --verbose --ignore-gitleaks-allow .
}
# Only Maven knows the version of every library, so it writes the list. From the pom alone the scanner skips most.
# The Python libraries of the demo have their own list.
libraries() {
  maven libraries -q org.cyclonedx:cyclonedx-maven-plugin:makeAggregateBom \
    -DoutputFormat=json -DoutputName=libraries.cdx &&
    tool "$OSV" -v "$work/libraries/target:/list:ro" -- scan source --config osv-scanner.toml -L /list/libraries.cdx.json -L demo/uv.lock
}
workflows() { tool "$ZIZMOR" -- --offline --no-progress .github/workflows; }

infrastructure() { together terraform unsafe alarms; }
# Does every alarm ring when it should, and only then?
alarms() { tool "$PROMETHEUS" --entrypoint promtool -- test rules monitoring/alarms-test.yml; }
terraform() {
  tool "$TERRAFORM" -- -chdir=infra fmt -check -recursive -diff || return
  # Plans with a simulated AWS: no login, and nothing is created.
  tool "$TERRAFORM" -v starter-terraform:/plugins -e TF_PLUGIN_CACHE_DIR=/plugins --entrypoint sh -- -c '
    cp -r infra /tmp/infra && cd /tmp/infra && terraform init -backend=false -input=false -lockfile=readonly -no-color &&
    terraform validate -no-color && terraform test -verbose -no-color' >"$work/terraform.txt"
  local result=$?
  cat "$work/terraform.txt"
  [ "$result" = 0 ] || return 1
  sed -n '/^Terraform will perform/,/^Plan:/p' "$work/terraform.txt" >"$out/aws-plan.txt"
  diff docs/aws-plan.txt "$out/aws-plan.txt" && return
  echo "docs/aws-plan.txt is out of date. To renew it: cp target/checks/aws-plan.txt docs/aws-plan.txt"
  return 1
}
unsafe() { trivy config --severity HIGH,CRITICAL .; }
trivy() { # two can run at the same time, so each kind has its own cache
  tool "$TRIVY" -v "starter-trivy-$1:/root/.cache" -v /var/run/docker.sock:/var/run/docker.sock -- \
    "$1" --exit-code 1 --ignorefile .trivyignore.yaml "${@:2}"
}

image() {
  local kept=()
  [ ! -d "$M2" ] || kept=(--build-context "downloaded=$M2")
  # Builds the system part again each time, or a laptop would keep the fixes of the day it was first built.
  docker build --progress=plain -t "$APP_IMAGE" --target app --no-cache-filter runtime ${kept[@]+"${kept[@]}"} "$src" &&
    docker build --progress=plain -t starter-fake-opera --target fake-opera ${kept[@]+"${kept[@]}"} "$src" &&
    trivy image --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed --no-progress "$APP_IMAGE"
}

e2e() {
  scripts/e2e.sh --no-build || return
  # The same image as the scanned one? Only then the two results belong together.
  [ ! -e "$out/image.id" ] || [ "$(cat "$out/image.id")" = "$(sed -n 's/^Image //p' "$out/e2e.log")" ]
}

# ---------- Running them ----------

run() { # one check: everything but a clear success counts as stopped
  local start=$SECONDS
  if "$1" >"$out/$1.log" 2>&1; then echo passed; else echo stopped; fi >"$out/$1.result"
  echo "$((SECONDS - start))" >"$out/$1.seconds"
  echo "  $1: $(cat "$out/$1.result")"
}
wanted() { case " $chosen " in *" $1 "*) ;; *) return 1 ;; esac; }
result() { cat "$out/$1.result" 2>/dev/null || echo "not run"; }

chosen=${*:-$ALL}
for one in $chosen; do
  case " $ALL " in *" $one "*) ;; *) echo "unknown check: $one"; exit 2 ;; esac
done
rm -rf "$out" && mkdir -p "$out" "$src" "$work/login" || exit 1
echo '{"auths":{"nobody.invalid":{}}}' >"$work/login/config.json"
git ls-files -co --exclude-standard | while read -r f; do [ ! -e "$f" ] || echo "$f"; done |
  tar -cf - -T - | tar -C "$src" -xf - || exit 1

echo "Running: $chosen"
# These only read files. The other two start MySQL and would disturb each other.
for one in build security infrastructure image; do if wanted "$one"; then run "$one" & fi; done; wait
[ "$(result image)" != passed ] || docker image inspect --format '{{.Id}}' "$APP_IMAGE" >"$out/image.id"
if wanted tests; then run tests; fi
if wanted e2e && [ "$(result image)" != stopped ]; then run e2e; fi

echo
failed=0
for one in $ALL; do
  printf '%-15s %-8s %s\n' "$one" "$(result "$one")" "$(sed 's/$/ s/' "$out/$one.seconds" 2>/dev/null)"
  if wanted "$one" && [ "$(result "$one")" != passed ]; then
    failed=1
    [ ! -e "$out/$one.log" ] || stopped="${stopped:-} $one"
  fi
done
[ ! -e "$out/image.id" ] || echo "image           $(cat "$out/image.id")"
for one in ${stopped:-}; do
  echo; echo "---------- $one: the end of target/checks/$one.log"; tail -n 60 "$out/$one.log"
done
echo
if [ "$failed" = 1 ]; then echo "STOPPED"; else echo "PASSED"; fi
exit "$failed"
