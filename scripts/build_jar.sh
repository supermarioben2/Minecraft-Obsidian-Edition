#!/usr/bin/env bash
# Builds work/dist/minecraft-obsidian.jar from the edited source tree.
# The jar contains Mojang assets: it stays in work/ (gitignored) and must not be shared.
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/prism_env.sh"

SRC_DIR="$MCP_DIR/minecraft/src"
VANILLA_JAR="$MCP_DIR/jars/minecraft.jar"
VANILLA_SHA1="1703704407101cf72bd88e68579e3696ce733ecd"
BUILD_DIR="$ROOT/work/build_jar"
LOG_FILE="$ROOT/work/build_jar.log"

[ -x "$JDK_DIR/bin/javac" ] || die "Java 8 JDK not found at $JDK_DIR"
[ -d "$SRC_DIR" ] || die "source tree not found at $SRC_DIR"
[ -f "$VANILLA_JAR" ] || die "original jar not found at $VANILLA_JAR"
echo "$VANILLA_SHA1  $VANILLA_JAR" | sha1sum --check --status || die "original jar is not the unmodified $MC_VERSION jar"

# Use exactly the libraries Prism supplies at run time, so that code depending on
# anything else fails here instead of crashing in the game.
CP="$(python3 - "$PRISM_DIR" "$MC_VERSION" "$LWJGL_VERSION" <<'PY'
import hashlib, json, os, sys
prism, mc, lwjgl = sys.argv[1:]
paths = []
for meta in (f"net.minecraft/{mc}", f"org.lwjgl/{lwjgl}"):
    meta_file = f"{prism}/meta/{meta}.json"
    if not os.path.exists(meta_file):
        sys.exit(f"ERROR: {meta_file} is missing; launch a {mc} instance in Prism once")
    with open(meta_file) as f:
        libraries = json.load(f)["libraries"]
    for lib in libraries:
        artifact = lib.get("downloads", {}).get("artifact")
        if not artifact or "natives" in lib:
            continue
        group, name, version = lib["name"].split(":")[:3]
        path = f"{prism}/libraries/{group.replace('.', '/')}/{name}/{version}/{name}-{version}.jar"
        if not os.path.exists(path):
            sys.exit(f"ERROR: {path} is missing; launch a {mc} instance in Prism once")
        with open(path, "rb") as f:
            if hashlib.sha1(f.read()).hexdigest() != artifact["sha1"]:
                sys.exit(f"ERROR: {path} does not match its expected checksum")
        paths.append(path)
print(":".join(paths))
PY
)"

CP="$CP:$(extra_classpath)"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/content" "$DIST_DIR"
find "$SRC_DIR" -name '*.java' | sed 's/.*/"&"/' > "$BUILD_DIR/sources.list"

echo "Compiling..."
if ! "$JDK_DIR/bin/javac" -nowarn -encoding UTF-8 -source 1.8 -target 1.8 \
    -cp "$CP" -d "$BUILD_DIR/content" @"$BUILD_DIR/sources.list" >"$LOG_FILE" 2>&1; then
  grep 'error:' "$LOG_FILE" | head -n 40 >&2 || true
  die "compile failed; full log: $LOG_FILE"
fi

# Original non-code files, without Mojang's signatures (they only match the original classes).
unzip -q "$VANILLA_JAR" -d "$BUILD_DIR/content" -x '*.class' 'META-INF/*'
# Resource files in the source tree override the originals.
(cd "$SRC_DIR" && find . -type f ! -name '*.java' -exec cp --parents {} "$BUILD_DIR/content/" \;)

"$JDK_DIR/bin/jar" cfe "$BUILD_DIR/$JAR_NAME" net.minecraft.client.main.Main -C "$BUILD_DIR/content" .
mv -f "$BUILD_DIR/$JAR_NAME" "$DIST_DIR/$JAR_NAME"

echo "Classes: $(find "$BUILD_DIR/content" -name '*.class' | wc -l)"
echo "Built:   $DIST_DIR/$JAR_NAME"
