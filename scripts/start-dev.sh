#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
# Consolidated platform-api topology: docker compose brings up Postgres
# (platform_db), Redis and Mailhog. The API itself runs natively (below).
docker compose up -d
echo ""
echo "Infrastructure ready:"
echo "  PostgreSQL: localhost:5432 / platform_db (platform_user)"
echo "  Redis:      localhost:6379"
echo "  Mailhog:    http://localhost:8025"
echo ""
echo "Start API (run npm run bootstrap:maven once first):"
echo "  mvn -f backend/platform-api/pom.xml spring-boot:run -Dspring-boot.run.profiles=local"
echo "  # or: docker compose up -d platform-api"
echo ""
echo "Start web:"
echo "  npm --prefix frontend/localboost-web run dev   # http://localhost:3000"
echo "  npm --prefix frontend/consulting-web run dev   # http://localhost:3001"
