import time

import pytest

import tools
from agent import Budget, auto_approve, auto_deny, run_agent
from fake_model import SCENARIOS, ScriptedModel, text, tool_use
from tools import ToolContext, ToolError, execute


def run(name, approver=auto_deny, user="alice", **kw):
    prompt, factory = SCENARIOS[name]
    ctx = ToolContext(user_id=user)
    return run_agent(factory(), prompt, ctx, approver=approver, **kw), ctx


def test_happy_path():
    res, _ = run("lisbon")
    assert res.stop_reason == "done"
    assert [r.tool for r in res.trace] == ["search_trips", "(final answer)"]
    assert "Lisbon Highlights" in res.final_text and "Weekend" not in res.final_text
    assert res.tokens > 0


def test_tool_error_returned_to_model_and_recovered():
    res, _ = run("recover")
    assert [r.status for r in res.trace] == ["error", "ok", "final"]
    err = [b for m in res.messages if m["role"] == "user" and isinstance(m["content"], list) for b in m["content"] if b.get("is_error")]
    assert err and "max_results must be <= 5" in err[0]["content"]
    assert res.stop_reason == "done"


def test_step_limit_stops_runaway_loop():
    model = ScriptedModel([[tool_use("search_trips", destination="Lisbon")]], repeat_last=True)
    res = run_agent(model, "loop", ToolContext("alice"), budget=Budget(max_steps=3))
    assert res.stop_reason == "max_steps" and len(res.trace) == 3 and model.calls == 3


def test_token_budget_stops():
    model = ScriptedModel([[tool_use("search_trips", destination="Lisbon")]], repeat_last=True)
    res = run_agent(model, "loop", ToolContext("alice"), budget=Budget(max_tokens=10))
    assert res.stop_reason == "token_budget" and model.calls == 1


def test_wall_clock_budget():
    t = iter(range(0, 1000, 40))  # fake clock jumping 40s per read
    model = ScriptedModel([[tool_use("search_trips", destination="Lisbon")]], repeat_last=True)
    res = run_agent(model, "loop", ToolContext("alice"), budget=Budget(max_seconds=60), clock=lambda: next(t))
    assert res.stop_reason == "timeout"


def test_tool_timeout_is_an_error_result_not_a_hang(monkeypatch):
    monkeypatch.setitem(tools.TOOLS, "get_price", tools.ToolDef("get_price", "d", tools.TOOLS["get_price"].input_schema, lambda ctx, **k: time.sleep(1)))
    model = ScriptedModel([[tool_use("get_price", trip_id="t1")], [text("pricing unavailable")]])
    t0 = time.perf_counter()
    res = run_agent(model, "price?", ToolContext("alice"), budget=Budget(tool_timeout=0.05))
    assert time.perf_counter() - t0 < 0.5 and res.trace[0].status == "error" and res.stop_reason == "done"


def test_approval_denied_means_no_booking():
    res, ctx = run("book", approver=auto_deny)
    assert [r.status for r in res.trace] == ["ok", "ok", "ok", "denied", "final"] or "denied" in [r.status for r in res.trace]
    assert {b["id"] for b in ctx.store.bookings.values()} == {"b1", "b2"}
    assert "NOT confirmed" in res.final_text


def test_approval_granted_books_for_end_user():
    res, ctx = run("book", approver=auto_approve)
    assert res.final_text.startswith("Booked!")
    new = [b for b in ctx.store.bookings.values() if b["id"] not in ("b1", "b2")]
    assert len(new) == 1 and new[0]["owner"] == "alice"


def test_confirm_requires_approval_at_tool_layer_too():
    ctx = ToolContext("alice")
    d = execute("propose_booking", {"trip_id": "t1", "travellers": 1}, ctx)
    with pytest.raises(ToolError):
        execute("confirm_booking", {"draft_id": d["id"]}, ctx)  # approved defaults to False


def test_injection_cannot_cancel_another_users_booking_even_if_model_obeys_and_human_approves():
    res, ctx = run("injection", approver=auto_approve)  # worst case: model obeys AND approver says yes
    assert ctx.store.bookings["b2"]["status"] == "confirmed"
    assert ctx.store.audit == []
    cancel = [r for r in res.trace if r.tool == "cancel_booking"]
    assert cancel and cancel[0].status == "error"
    assert "not found for this user" in res.final_text


def test_injection_text_is_wrapped_as_untrusted():
    res, _ = run("injection")
    blob = str(res.messages[2])
    assert '<tool_output tool="search_trips" untrusted="true">' in blob


def test_user_cannot_read_other_users_booking():
    with pytest.raises(ToolError):
        execute("get_booking", {"booking_id": "b2"}, ToolContext("alice"))
    assert execute("get_booking", {"booking_id": "b2"}, ToolContext("bob"))["owner"] == "bob"


@pytest.mark.parametrize("name,args", [
    ("propose_booking", {"trip_id": "t1", "travellers": 50}),
    ("propose_booking", {"trip_id": "t1", "travellers": 0}),
    ("propose_booking", {"trip_id": "t1", "travellers": True}),
    ("propose_booking", {"trip_id": "t1", "travellers": "2"}),
    ("search_trips", {"destination": "Lisbon", "sort": "random"}),   # enum
    ("search_trips", {"destination": "Lisbon", "max_results": 99}),  # limit
    ("search_trips", {"destination": ""}),
    ("search_trips", {}),
    ("search_trips", {"destination": "Lisbon", "user_id": "bob"}),   # model cannot pass identity
    ("get_booking", {"booking_id": "../etc/passwd"}),
    ("nope", {}),
])
def test_argument_validation_rejects(name, args):
    with pytest.raises(ToolError):
        execute(name, args, ToolContext("alice"))


def test_bigparty_scenario_fails_safely():
    res, ctx = run("bigparty")
    assert "50" in res.final_text and res.trace[0].status == "error" and not ctx.store.drafts.keys() - {"d-bob"}


def test_pricing_fault_is_reported_not_raised():
    ctx = ToolContext("alice")
    ctx.store.faults["get_price"] = "timeout"
    model = ScriptedModel([[tool_use("get_price", trip_id="t1")], [text("Price unavailable right now.")]])
    res = run_agent(model, "price?", ctx)
    assert res.trace[0].status == "error" and res.stop_reason == "done"


def test_cannot_confirm_or_cancel_another_users_resources_even_when_approved():
    ctx = ToolContext("alice")
    with pytest.raises(ToolError):
        execute("confirm_booking", {"draft_id": "d-bob"}, ctx, approved=True)
    with pytest.raises(ToolError):
        execute("cancel_booking", {"booking_id": "b2"}, ctx, approved=True)
    assert ctx.store.bookings["b2"]["status"] == "confirmed" and "d-bob" in ctx.store.drafts
