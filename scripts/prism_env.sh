# Shared settings for build_jar.sh and install_prism.sh. Sourced, not run directly.
# Paths are worked out at run time so that no personal paths are stored in Git.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MCP_DIR="$ROOT/work/retromcp-164"
DIST_DIR="$ROOT/work/dist"
JAR_NAME="minecraft-obsidian.jar"

JDK_DIR="${JDK_DIR:-/usr/lib/jvm/temurin-8-jdk}"

# Prism Launcher's data folder (default: Prism running inside the Lutris flatpak).
PRISM_DIR="${PRISM_DIR:-$HOME/.var/app/net.lutris.Lutris/data/PrismLauncher}"
INSTANCE_NAME="Minecraft Obsidian Edition"
INSTANCE_DIR="$PRISM_DIR/instances/$INSTANCE_NAME"

# Memory for the game, in MB, and how Java cleans it up. Measured at Render Distance Very Far: with the whole 4 GB from the
# start and a small, fixed part for short-lived data, flying has no 60 ms freezes for full clean-ups. The FPS stay the same.
MAX_MEMORY=4096
JAVA_ARGS="-Xmn384m -XX:InitialTenuringThreshold=2 -XX:MaxTenuringThreshold=2"
# Only for computers with at least this much memory (MB): the game really comes to use its 4 GB.
JAVA_ARGS_NEED=12000

MC_VERSION="1.6.4"
LWJGL_VERSION="2.9.4-nightly-20150209"
# Libraries the game needs beyond Mojang's (Maven Central): name, version, SHA-1. From v0.0.8 for the Celeritas terrain
# renderer, from v0.0.18 Netty with QUIC for online worlds (e4mc); its last file, with a classifier after the SHA-1, is for this
# computer's system. Prism downloads them for the installed game; the build scripts read them from work/libs.
EXTRA_LIBRARIES="it.unimi.dsi:fastutil:7.1.0:9835253257524c1be7ab50c057aa2d418fb72082
org.joml:joml:1.10.5:22566d58af70ad3d72308bab63b8339906deb649
io.netty:netty-buffer:4.1.142.Final:8892801c5a57e57ee0cf686ef8ff66c6a60ffa41
io.netty:netty-codec:4.1.142.Final:257dec211cf5ef34ee08c6237fb5fa31f9d67dbf
io.netty:netty-common:4.1.142.Final:ed4b59f9e00d614bfe53ba01ab231544128daa8b
io.netty:netty-handler:4.1.142.Final:bdad330f320c652902dab10a5902fae4f2493330
io.netty:netty-resolver:4.1.142.Final:cc35c3492d3822d77e2d8126ab154ec5437bbbe8
io.netty:netty-transport:4.1.142.Final:e1046979086ea66f248622326765cbf03c3fc8bf
io.netty:netty-transport-native-unix-common:4.1.142.Final:b4c15768cb8a91e199104bcb8c13d82108f05d18
io.netty.incubator:netty-incubator-codec-classes-quic:0.0.75.Final:bcb4499fa6dd6831e5b48e3ffdc649b02dfa29a5
io.netty.incubator:netty-incubator-codec-native-quic:0.0.75.Final:3ae2af89777ce6eed143506312192a8a06f33050:linux-x86_64"
EXTRA_LIBS_DIR="$ROOT/work/libs"
# Prints the extra libraries' jar paths joined by ':' after checking each one's SHA-1.
extra_classpath() {
  local out="" lib group name version sha kind jar
  for lib in $EXTRA_LIBRARIES; do
    IFS=: read -r group name version sha kind <<<"$lib"
    jar="$EXTRA_LIBS_DIR/$name-$version${kind:+-$kind}.jar"
    [ -f "$jar" ] || die "$jar is missing (from Maven Central: $group:$name:$version)"
    echo "$sha  $jar" | sha1sum --check --status || die "$jar does not match its expected checksum"
    out="$out:$jar"
  done
  echo "${out#:}"
}

die() { echo "ERROR: $*" >&2; exit 1; }
