#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
mvn -f backend/libs/fixna-platform-common/pom.xml -B install -DskipTests
mvn -f backend/platform-api/pom.xml -B test
echo "platform-api tests passed."
