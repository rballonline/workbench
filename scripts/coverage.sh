#!/usr/bin/env bash
# Runs every test suite with coverage, then builds the summary the Coverage page shows.
# The backend integration tests need Docker.   Usage: scripts/coverage.sh
set -euo pipefail
cd "$(dirname "$0")/.."

(cd spring-reactive && ./gradlew jacocoFullReport)
(cd spring-mvc && ./gradlew jacocoFullReport)
(cd vue-app && npm run test:coverage)
(cd angular-app && npm run test:coverage)
node scripts/coverage-summary.mjs
