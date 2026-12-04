"""Heading-aware Markdown chunking with word-window overlap.

Each day file = JSON front matter between two `---` lines, then Markdown. We:
  1. emit an "Overview" chunk from the front matter (title, summary, task titles);
  2. split the body on `##` / `###` headings (ignoring `#` lines inside code fences);
  3. split any section longer than ``max_words`` into windows that overlap by ``overlap`` words.
"""
from __future__ import annotations

import json
import re
from dataclasses import dataclass
from pathlib import Path

DEFAULT_DAYS_DIR = Path(__file__).resolve().parent.parent.parent.parent / "content" / "days"
HEADING = re.compile(r"^(#{2,3})\s+(.*\S)\s*$")


@dataclass(frozen=True)
class Chunk:
    id: str
    file: str       # e.g. "day-10.md"
    heading: str    # e.g. "Lab: see the N+1 with your own eyes"
    text: str       # what we show / quote
    title: str      # day title, indexed together with heading + text

    @property
    def index_text(self) -> str:
        return f"{self.title}. {self.heading}. {self.text}"

    @property
    def citation(self) -> str:
        return f"{self.file} § {self.heading}"


def split_front_matter(raw: str) -> tuple[dict, str]:
    parts = raw.split("\n---\n", 1)
    if raw.startswith("---\n") and len(parts) == 2:
        fm, body = parts[0][4:], parts[1]
        try:
            return json.loads(fm), body
        except ValueError:
            return {}, raw
    return {}, raw


def sections(body: str) -> list[tuple[str, str]]:
    """(heading, text) pairs. `###` headings are labelled 'Parent > Child'."""
    out: list[tuple[str, list[str]]] = [("", [])]
    parent, in_code = "", False
    for line in body.splitlines():
        if line.lstrip().startswith("```"):
            in_code = not in_code
        m = None if in_code else HEADING.match(line)
        if m:
            level, title = len(m.group(1)), m.group(2)
            if level == 2:
                parent, label = title, title
            else:
                label = f"{parent} > {title}" if parent else title
            out.append((label, []))
        else:
            out[-1][1].append(line)
    return [(h, "\n".join(ls).strip()) for h, ls in out if "\n".join(ls).strip()]


def windows(words: list[str], max_words: int, overlap: int) -> list[list[str]]:
    if len(words) <= max_words:
        return [words]
    if overlap >= max_words:
        raise ValueError("overlap must be smaller than max_words")
    step, out, i = max_words - overlap, [], 0
    while True:
        out.append(words[i:i + max_words])
        if i + max_words >= len(words):
            return out
        i += step


def chunk_file(path: Path, max_words: int = 150, overlap: int = 30) -> list[Chunk]:
    meta, body = split_front_matter(path.read_text(encoding="utf-8"))
    title = f"Day {meta.get('day', '?')}: {meta.get('title', path.stem)}"
    chunks: list[Chunk] = []
    if meta:
        tasks = "; ".join(t["title"] for t in meta.get("tasks", []))
        overview = f"{meta.get('summary', '')} Tasks: {tasks}"
        chunks.append(Chunk(f"{path.name}#0", path.name, "Overview", overview, title))
    for heading, text in sections(body):
        for j, w in enumerate(windows(text.split(), max_words, overlap)):
            label = heading or "Intro"
            chunks.append(Chunk(f"{path.name}#{len(chunks)}", path.name, label, " ".join(w) if len(text.split()) > max_words else text, title))
    return chunks


def load_corpus(days_dir: Path | str = DEFAULT_DAYS_DIR, max_words: int = 150, overlap: int = 30) -> list[Chunk]:
    files = sorted(Path(days_dir).glob("day-*.md"))
    if not files:
        raise FileNotFoundError(f"no day-*.md files in {days_dir}")
    return [c for f in files for c in chunk_file(f, max_words, overlap)]
