#!/usr/bin/env bash
# Drives CPU so ECS autoscaling adds tasks. Needs `hey` (brew install hey).
# Usage: ./scripts/load.sh http://<alb-dns>   (runs 5 minutes)
set -euo pipefail
URL="${1:?give the ALB URL}"
hey -z 5m -c 40 "$URL/api/work?ms=300"
