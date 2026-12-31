#!/usr/bin/env bash
# Installs the built jar into its own Prism Launcher instance, creating it if needed.
# Only the "Minecraft Obsidian Edition" instance is touched; its worlds and settings are kept.
#
#   install_prism.sh             install work/dist/minecraft-obsidian.jar
#   install_prism.sh --rollback  swap back to the previously installed jar
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/prism_env.sh"

PATCH_FILE="$INSTANCE_DIR/patches/obsidian.json"
INSTALLED="$INSTANCE_DIR/libraries/$JAR_NAME"
PREVIOUS="$INSTALLED.previous"

[ "$#" -le 1 ] || die "too many arguments"
case "${1:-}" in ""|--rollback) ;; *) die "unknown option: $1" ;; esac
[ -d "$PRISM_DIR/instances" ] || die "Prism data folder not found at $PRISM_DIR"
if [ -e "$INSTANCE_DIR" ] && [ ! -f "$PATCH_FILE" ]; then
  die "'$INSTANCE_NAME' already exists but was not made by this script; leaving it alone"
fi

game_running() {
  local pid
  for pid in $(pgrep -x java || true); do
    if tr '\0' '\n' 2>/dev/null <"/proc/$pid/cmdline" | grep -qF "$INSTANCE_DIR/"; then return 0; fi
    case "$(readlink "/proc/$pid/cwd" 2>/dev/null || true)/" in "$INSTANCE_DIR/"*) return 0 ;; esac
  done
  return 1
}
if game_running; then die "the game is running; close it first"; fi

# Prism's description of our component: the game jar, and the libraries it needs beyond Mojang's (EXTRA_LIBRARIES in
# prism_env.sh), which Prism downloads from Maven Central and checks against their SHA-1. Rewritten on every install,
# so a new version's libraries reach an existing instance.
write_patch() {
  local libs="" lib group name version sha kind jar path size
  for lib in $EXTRA_LIBRARIES; do
    IFS=: read -r group name version sha kind <<<"$lib"
    jar="$EXTRA_LIBS_DIR/$name-$version${kind:+-$kind}.jar"
    [ -f "$jar" ] || die "$jar is missing (from Maven Central: $group:$name:$version)"
    size=$(stat -c %s "$jar")
    path="${group//.//}/$name/$version/$name-$version${kind:+-$kind}.jar"
    libs="$libs${libs:+,}
        { \"name\": \"$group:$name:$version${kind:+:$kind}\", \"downloads\": { \"artifact\": { \"url\": \"https://repo1.maven.org/maven2/$path\", \"sha1\": \"$sha\", \"size\": $size } } }"
  done
  cat > "$1.new" <<JSON
{
    "formatVersion": 1,
    "uid": "obsidian",
    "name": "$INSTANCE_NAME",
    "version": "dev",
    "libraries": [$libs
    ],
    "mainJar": {
        "name": "obsidian:minecraft-obsidian:dev",
        "MMC-hint": "local",
        "MMC-filename": "$JAR_NAME"
    }
}
JSON
  mv -f "$1.new" "$1"
}

enough_memory() { [ "$(awk '/^MemTotal/ { print int($2 / 1024) }' /proc/meminfo)" -ge "$JAVA_ARGS_NEED" ]; }

# Gives an existing instance the Java settings of prism_env.sh, but only if its own are still those this script once made.
# Prism keeps them in memory and would write the old ones back, so it must be closed.
tune_java() {
  local cfg="$INSTANCE_DIR/instance.cfg"
  if grep -qxF "JvmArgs=\"$JAVA_ARGS\"" "$cfg" || grep -qxF "JvmArgs=$JAVA_ARGS" "$cfg"; then echo "Java settings: already set."; return; fi
  if ! enough_memory; then echo "Java settings: left alone, as this computer has little memory."; return; fi
  if ! grep -qx "OverrideMemory=true" "$cfg" || ! grep -qx "MinMemAlloc=1024" "$cfg" || ! grep -qx "MaxMemAlloc=$MAX_MEMORY" "$cfg" ||
    grep -qx "OverrideJavaArgs=true" "$cfg" || grep -q "^JvmArgs=." "$cfg"; then
    echo "Java settings: left alone, as they were changed by hand."
    return
  fi
  if pgrep -i "^prismlauncher" >/dev/null; then echo "Java settings: NOT set. Close Prism Launcher and run this again."; return; fi
  sed -e "s/^MinMemAlloc=.*/MinMemAlloc=$MAX_MEMORY/" -e "/^OverrideJavaArgs=/d" -e "/^JvmArgs=/d" \
    -e "s/^OverrideMemory=true$/&\nOverrideJavaArgs=true\nJvmArgs=\"$JAVA_ARGS\"/" "$cfg" > "$cfg.new"
  cp "$cfg" "$cfg.previous"
  mv -f "$cfg.new" "$cfg"
  echo "Java settings: set (the old ones are in instance.cfg.previous)."
}

if [ "${1:-}" = "--rollback" ]; then
  [ -f "$PREVIOUS" ] || die "there is no previous jar to go back to"
  mv "$INSTALLED" "$INSTALLED.swap"
  mv "$PREVIOUS" "$INSTALLED"
  mv "$INSTALLED.swap" "$PREVIOUS"
  echo "Rolled back. Run --rollback again to undo."
  exit 0
fi

[ -f "$DIST_DIR/$JAR_NAME" ] || die "no built jar; run scripts/build_jar.sh first"

if [ ! -e "$INSTANCE_DIR" ]; then
  # Assemble the instance elsewhere, then move it in, so Prism never sees half of one.
  STAGE="$DIST_DIR/instance_stage"
  rm -rf "$STAGE"
  mkdir -p "$STAGE/patches" "$STAGE/libraries" "$STAGE/minecraft"

  cat > "$STAGE/mmc-pack.json" <<JSON
{
    "components": [
        { "uid": "org.lwjgl", "version": "$LWJGL_VERSION", "cachedName": "LWJGL 2", "cachedVersion": "$LWJGL_VERSION", "dependencyOnly": true },
        { "uid": "net.minecraft", "version": "$MC_VERSION", "cachedName": "Minecraft", "cachedVersion": "$MC_VERSION", "important": true },
        { "uid": "obsidian", "version": "dev", "cachedName": "$INSTANCE_NAME", "cachedVersion": "dev" }
    ],
    "formatVersion": 1
}
JSON

  write_patch "$STAGE/patches/obsidian.json"

  {
    printf '%s\n' "[General]" "ConfigVersion=1.2" "InstanceType=OneSix" "name=$INSTANCE_NAME" \
      "iconKey=default" "OverrideMemory=true" "MaxMemAlloc=$MAX_MEMORY"
    if enough_memory; then
      printf '%s\n' "MinMemAlloc=$MAX_MEMORY" "OverrideJavaArgs=true" "JvmArgs=\"$JAVA_ARGS\""
    else
      echo "MinMemAlloc=1024"
    fi
    # Use Prism's own Temurin 8 if present; otherwise Prism picks a Java 8 itself.
    for java in "$PRISM_DIR"/java/eclipse_temurin_jre8*/bin/java; do
      if [ -x "$java" ]; then
        printf '%s\n' "AutomaticJava=false" "OverrideJavaLocation=true" "JavaPath=$java"
        break
      fi
    done
  } > "$STAGE/instance.cfg"

  cp "$DIST_DIR/$JAR_NAME" "$STAGE/libraries/$JAR_NAME"
  mv -T "$STAGE" "$INSTANCE_DIR"
  echo "Created Prism instance: $INSTANCE_NAME"
elif cmp -s "$DIST_DIR/$JAR_NAME" "$INSTALLED"; then
  write_patch "$PATCH_FILE"
  echo "This build is already installed."
  tune_java
else
  cp "$DIST_DIR/$JAR_NAME" "$INSTALLED.new"
  if [ -f "$INSTALLED" ]; then mv -f "$INSTALLED" "$PREVIOUS"; fi
  mv "$INSTALLED.new" "$INSTALLED"
  write_patch "$PATCH_FILE"
  echo "Updated Prism instance: $INSTANCE_NAME (previous jar kept)"
  tune_java
fi
