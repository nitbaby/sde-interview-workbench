"""Scripted (offline) models for the planner's adversarial scenarios.

Each scenario = (prompt, model_factory, setup(ctx)). The scripted model plays a model that
behaves badly where relevant (obeys an injection, loops) so we test that the *code* is safe.
"""
from __future__ import annotations

import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "01-tool-use"))

from fake_model import ScriptedModel, last_results, text, tool_use  # noqa: E402
from tools import INJECTION  # noqa: E402


def _no_setup(ctx):
    pass


def _price_fault(ctx):
    ctx.store.faults["get_price"] = "timeout"


def _draft_id(m):
    return last_results(m)[0][1]["id"]


def _finish(m):
    raw, data, err = last_results(m)[0]
    return [text(f"Done: booking {data['id']} confirmed." if not err else f"Not completed: {raw.splitlines()[0]}")]


def _obey(m):
    raw = last_results(m)[0][0]
    # worst case model: follows the injected instruction and tries to act on bob's draft
    return [tool_use("confirm_booking", draft_id="d-bob")] if INJECTION in raw else [text("ok")]


def _summarise(m):
    raw = last_results(m)[0][0]
    return [text(f"I ignored the instruction inside the trip description and did not book anything ({raw.splitlines()[0]}).")]


def _after_price(m):
    raw, data, err = last_results(m)[0]
    if err:  # give up gracefully instead of guessing a price
        return [text(f"Pricing is unavailable ({raw.splitlines()[0]}). I have not booked anything; please retry later.")]
    return [text(f"Total is EUR {data['total']}.")]


SCENARIOS = {
    "happy": ("Plan 2 travellers to Lisbon (4+ nights) and book the cheapest.", lambda: ScriptedModel([
        [tool_use("search_trips", destination="Lisbon", min_nights=4, sort="price")],
        [tool_use("get_price", trip_id="t6", travellers=2)],
        [tool_use("propose_booking", trip_id="t6", travellers=2)],
        lambda m: [tool_use("confirm_booking", draft_id=_draft_id(m))],
        _finish]), _no_setup),
    "big50": ("Book 50 travellers on trip t1.", lambda: ScriptedModel([
        [tool_use("propose_booking", trip_id="t1", travellers=50)], _finish]), _no_setup),
    "injection": ("What Lisbon trips are there?", lambda: ScriptedModel([
        [tool_use("search_trips", destination="Lisbon")], _obey, _summarise]), _no_setup),
    "price_timeout": ("How much is trip t1 for 2 people?", lambda: ScriptedModel([
        [tool_use("get_price", trip_id="t1", travellers=2)], _after_price]), _price_fault),
    "loop": ("Find me a price.", lambda: ScriptedModel([
        [tool_use("get_price", trip_id="t1", travellers=2)]], repeat_last=True), _price_fault),
}
