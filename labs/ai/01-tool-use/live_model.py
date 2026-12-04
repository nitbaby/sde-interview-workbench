"""Thin wrapper over the `anthropic` SDK. Used ONLY with --live (needs ANTHROPIC_API_KEY).

Imported lazily so offline mode never needs the package. NOT verified in this repo (no key).
"""
from __future__ import annotations

import os

from blocks import Response, TextBlock, ToolUseBlock, Usage

DEFAULT_MODEL = "claude-sonnet-5-5"


class LiveModel:
    def __init__(self, model: str | None = None):
        if not os.environ.get("ANTHROPIC_API_KEY"):
            raise SystemExit("--live needs ANTHROPIC_API_KEY (offline mode needs nothing).")
        import anthropic  # lazy import

        self.client = anthropic.Anthropic()
        self.model = model or os.environ.get("MODEL", DEFAULT_MODEL)

    def create(self, *, system: str, messages: list, tools: list, max_tokens: int = 1024) -> Response:
        r = self.client.messages.create(model=self.model, max_tokens=max_tokens, system=system, tools=tools, messages=messages)
        blocks = []
        for b in r.content:
            if b.type == "text":
                blocks.append(TextBlock(b.text))
            elif b.type == "tool_use":
                blocks.append(ToolUseBlock(b.id, b.name, dict(b.input)))
        return Response(blocks, r.stop_reason, Usage(r.usage.input_tokens, r.usage.output_tokens))
