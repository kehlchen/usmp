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

python3 -c 'import sys; sys.exit(0 if sys.version_info >= (3, 10) else 1)' || fail "Python 3.10+ is required."

JDK25_AVAILABLE=false
if command -v java >/dev/null 2>&1 && command -v javac >/dev/null 2>&1; then
  JAVA_VERSION_TEXT="$(java -version 2>&1 | head -n 1 || true)"
  log "Detected Java: $JAVA_VERSION_TEXT"
  if java -version 2>&1 | grep -Eq 'version "25' && javac -version 2>&1 | grep -Eq '^javac 25'; then
    JDK25_AVAILABLE=true
  else
    warn "This workspace requires JDK 25. Gradle/Javadoc setup will be skipped until JDK 25 is selected."
  fi
else
  warn "A full JDK 25 (java and javac) was not found. Documentation setup will continue; install JDK 25 and rerun setup.sh for Gradle/Javadocs."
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
  if [[ -e "$PAPER_DOCS_DIR" ]]; then rm -rf "$PAPER_DOCS_DIR"; fi
  git clone --depth 1 "$PAPER_DOCS_URL" "$PAPER_DOCS_DIR"
fi

PAPER_API_VERSION="$(sed -n 's/^paperApiVersion=//p' "$ROOT/gradle.properties" | head -n 1)"
[[ -n "$PAPER_API_VERSION" ]] || fail "paperApiVersion is missing in gradle.properties"

if [[ "$JDK25_AVAILABLE" == true ]]; then
  GRADLE_BIN=""
  if command -v gradle >/dev/null 2>&1; then
    SYSTEM_GRADLE="$(command -v gradle)"
    SYSTEM_GRADLE_VERSION="$("$SYSTEM_GRADLE" --version | awk '/^Gradle / { print; exit }')"
    if [[ "$SYSTEM_GRADLE_VERSION" == "Gradle $GRADLE_VERSION" ]]; then
      GRADLE_BIN="$SYSTEM_GRADLE"
    else
      warn "System Gradle $SYSTEM_GRADLE_VERSION found; using local Gradle $GRADLE_VERSION."
    fi
  fi
  if [[ -z "$GRADLE_BIN" ]]; then
    if [[ ! -x "$GRADLE_HOME_LOCAL/bin/gradle" ]]; then
      log "Bootstrapping Gradle $GRADLE_VERSION locally"
      mkdir -p "$ROOT/.tools"
      ZIP="$ROOT/.tools/gradle-$GRADLE_VERSION-bin.zip"
      curl -fL --retry 3 "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ZIP"
      unzip -q -o "$ZIP" -d "$ROOT/.tools"
      rm -f "$ZIP"
    fi
    GRADLE_BIN="$GRADLE_HOME_LOCAL/bin/gradle"
  fi

  if "$GRADLE_BIN" --no-daemon downloadPaperJavadocs; then
    log "Paper API Javadocs downloaded to docs/reference/paper-javadocs"
  else
    warn "Paper Javadoc resolution failed; check the configured Paper API coordinate."
  fi

  if [[ ! -f "$ROOT/gradlew" ]]; then
    log "Generating Gradle wrapper"
    "$GRADLE_BIN" --no-daemon wrapper --gradle-version "$GRADLE_VERSION" || fail "Gradle wrapper generation failed."
  fi
  chmod +x "$ROOT/gradlew" 2>/dev/null || true
else
  warn "Skipped Gradle/Javadoc setup. After installing JDK 25, rerun setup.sh."
fi

chmod +x "$ROOT/scripts"/*.sh "$ROOT/.githooks/pre-commit" 2>/dev/null || true
if git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  git -C "$ROOT" config core.hooksPath .githooks
  log "Configured Git hooks path: .githooks"
else
  warn "This folder is not a Git repository; Git hooks were not configured."
fi

cat > "$ROOT/docs/reference/SETUP_STATUS.md" <<EOF
# Local Reference Setup Status

- Paper docs repository: $PAPER_DOCS_URL
- Paper docs path: docs/reference/papermc-docs
- Configured Minecraft version: $(sed -n 's/^minecraftVersion=//p' "$ROOT/gradle.properties" | head -n 1)
- Configured Paper API version: $PAPER_API_VERSION
- Javadocs directory: docs/reference/paper-javadocs
- JDK 25 detected: $JDK25_AVAILABLE
- Setup time (UTC): $(date -u +%Y-%m-%dT%H:%M:%SZ)

If Javadocs or the Gradle wrapper are missing, install/select JDK 25 and rerun ./setup.sh.
EOF

log "Setup finished. Review docs/SETUP_MANUAL_STEPS.md. Run ./gradlew clean check when the wrapper is available."
