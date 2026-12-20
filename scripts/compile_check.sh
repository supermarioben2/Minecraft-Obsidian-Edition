#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MCP_DIR="$ROOT/work/retromcp-164"
SRC_DIR="$MCP_DIR/minecraft/src"
LIBS_DIR="$MCP_DIR/jars/libraries"
OUT_DIR="$MCP_DIR/work/classes_check"
LOG_FILE="$ROOT/work/compile_check.log"
JAVAC="/usr/lib/jvm/temurin-8-jdk/bin/javac"

mkdir -p "$OUT_DIR" "$(dirname "$LOG_FILE")"
find "$SRC_DIR" -name "*.java" > "$ROOT/work/sources.list"

CP=$(find "$LIBS_DIR" -maxdepth 1 -name "*.jar" | tr '\n' ':')

set +e
"$JAVAC" -source 1.6 -target 1.6 \
  -sourcepath "$SRC_DIR" \
  -cp "$CP" \
  -d "$OUT_DIR" \
  @"$ROOT/work/sources.list" >"$LOG_FILE" 2>&1
RC=$?
set -e

echo "Compile exit code: $RC"
echo "Log saved to: $LOG_FILE"
grep -E "error:|warning:" "$LOG_FILE" | head -n 40 || true
exit "$RC"
