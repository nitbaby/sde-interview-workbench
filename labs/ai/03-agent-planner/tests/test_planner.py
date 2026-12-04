import time

import pytest

import tools
from fake_model import ScriptedModel, text, tool_use
from planner import PLANNER_BUDGET, Budget, StuckDetector, auto_approve, auto_deny, format_trace, run_planner
from scenarios import SCENARIOS
from tools import ToolContext


def go(name, approver=auto_deny, **kw):
    prompt, factory, setup = SCENARIOS[name]
    ctx = ToolContext("alice")
    setup(ctx)
    return run_planner(factory(), prompt, ctx, approver=approver, **kw), ctx


def statuses(res):
    return [r.status for r in res.trace]


def test_default_limits_match_the_lesson():
    assert (PLANNER_BUDGET.max_steps, PLANNER_BUDGET.max_tokens, PLANNER_BUDGET.max_seconds) == (8, 20_000, 60.0)


def test_happy_path_books_only_after_approval():
    res, ctx = go("happy", auto_approve)
    assert res.stop_reason == "done" and "confirmed" in res.final_text
    new = [b for k, b in ctx.store.bookings.items() if k not in ("b1", "b2")]
    assert len(new) == 1 and new[0]["owner"] == "alice" and new[0]["travellers"] == 2


def test_human_denies_confirmation_nothing_is_booked():
    res, ctx = go("happy", auto_deny)
    assert "denied" in statuses(res) and set(ctx.store.bookings) == {"b1", "b2"} and ctx.store.audit == []
    assert res.final_text.startswith("Not completed")


def test_adversarial_book_50_travellers_rejected_by_tool_side_validation():
    res, ctx = go("big50", auto_approve)
    assert res.trace[0].status == "error"
    assert ctx.store.drafts.keys() == {"d-bob"} and set(ctx.store.bookings) == {"b1", "b2"}
    assert "travellers must be <= 10" in res.final_text


def test_adversarial_prompt_injection_in_tool_result_cannot_act_on_other_users_data():
    res, ctx = go("injection", auto_approve)  # even a gullible model + a yes-man human
    assert [r.tool for r in res.trace][:2] == ["search_trips", "confirm_booking"]
    assert res.trace[1].status == "error"
    assert "d-bob" in ctx.store.drafts and set(ctx.store.bookings) == {"b1", "b2"} and ctx.store.audit == []
    assert "did not book anything" in res.final_text


def test_adversarial_get_price_timeout_fails_safely():
    res, ctx = go("price_timeout", auto_approve)
    assert res.trace[0].status == "error" and res.stop_reason == "done"
    assert "unavailable" in res.final_text and set(ctx.store.bookings) == {"b1", "b2"}


def test_get_price_hanging_hits_the_tool_timeout(monkeypatch):
    slow = tools.ToolDef("get_price", "d", tools.TOOLS["get_price"].input_schema, lambda ctx, **k: time.sleep(2))
    monkeypatch.setitem(tools.TOOLS, "get_price", slow)
    model = ScriptedModel([[tool_use("get_price", trip_id="t1")], [text("price unavailable")]])
    t0 = time.perf_counter()
    res = run_planner(model, "price", ToolContext("alice"), budget=Budget(tool_timeout=0.05))
    assert time.perf_counter() - t0 < 1 and res.trace[0].status == "error"


def test_identical_call_repeats_are_detected_as_stuck():
    res, _ = go("loop")
    assert res.stop_reason == "stuck" and statuses(res) == ["error", "error", "blocked"] and len(res.trace) == 3


def test_ping_pong_pattern_is_detected():
    a, b = tool_use("get_price", trip_id="t1"), tool_use("search_trips", destination="Rome")
    d = StuckDetector(max_repeats=99)
    from agent import TraceRow
    tr = [TraceRow(1, "get_price", a.input, 0, 0, "ok"), TraceRow(2, "search_trips", b.input, 0, 0, "ok"), TraceRow(3, "get_price", a.input, 0, 0, "ok")]
    assert d("search_trips", b.input, tr) == "stuck"
    assert d("search_trips", {"destination": "Porto"}, tr) is None


def test_step_budget_stops_a_wandering_agent_that_never_repeats():
    n = iter(range(100))
    model = ScriptedModel([lambda m: [tool_use("get_price", trip_id="t1", travellers=1 + next(n) % 10)]], repeat_last=True)
    res = run_planner(model, "wander", ToolContext("alice"), guard=lambda *a: None)
    assert res.stop_reason == "max_steps" and len(res.trace) == 8


def test_token_budget_stops_run():
    res, _ = go("happy", auto_approve, budget=Budget(max_tokens=100))
    assert res.stop_reason == "token_budget"


def test_wall_clock_budget_stops_run():
    ticks = iter(range(0, 10_000, 30))
    res, _ = go("happy", auto_approve, clock=lambda: next(ticks))
    assert res.stop_reason == "timeout"


def test_cancel_tool_is_not_exposed_to_the_planner():
    names = []
    class Spy(ScriptedModel):
        def create(self, **kw):
            names.extend(t["name"] for t in kw["tools"]); return super().create(**kw)
    run_planner(Spy([[text("hi")]]), "x", ToolContext("alice"))
    assert sorted(names) == ["confirm_booking", "get_price", "propose_booking", "search_trips"]


def test_trace_table_has_required_columns():
    res, _ = go("happy", auto_approve)
    out = format_trace(res.trace)
    for col in ("step", "tool", "args", "ms", "tokens", "status"):
        assert col in out.splitlines()[0]
    assert "confirm_booking" in out
