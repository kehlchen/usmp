#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
if [[ -x ./gradlew ]]; then
  GRADLE=(./gradlew)
elif command -v gradle >/dev/null 2>&1; then
  GRADLE=("$(command -v gradle)")
else
  echo "Gradle wrapper/system Gradle not found. Install JDK 25 and run ./setup.sh." >&2
  exit 1
fi
"${GRADLE[@]}" --no-daemon clean check
