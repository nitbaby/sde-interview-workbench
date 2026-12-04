#!/usr/bin/env bash
# Mint a DEMO HS256 JWT for the `secure` profile (no identity provider needed).
# Usage: scripts/mint-token.sh [scopes] [roles-json] [ttl-seconds]
#   scripts/mint-token.sh                              # read+write, ADMIN, 1h
#   scripts/mint-token.sh "trips.read" '[]' 600        # read-only, no roles
# The secret below MUST match tripdesk.security.demo-hmac-secret in application-secure.yml (demo value only).
set -euo pipefail
SECRET="${TRIPDESK_DEMO_HMAC_SECRET:-demo-only-hmac-secret-not-for-production-0123456789}"
SCOPES="${1:-trips.read trips.write}"
ROLES="${2:-[\"ADMIN\"]}"
TTL="${3:-3600}"

b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
header=$(printf '{"alg":"HS256","typ":"JWT"}' | b64url)
exp=$(( $(date +%s) + TTL ))
payload=$(printf '{"sub":"demo-user","scope":"%s","roles":%s,"exp":%s}' "$SCOPES" "$ROLES" "$exp" | b64url)
sig=$(printf '%s.%s' "$header" "$payload" | openssl dgst -sha256 -hmac "$SECRET" -binary | b64url)
printf '%s.%s.%s\n' "$header" "$payload" "$sig"
