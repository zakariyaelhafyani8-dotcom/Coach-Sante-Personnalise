#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/backend"
if [[ -f .env ]]; then
    set -a
    . ./.env
    set +a
fi
: "${SPRING_DATASOURCE_PASSWORD:?Set it in backend/.env (see .env.example)}"
: "${JWT_SECRET:?Set it in backend/.env (see .env.example)}"
echo "🚀 Starting IronPulse Gym Tracker Backend (Spring Boot 3.3.4 on http://localhost:8080)..."
mvn spring-boot:run
