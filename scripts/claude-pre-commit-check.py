#!/usr/bin/env python3
"""Claude Code PreToolUse hook: run tests before a Bash-triggered git commit."""
import json, os, shutil, subprocess, sys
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
if wrapper.exists():
    executable = str(wrapper)
else:
    executable = shutil.which("gradle")
    if not executable:
        print("Gradle is unavailable; local tests skipped. CI must pass before merge.", file=sys.stderr)
        raise SystemExit(0)

if os.name == "nt":
    run = subprocess.run(f'"{executable}" --no-daemon test', cwd=root, shell=True)
else:
    run = subprocess.run([executable, "--no-daemon", "test"], cwd=root)
if run.returncode != 0:
    print("Commit blocked: tests failed. Fix them before committing.", file=sys.stderr)
    raise SystemExit(2)
raise SystemExit(0)
