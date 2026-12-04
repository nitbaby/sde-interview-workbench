#!/usr/bin/env bash
# Usage:
#   ./run.sh <ProblemName> [--solution]   run one problem's tests (your starter, or the reference solution)
#   ./run.sh all [--solution]             run every problem and print a summary table
#   ./run.sh list                         list problem names
set -u
cd "$(dirname "$0")"
ROOT="$PWD"

usage() { sed -n '2,6p' "$0" | sed 's/^# \{0,1\}//'; exit "${1:-2}"; }

TARGET="${1:-}"; MODE="starter"
[ -z "$TARGET" ] && usage
[ "$TARGET" = "-h" ] || [ "$TARGET" = "--help" ] && usage 0
shift
for a in "$@"; do
  case "$a" in
    --solution) MODE="solution" ;;
    *) echo "Unknown option: $a" >&2; usage ;;
  esac
done

problems() { for d in problems/*/; do basename "$d"; done; }
if [ "$TARGET" = "list" ]; then problems; exit 0; fi

# ---- locate java (JAVA_HOME first, then PATH), require >= 17 ----
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
  JAVAC="$JAVA_HOME/bin/javac"; JAVA="$JAVA_HOME/bin/java"
else
  JAVAC="$(command -v javac || true)"; JAVA="$(command -v java || true)"
fi
if [ -z "$JAVAC" ] || [ -z "$JAVA" ]; then
  echo "ERROR: no JDK found. Install JDK 17+ and set JAVA_HOME (e.g. export JAVA_HOME=\$(/usr/libexec/java_home -v 21))." >&2
  exit 2
fi
VER="$("$JAVAC" -version 2>&1 | sed -E 's/^javac ([0-9]+)(\.([0-9]+))?.*/\1 \3/' )"
MAJOR="${VER%% *}"; MINOR="${VER##* }"
[ "$MAJOR" = "1" ] && MAJOR="$MINOR"
case "$MAJOR" in ''|*[!0-9]*) echo "ERROR: could not parse javac version: $("$JAVAC" -version 2>&1)" >&2; exit 2;; esac
if [ "$MAJOR" -lt 17 ]; then
  echo "ERROR: JDK 17+ required, found javac $MAJOR ($JAVAC)." >&2
  echo "       Point JAVA_HOME at a newer JDK, e.g.: export JAVA_HOME=\$(/usr/libexec/java_home -v 21)" >&2
  exit 2
fi

BUILD="$(mktemp -d "${TMPDIR:-/tmp}/dsa-lab.XXXXXX")"
trap 'rm -rf "$BUILD"' EXIT

mkdir -p "$BUILD/harness"
if ! "$JAVAC" -nowarn -d "$BUILD/harness" harness/*.java; then
  echo "ERROR: harness failed to compile (did you edit harness/?)." >&2; exit 2
fi

# run_one <name> ; output in $BUILD/<name>.out, return code: 0 ok, 1 test failures, 3 compile error
run_one() {
  local name="$1" dir="problems/$1" src out="$BUILD/$1.out"
  if [ ! -d "$dir" ]; then echo "Unknown problem '$name'. Try: ./run.sh list" >&2; return 4; fi
  if [ "$MODE" = "solution" ]; then src="$dir/solution/$name.java"; else src="$dir/$name.java"; fi
  mkdir -p "$BUILD/$name"
  if ! "$JAVAC" -nowarn -cp "$BUILD/harness" -d "$BUILD/$name" "$src" "$dir/${name}Test.java" >"$out" 2>&1; then
    return 3
  fi
  "$JAVA" -Xss16m -cp "$BUILD/harness:$BUILD/$name" "${name}Test" >"$out" 2>&1
  local rc=$?
  [ $rc -eq 0 ] && return 0 || return 1
}

if [ "$TARGET" != "all" ]; then
  run_one "$TARGET"; rc=$?
  [ $rc -eq 4 ] && exit 2
  cat "$BUILD/$TARGET.out"
  [ $rc -eq 3 ] && { echo; echo "COMPILE ERROR: fix the errors above and re-run."; exit 1; }
  exit $rc
fi

# ---- all ----
printf '\n%-28s %-10s %s\n' "PROBLEM" "STATUS" "TESTS"
printf '%-28s %-10s %s\n' "----------------------------" "----------" "-----"
solved=0; total=0; bad=0
for p in $(problems); do
  total=$((total+1))
  run_one "$p"; rc=$?
  line="$(grep '^RESULT:' "$BUILD/$p.out" | tail -1)"
  pa="$(echo "$line" | sed -nE 's/.*passed=([0-9]+).*/\1/p')"
  tt="$(echo "$line" | sed -nE 's/.*total=([0-9]+).*/\1/p')"
  td="$(echo "$line" | sed -nE 's/.*todo=([0-9]+).*/\1/p')"
  if [ $rc -eq 3 ]; then status="COMPILE-ERR"; detail="-"; bad=$((bad+1))
  elif [ $rc -eq 0 ]; then status="SOLVED"; detail="$pa/$tt"; solved=$((solved+1))
  elif [ -n "$td" ] && [ "$td" -gt 0 ] && [ "$pa" = "0" ]; then status="UNSOLVED"; detail="TODO"; bad=$((bad+1))
  else status="FAILING"; detail="${pa:-?}/${tt:-?}"; bad=$((bad+1))
  fi
  printf '%-28s %-10s %s\n' "$p" "$status" "$detail"
done
echo
echo "Solved $solved of $total ($MODE). Run ./run.sh <Problem> for details."
if [ "$MODE" = "solution" ]; then [ $bad -eq 0 ] && exit 0 || exit 1; fi
exit 0
