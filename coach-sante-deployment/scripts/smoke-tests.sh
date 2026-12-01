#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if [[ ! -f .env ]]; then
    echo "Missing .env file (copy .env.example first)" >&2
    exit 2
fi

set -a
. ./.env
set +a

: "${E2E_EMAIL:?E2E_EMAIL is required}"
: "${E2E_PASSWORD:?E2E_PASSWORD is required}"

base="https://${DOMAIN}"
check() {
    local label=$1
    shift
    echo "== $label"
    "$@"
}

check "gateway health" curl -fsS "${base}/actuator/health"

token=$(curl -fsS -X POST "${base}/api/auth/login" \
    -H 'Content-Type: application/json' \
    -d "{\"email\":\"${E2E_EMAIL}\",\"password\":\"${E2E_PASSWORD}\"}" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')

auth=(-H "Authorization: Bearer ${token}")
json=(-H 'Content-Type: application/json')

check "profile" curl -fsS "${base}/api/profiles/me" "${auth[@]}"
check "ai health" curl -fsS "${base}/api/ai/health" "${auth[@]}"
check "coach chain" curl -fsS -X POST "${base}/api/ai/coach" "${auth[@]}" "${json[@]}" \
    -d '{"message":"45 min beginner chest dumbbell without barbell","topN":5}'
check "nutrition chain" curl -fsS -X POST "${base}/api/ai/nutrition/recommend" "${auth[@]}" "${json[@]}" \
    -d '{"diet":"vegetarian","topN":3}'
check "lifestyle chain" curl -fsS -X POST "${base}/api/ai/lifestyle/analyze" "${auth[@]}" "${json[@]}" \
    -d '{"age":30,"sleepDuration":7.5,"qualityOfSleep":7,"physicalActivityLevel":50,"stressLevel":4,"heartRate":68,"dailySteps":8000}'
check "history" curl -fsS "${base}/api/history" "${auth[@]}"
check "notifications" curl -fsS "${base}/api/notifications" "${auth[@]}"

echo "E2E smoke tests passed."
