#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
./gradlew -I tools/balance/export.gradle --no-configuration-cache runServer -PgameTests=magic.masterHoldRequirements "$@"
python3 tools/balance/build.py
node tools/balance/test.js
mkdir -p docs/magic-system
cp build/balance/index.html docs/magic-system/balance-explorer.html
