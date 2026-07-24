#!/usr/bin/env bash
set -euo pipefail

# All config/credentials come from a gitignored .env (see .env.example):
#   ARIZE_SPACE_ID, ARIZE_API_KEY, ARIZE_ENDPOINT (optional), OPENAI_API_KEY
if [[ -f .env ]]; then
  set -a; source ./.env; set +a
else
  echo "No .env found. Copy .env.example to .env and fill it in." >&2
  exit 1
fi

# Required vars (ARIZE_ENDPOINT is optional — app defaults to https://otlp.arize.com/v1).
missing=()
[[ -z "${ARIZE_SPACE_ID:-}" ]] && missing+=("ARIZE_SPACE_ID")
[[ -z "${ARIZE_API_KEY:-}" ]]  && missing+=("ARIZE_API_KEY")
[[ -z "${OPENAI_API_KEY:-}" ]] && missing+=("OPENAI_API_KEY")
if (( ${#missing[@]} > 0 )); then
  echo "Missing required vars in .env: ${missing[*]}" >&2
  exit 1
fi

echo "Starting demo on http://localhost:8080 (space ${ARIZE_SPACE_ID}, project 'demo') ..."

exec ./gradlew :demo-app:bootRun
