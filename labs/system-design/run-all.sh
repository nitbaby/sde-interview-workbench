#!/usr/bin/env bash
# Runs every Java lab. Usage:  ./run-all.sh            -> run your STARTERS (FAIL until you implement the TODOs)
#                              ./run-all.sh solution   -> run the reference SOLUTIONS (must all PASS)
# Needs JDK 17+ on PATH (developed on JDK 21).
set -u
cd "$(dirname "$0")"
sub=""; [ "${1:-}" = "solution" ] && sub="solution/"
declare -a labs=("01-estimation Estimation" "02-rate-limiter RateLimiters" "03-consistent-hashing ConsistentHash" "04-id-generation IdGeneration" "05-cache-stampede StampedeLab")
bad=0
for l in "${labs[@]}"; do
  set -- $l
  dir=$1; cls=$2
  if (cd "$dir/${sub}" && java "$cls.java" > "${TMPDIR:-/tmp}/lab-$cls.out" 2>&1); then
    echo "[ok]   $dir"
  else
    echo "[FAIL] $dir  (details: cd $dir/${sub} && java $cls.java)"; bad=$((bad+1))
  fi
done
echo; echo "$bad lab(s) failing"; [ $bad -eq 0 ]
