#!/usr/bin/env bash
set -e

DIR="$(cd "$(dirname "$0")" && pwd)"

echo "=========================================================="
echo "🏋️  IRONPULSE | GYM & MUSCLE GROWTH TRACKER"
echo "=========================================================="

echo "Starting Spring Boot Backend on http://localhost:8080..."
cd "$DIR/backend"
mvn spring-boot:run &
BACKEND_PID=$!

echo "Backend started with PID $BACKEND_PID"

echo "Starting Angular Frontend on http://localhost:4200..."
cd "$DIR/frontend"
npm start &
FRONTEND_PID=$!

echo "Frontend started with PID $FRONTEND_PID"
echo ""
echo "🌟 Application URLs:"
echo "   - Frontend UI:  http://localhost:4200"
echo "   - Backend API:  http://localhost:8080/api"
echo "   - H2 Database:  http://localhost:8080/h2-console"
echo ""
echo "Press Ctrl+C to terminate both servers."

trap "kill $BACKEND_PID $FRONTEND_PID 2>/dev/null" EXIT
wait
