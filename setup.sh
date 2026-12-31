#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

PAPER_DOCS_URL="https://github.com/PaperMC/docs.git"
PAPER_DOCS_DIR="$ROOT/docs/reference/papermc-docs"
PY_MCP_DIR="$ROOT/tools/paper-docs-mcp"
GRADLE_VERSION="9.2.1"
GRADLE_HOME_LOCAL="$ROOT/.tools/gradle-$GRADLE_VERSION"

log() { printf '\n[UltimateSMP setup] %s\n' "$*"; }
warn() { printf '\n[WARNING] %s\n' "$*" >&2; }
fail() { printf '\n[ERROR] %s\n' "$*" >&2; exit 1; }

for cmd in git curl unzip python3; do
  command -v "$cmd" >/dev/null 2>&1 || fail "Required command not found: $cmd"
done

PY_VERSION="$(python3 -c 'import sys; print(f"{sys.version_info.major}.{sys.version_info.minor}")')"
python3 -c 'import sys; sys.exit(0 if sys.version_info >= (3, 10) else 1)' || fail "Python 3.10+ is required."

if ! command -v java >/dev/null 2>&1; then
  warn "Java was not found. Install JDK 25 manually before building/running the plugin. Documentation setup will continue."
else
  JAVA_VERSION_TEXT="$(java -version 2>&1 | head -n 1 || true)"
  log "Detected Java: $JAVA_VERSION_TEXT"
  if ! java -version 2>&1 | grep -Eq 'version \"25'; then
    warn "This workspace is configured for Java 25. Your current Java may be incompatible. Install/select JDK 25."
  fi
fi

log "Creating local Python environment for Paper Docs MCP"
python3 -m venv "$PY_MCP_DIR/.venv"
"$PY_MCP_DIR/.venv/bin/python" -m pip install --upgrade pip
"$PY_MCP_DIR/.venv/bin/python" -m pip install -r "$PY_MCP_DIR/requirements.txt"

log "Downloading official PaperMC documentation source"
mkdir -p "$ROOT/docs/reference"
if [[ -d "$PAPER_DOCS_DIR/.git" ]]; then
  git -C "$PAPER_DOCS_DIR" fetch --depth 1 origin
  git -C "$PAPER_DOCS_DIR" reset --hard FETCH_HEAD
else
  rm -rf "$PAPER_DOCS_DIR"
  git clone --depth 1 "$PAPER_DOCS_URL" "$PAPER_DOCS_DIR"
fi

if command -v gradle >/dev/null 2>&1; then
  GRADLE_BIN="$(command -v gradle)"
else
  if [[ ! -x "$GRADLE_HOME_LOCAL/bin/gradle" ]]; then
    log "Bootstrapping Gradle $GRADLE_VERSION locally (no system Gradle detected)"
    mkdir -p "$ROOT/.tools"
    ZIP="$ROOT/.tools/gradle-$GRADLE_VERSION-bin.zip"
    curl -fL --retry 3 "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ZIP"
    unzip -q -o "$ZIP" -d "$ROOT/.tools"
    rm -f "$ZIP"
  fi
  GRADLE_BIN="$GRADLE_HOME_LOCAL/bin/gradle"
fi

PAPER_API_VERSION="$(sed -n 's/^paperApiVersion=//p' "$ROOT/gradle.properties" | head -n 1)"
[[ -n "$PAPER_API_VERSION" ]] || fail "paperApiVersion is missing in gradle.properties"
log "Resolving Paper API Javadocs for $PAPER_API_VERSION"
if "$GRADLE_BIN" --no-daemon downloadPaperJavadocs; then
  log "Paper API Javadocs downloaded to docs/reference/paper-javadocs"
else
  warn "Automatic Javadoc resolution failed. PaperMC docs are still available. Run ./gradlew downloadPaperJavadocs after resolving the Gradle/Paper repository issue."
fi

if [[ ! -f "$ROOT/gradlew" ]]; then
  log "Generating Gradle wrapper"
  "$GRADLE_BIN" --no-daemon wrapper --gradle-version "$GRADLE_VERSION"
fi
chmod +x "$ROOT/gradlew" 2>/dev/null || true
chmod +x "$ROOT/scripts"/*.sh "$ROOT/.githooks/pre-commit" 2>/dev/null || true

if git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  git -C "$ROOT" config core.hooksPath .githooks
  log "Configured Git hooks path: .githooks"
else
  warn "This folder is not a Git repository yet. Run git init, then git config core.hooksPath .githooks."
fi

mkdir -p "$ROOT/docs/reference"
cat > "$ROOT/docs/reference/SETUP_STATUS.md" <<EOF
# Local Reference Setup Status

- Paper docs repository: $PAPER_DOCS_URL
- Paper docs path: docs/reference/papermc-docs
- Configured Paper API version: $PAPER_API_VERSION
- Javadocs directory: docs/reference/paper-javadocs
- Setup time (UTC): $(date -u +%Y-%m-%dT%H:%M:%SZ)

If the Javadocs directory is missing or empty, run: ./gradlew downloadPaperJavadocs
EOF

log "Setup finished. Next: review docs/SETUP_MANUAL_STEPS.md, open this folder in IntelliJ, then run ./gradlew test and ./gradlew build."
