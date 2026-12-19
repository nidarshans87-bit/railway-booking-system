#!/usr/bin/env bash
set -euo pipefail

HEALTH_URL="${1:-http://localhost:8081/actuator/health}"
TIMEOUT_SECONDS="${2:-120}"
INTERVAL_SECONDS="${3:-3}"

echo "Waiting for ${HEALTH_URL} to report UP (timeout: ${TIMEOUT_SECONDS}s)..."

elapsed=0
last_response=""

while [ "$elapsed" -lt "$TIMEOUT_SECONDS" ]; do
  if response="$(curl -fsS --max-time 5 "$HEALTH_URL" 2>/dev/null)"; then
    last_response="$response"
    if printf '%s' "$response" | grep -Eq '"status"[[:space:]]*:[[:space:]]*"UP"'; then
      echo "Smoke test passed: ${HEALTH_URL} returned UP after ${elapsed}s."
      echo "Response: ${response}"
      exit 0
    fi
  fi

  sleep "$INTERVAL_SECONDS"
  elapsed=$((elapsed + INTERVAL_SECONDS))
done

echo "ERROR: Smoke test failed. ${HEALTH_URL} did not return UP within ${TIMEOUT_SECONDS}s." >&2
if [ -n "$last_response" ]; then
  echo "Last response: ${last_response}" >&2
fi
exit 1
