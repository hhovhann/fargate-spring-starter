#!/usr/bin/env bash
# Counts the code of the app: no tests, blank lines, comments, imports or package lines.
set -euo pipefail
cd "$(dirname "$0")/.."
find app/src/main -name '*.java' -print0 | xargs -0 cat |
  grep -vE '^[[:space:]]*($|//|/\*|\*|import |package )' | wc -l | tr -d ' '
