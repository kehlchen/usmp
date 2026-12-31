#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PY="$ROOT/tools/paper-docs-mcp/.venv/bin/python"
if [[ ! -x "$PY" ]]; then
  echo "Paper Docs MCP is not installed. Run ./setup.sh first." >&2
  exit 1
fi
cd "$ROOT"
exec "$PY" "$ROOT/tools/paper-docs-mcp/server.py"
