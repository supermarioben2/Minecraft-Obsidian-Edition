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

MC_VERSION="1.6.4"
LWJGL_VERSION="2.9.4-nightly-20150209"

die() { echo "ERROR: $*" >&2; exit 1; }
