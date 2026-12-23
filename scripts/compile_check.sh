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

source "$ROOT/scripts/prism_env.sh"
# The game runs on Prism's LWJGL 2.9.4, which has OpenGL 4.4 (Celeritas uses it); MCP's copy is 2.9.0, so Prism's goes first.
LWJGL_JAR="$PRISM_DIR/libraries/org/lwjgl/lwjgl/lwjgl/$LWJGL_VERSION/lwjgl-$LWJGL_VERSION.jar"
[ -f "$LWJGL_JAR" ] || die "$LWJGL_JAR is missing; launch a $MC_VERSION instance in Prism once"
CP="$LWJGL_JAR:"$(find "$LIBS_DIR" -maxdepth 1 -name "*.jar" | tr '\n' ':')$(extra_classpath)

set +e
"$JAVAC" -source 1.8 -target 1.8 \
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
