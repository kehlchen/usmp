#!/usr/bin/env python3
"""Claude Code PreToolUse hook: run tests before a Bash-triggered git commit."""
import json, os, subprocess, sys
from pathlib import Path
try:
    payload = json.load(sys.stdin)
except Exception:
    raise SystemExit(0)
command = str((payload.get("tool_input") or {}).get("command", ""))
if "git commit" not in command or os.environ.get("USMP_SKIP_COMMIT_TESTS") == "1":
    raise SystemExit(0)
root = Path(__file__).resolve().parents[1]
wrapper = root / ("gradlew.bat" if os.name == "nt" else "gradlew")
if not wrapper.exists():
    print("Commit blocked: Gradle wrapper missing. Run setup first.", file=sys.stderr)
    raise SystemExit(2)
run = subprocess.run([str(wrapper), "--no-daemon", "test"], cwd=root)
if run.returncode != 0:
    print("Commit blocked: tests failed. Fix them before committing.", file=sys.stderr)
    raise SystemExit(2)
raise SystemExit(0)
