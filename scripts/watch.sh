#!/usr/bin/env bash
# Shows running task count every 15s, for the scaling part of the video.
set -euo pipefail
CLUSTER="${1:-starter}"; SERVICE="${2:-app}"
while true; do
  aws ecs describe-services --cluster "$CLUSTER" --services "$SERVICE" \
    --query 'services[0].[desiredCount,runningCount]' --output text | \
    awk -v t="$(date +%T)" '{print t"  desired="$1"  running="$2}'
  sleep 15
done
