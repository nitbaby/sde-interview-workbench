"""Message block types shaped like the Anthropic Messages API.

The real SDK returns objects with the same attribute names (``.type``, ``.text``,
``.id``, ``.name``, ``.input``, ``.stop_reason``, ``.usage``), so the agent loop
works unchanged with the fake model and the live model.
"""
from __future__ import annotations

import json
import re
from dataclasses import dataclass, field
from typing import Any


@dataclass
class TextBlock:
    text: str
    type: str = "text"


@dataclass
class ToolUseBlock:
    id: str
    name: str
    input: dict
    type: str = "tool_use"


@dataclass
class Usage:
    input_tokens: int = 0
    output_tokens: int = 0


@dataclass
class Response:
    content: list
    stop_reason: str  # "tool_use" | "end_turn" | "max_tokens"
    usage: Usage = field(default_factory=Usage)


def block_to_dict(b: Any) -> dict:
    """Convert a block (dataclass or SDK object) to the plain-dict wire format."""
    if isinstance(b, dict):
        return b
    if b.type == "text":
        return {"type": "text", "text": b.text}
    if b.type == "tool_use":
        return {"type": "tool_use", "id": b.id, "name": b.name, "input": dict(b.input)}
    raise ValueError(f"unsupported block type {b.type!r}")


_WRAP = re.compile(r"<tool_output[^>]*>\n(.*)\n</tool_output>", re.S)


def unwrap_tool_output(text: str) -> str:
    m = _WRAP.search(text)
    return m.group(1) if m else text


def parse_tool_output(text: str) -> Any:
    """Extract the JSON payload from a wrapped tool_result string (None if not JSON)."""
    try:
        return json.loads(unwrap_tool_output(text))
    except (ValueError, TypeError):
        return None


def estimate_tokens(obj: Any) -> int:
    """Crude, deterministic token estimate (~4 chars/token) used by the fake model."""
    return max(1, len(json.dumps(obj, default=lambda o: o.__dict__)) // 4)
