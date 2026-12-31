#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
[[ -x ./gradlew ]] || { echo "Gradle wrapper not found. Run ./setup.sh first." >&2; exit 1; }
./gradlew --no-daemon test
