#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"
[[ -d .bootstrap ]] || { echo "Missing .bootstrap archive chunks."; exit 1; }
command -v base64 >/dev/null 2>&1 || { echo "base64 is required."; exit 1; }
command -v tar >/dev/null 2>&1 || { echo "tar is required."; exit 1; }
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
cat .bootstrap/chunk-*.txt > "$TMP/workspace.tar.xz.b64"
base64 --decode "$TMP/workspace.tar.xz.b64" > "$TMP/workspace.tar.xz"
mkdir -p "$TMP/extracted"
tar -xJf "$TMP/workspace.tar.xz" -C "$TMP/extracted"
SOURCE="$TMP/extracted/UltimateSMP-Claude-Workspace"
[[ -d "$SOURCE" ]] || { echo "Archive did not contain expected workspace folder."; exit 1; }
cp -a "$SOURCE"/. "$ROOT"/
rm -rf "$ROOT/.bootstrap"
rm -f "$ROOT/.github/workflows/bootstrap-import.yml" "$ROOT/bootstrap-workspace.sh"
chmod +x "$ROOT/setup.sh" "$ROOT/scripts"/*.sh "$ROOT/.githooks/pre-commit" 2>/dev/null || true
echo "Workspace extracted. Next: read README.md and run ./setup.sh."
