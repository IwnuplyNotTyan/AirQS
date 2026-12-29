#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
source "$ROOT/scripts/android-env.sh"
cd "$ROOT"
./gradlew --no-daemon testDebugUnitTest assembleDebug
