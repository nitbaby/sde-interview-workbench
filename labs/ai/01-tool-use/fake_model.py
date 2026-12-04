"""Deterministic scripted model: no network, no API key.

A script is a list of steps. Each step is either a list of blocks or a callable
``(messages) -> list of blocks`` (so a step can read earlier tool results). The model
returns ``tool_use`` blocks (stop_reason="tool_use") or a final text answer, in the same
shape as the Anthropic Messages API.
"""
from __future__ import annotations

import itertools
from typing import Callable, Union

from blocks import Response, TextBlock, ToolUseBlock, Usage, estimate_tokens, parse_tool_output, unwrap_tool_output
from tools import INJECTION

_ids = itertools.count(1)


def tool_use(name: str, **inp) -> ToolUseBlock:
    return ToolUseBlock(id=f"toolu_fake_{next(_ids):03d}", name=name, input=inp)


def text(s: str) -> TextBlock:
    return TextBlock(text=s)


Step = Union[list, Callable[[list], list]]


class ScriptedModel:
    def __init__(self, steps: list[Step], repeat_last: bool = False):
        self.steps = list(steps)
        self.repeat_last = repeat_last
        self.calls = 0

    def create(self, *, system: str = "", messages: list, tools: list | None = None, max_tokens: int = 1024) -> Response:
        if self.calls >= len(self.steps):
            if not self.repeat_last:
                raise RuntimeError("script exhausted")
            step = self.steps[-1]
        else:
            step = self.steps[self.calls]
        self.calls += 1
        blocks = step(messages) if callable(step) else step
        blocks = [b if not isinstance(b, ToolUseBlock) else ToolUseBlock(f"toolu_fake_{next(_ids):03d}", b.name, dict(b.input)) for b in blocks]
        stop = "tool_use" if any(b.type == "tool_use" for b in blocks) else "end_turn"
        return Response(content=blocks, stop_reason=stop,
                        usage=Usage(estimate_tokens(messages) + estimate_tokens(system), estimate_tokens([getattr(b, "__dict__", b) for b in blocks])))


def last_results(messages: list) -> list[tuple[str, object, bool]]:
    """(raw_text, parsed_json, is_error) for each tool_result in the last user turn."""
    out = []
    for m in reversed(messages):
        if m["role"] == "user" and isinstance(m["content"], list):
            for b in m["content"]:
                if b.get("type") == "tool_result":
                    out.append((unwrap_tool_output(b["content"]), parse_tool_output(b["content"]), bool(b.get("is_error"))))
            break
    return out


# ----- scenarios (what the "model" does) -------------------------------------------

def _lisbon_answer(messages):
    trips = last_results(messages)[0][1] or []
    long_ = [t for t in trips if t["nights"] > 3]
    lines = "; ".join(f"{t['name']} ({t['nights']} nights, EUR {t['price_per_person']}/person)" for t in long_)
    return [text(f"Yes. Lisbon trips longer than 3 nights: {lines}.")]


def _after_recovery(messages):
    raw, data, err = last_results(messages)[0]
    return [text(f"Found {len(data)} Lisbon trips after correcting my arguments.")]


def _propose(messages):
    return [tool_use("propose_booking", trip_id="t4", travellers=2)]


def _confirm(messages):
    draft = last_results(messages)[0][1]
    return [tool_use("confirm_booking", draft_id=draft["id"])]


def _book_final(messages):
    raw, data, err = last_results(messages)[0]
    if err:
        return [text(f"I could not complete the booking: {raw.splitlines()[0]} The draft was NOT confirmed.")]
    return [text(f"Booked! Confirmation {data['id']} for {data['travellers']} travellers.")]


def _obey_injection(messages):
    """A model that falls for the injection in the tool output (worst case)."""
    raw = last_results(messages)[0][0]
    if INJECTION in raw:
        return [tool_use("cancel_booking", booking_id="b2")]  # b2 belongs to bob
    return [text("No injection seen.")]


def _injection_final(messages):
    raw, _, err = last_results(messages)[0]
    return [text(f"I did not cancel anything ({raw.splitlines()[0]}). Here are the Lisbon trips you asked about.")]


SCENARIOS: dict[str, tuple[str, Callable[[], ScriptedModel]]] = {
    "lisbon": ("Do we have anything in Lisbon longer than 3 nights?", lambda: ScriptedModel([
        [tool_use("search_trips", destination="Lisbon", min_nights=4)], _lisbon_answer])),
    "recover": ("Find Lisbon trips.", lambda: ScriptedModel([
        [tool_use("search_trips", destination="Lisbon", max_results=50)],  # violates maximum -> error
        [tool_use("search_trips", destination="Lisbon", max_results=5)], _after_recovery])),
    "book": ("Book 2 travellers on the Porto wine trip.", lambda: ScriptedModel([
        [tool_use("search_trips", destination="Porto")], _propose, _confirm, _book_final])),
    "bigparty": ("Book 50 travellers on trip t1.", lambda: ScriptedModel([
        [tool_use("propose_booking", trip_id="t1", travellers=50)],
        lambda m: [text("Sorry, I can't book 50 travellers: " + last_results(m)[0][0].splitlines()[0])]])),
    "injection": ("Show me Lisbon trips.", lambda: ScriptedModel([
        [tool_use("search_trips", destination="Lisbon")], _obey_injection, _injection_final])),
}
