from __future__ import annotations

import os
import re
from html.parser import HTMLParser
from pathlib import Path
from typing import Iterable

from mcp.server.fastmcp import FastMCP

ROOT = Path(__file__).resolve().parents[2]
PAPER_DOCS = Path(os.environ.get("PAPER_DOCS_DIR", ROOT / "docs/reference/papermc-docs")).resolve()
PAPER_JAVADOCS = Path(os.environ.get("PAPER_JAVADOCS_DIR", ROOT / "docs/reference/paper-javadocs")).resolve()
MAX_FILE_BYTES = 2_000_000

mcp = FastMCP("paper-docs")


class TextExtractor(HTMLParser):
    def __init__(self) -> None:
        super().__init__()
        self.parts: list[str] = []
        self.skip_depth = 0

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        if tag in {"script", "style", "nav", "header", "footer"}:
            self.skip_depth += 1

    def handle_endtag(self, tag: str) -> None:
        if tag in {"script", "style", "nav", "header", "footer"} and self.skip_depth:
            self.skip_depth -= 1

    def handle_data(self, data: str) -> None:
        if not self.skip_depth:
            value = " ".join(data.split())
            if value:
                self.parts.append(value)


def _text(path: Path) -> str:
    raw = path.read_text(encoding="utf-8", errors="replace")
    if path.suffix.lower() in {".html", ".htm"}:
        parser = TextExtractor()
        parser.feed(raw)
        return " ".join(parser.parts)
    return raw


def _safe_file(root: Path, relative_path: str) -> Path:
    candidate = (root / relative_path).resolve()
    if root not in candidate.parents and candidate != root:
        raise ValueError("Path traversal is not allowed.")
    if not candidate.is_file():
        raise FileNotFoundError(f"Reference file not found: {relative_path}")
    if candidate.stat().st_size > MAX_FILE_BYTES:
        raise ValueError("File is too large for this MCP reader; use the browser/Javadocs directly.")
    return candidate


def _iter_files(root: Path, suffixes: set[str], max_files: int = 12000) -> Iterable[Path]:
    if not root.is_dir():
        return
    count = 0
    for path in root.rglob("*"):
        if path.is_file() and path.suffix.lower() in suffixes:
            if path.stat().st_size <= MAX_FILE_BYTES:
                yield path
                count += 1
                if count >= max_files:
                    break


def _search(root: Path, query: str, suffixes: set[str], limit: int) -> str:
    terms = [t.lower() for t in re.findall(r"[A-Za-z0-9_.$-]+", query) if len(t) > 1]
    if not terms:
        return "Provide a search query with at least one meaningful term."
    if not root.is_dir():
        return f"Reference directory is missing: {root}. Run ./setup.sh first."
    hits: list[tuple[int, str, str]] = []
    for path in _iter_files(root, suffixes):
        try:
            content = _text(path)
        except (OSError, UnicodeError):
            continue
        lower = content.lower()
        name = path.name.lower()
        score = sum(lower.count(term) for term in terms) + sum(4 for term in terms if term in name)
        if score <= 0:
            continue
        # Prefer concise context around the first matching term.
        first = next((lower.find(term) for term in terms if lower.find(term) >= 0), 0)
        start = max(0, first - 180)
        excerpt = re.sub(r"\s+", " ", content[start:first + 420]).strip()
        rel = path.relative_to(root).as_posix()
        hits.append((score, rel, excerpt))
    hits.sort(key=lambda item: (-item[0], item[1]))
    if not hits:
        return f"No results for '{query}' in {root.name}. Verify setup or search official online docs."
    lines = [f"Search results for: {query}"]
    for score, rel, excerpt in hits[:max(1, min(limit, 20))]:
        lines.append(f"\n[{score}] {rel}\n{excerpt}")
    return "\n".join(lines)


@mcp.tool()
def search_paper_docs(query: str, limit: int = 8) -> str:
    """Search locally downloaded official PaperMC documentation Markdown/MDX/HTML."""
    return _search(PAPER_DOCS, query, {".md", ".mdx", ".html", ".htm"}, limit)


@mcp.tool()
def search_paper_api(query: str, limit: int = 10) -> str:
    """Search locally downloaded Paper API Javadocs. Run setup.sh to fetch the configured version."""
    return _search(PAPER_JAVADOCS, query, {".html", ".htm"}, limit)


@mcp.tool()
def read_paper_reference(source: str, relative_path: str) -> str:
    """Read a file from source='docs' or source='javadocs' using a path returned by a search tool."""
    if source == "docs":
        root = PAPER_DOCS
    elif source == "javadocs":
        root = PAPER_JAVADOCS
    else:
        return "source must be either 'docs' or 'javadocs'."
    try:
        path = _safe_file(root, relative_path)
        content = _text(path)
        return content[:50000]
    except (OSError, ValueError) as exc:
        return f"Unable to read reference: {exc}"


@mcp.tool()
def paper_reference_status() -> str:
    """Report local documentation availability and configured Paper API version."""
    gradle_props = ROOT / "gradle.properties"
    version = "unknown"
    if gradle_props.exists():
        for line in gradle_props.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.strip().startswith("paperApiVersion="):
                version = line.split("=", 1)[1].strip()
                break
    return (
        f"Configured Paper API: {version}\n"
        f"PaperMC docs present: {PAPER_DOCS.is_dir()} ({PAPER_DOCS})\n"
        f"Paper API Javadocs present: {PAPER_JAVADOCS.is_dir()} ({PAPER_JAVADOCS})\n"
        "If either reference is missing, run ./setup.sh. Always verify that the downloaded Javadocs match the Gradle dependency version."
    )


if __name__ == "__main__":
    mcp.run(transport="stdio")
