#!/usr/bin/env bash
# NOT VERIFIED: needs a Redis 6+ on localhost:6379 (e.g. `docker run -d -p 6379:6379 redis:7-alpine`).
# Fires 30 token-bucket requests (capacity 10, refill 5/s) and prints allowed/denied.
set -euo pipefail
cd "$(dirname "$0")"
redis-cli DEL "rl:demo" >/dev/null
for i in $(seq 1 30); do
  now_ms=$(python3 -c 'import time; print(int(time.time()*1000))')
  out=$(redis-cli --eval tokenbucket.lua "rl:demo" , 10 5 "$now_ms" 1 | tr '\n' ' ')
  echo "$i -> $out"
done
