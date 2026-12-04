# Lab 01: TripDesk tool use (day 27)

```bash
python agent.py --scenario lisbon                 # happy path, scripted model
python agent.py --scenario recover                # tool error -> model corrects arguments
python agent.py --scenario book --approve         # irreversible confirm_booking approved
python agent.py --scenario book --deny            # ...denied: nothing is booked
python agent.py --scenario injection --approve    # model obeys injected text; tool code still refuses
python agent.py --live --prompt "Any Lisbon trips over 3 nights?"   # real API (unverified)
pytest -q
```

| File | Role |
|---|---|
| `tools.py` | JSON schemas + implementations over an in-process fake TripDesk; schema validator; `execute()` |
| `agent.py` | the loop: step/token/wall-clock/per-tool budgets, trace table, approval gate, errors as results |
| `fake_model.py` | `ScriptedModel` + scenarios; returns `tool_use` blocks then final text |
| `live_model.py` | lazy `anthropic` wrapper for `--live` |
| `blocks.py` | content-block dataclasses mirroring the Messages API |

Optional: `TRIPDESK_URL=http://localhost:8080` makes `search_trips` call your real TripDesk (`/api/trips?destination=`), unverified.

## Where the rules live (and what the tests prove)
- **Authorization**: `get_booking`, `cancel_booking`, `confirm_booking` compare the record owner to `ctx.user_id` (set by the app). Test: a model that *obeys* the injected "cancel all bookings" and a human who approves everything still cannot touch bob's booking.
- **Approval**: `agent.run_agent` asks the `approver` for tools with `requires_approval`; `tools.execute` independently refuses unless `approved=True` (defence in depth; the flag is not in the model-visible schema).
- **Validation**: enums, min/max, patterns, `additionalProperties: false`; 50 travellers is rejected before any code runs.
- **Errors**: exceptions become `is_error` tool results so the model can recover.

## Tasks
1. Add a `list_my_bookings` tool; make sure it only returns the caller's bookings and add a test.
2. Make `search_trips` fail 50% of the time (`store.faults`) and watch the retry behaviour in a new scenario.
3. Lower `Budget(max_tokens=...)` until the run stops with `token_budget`. What would you show the user?
4. Run with `--live` and compare the real model's trace table with the scripted one.
