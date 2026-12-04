# Lab 03: trip-planning agent with rails (day 28)

Reuses lab 01's loop (`../01-tool-use`, imported through a `sys.path` insert in `conftest.py` / `planner.py`).

```bash
python planner.py --scenario happy --approve     # search -> price -> draft -> approved confirm
python planner.py --scenario happy --deny        # human says no: nothing booked
python planner.py --scenario big50               # 50 travellers rejected by tool-side validation
python planner.py --scenario injection --approve # gullible model + yes-man human; still safe
python planner.py --scenario price_timeout       # get_price fails -> graceful answer
python planner.py --scenario loop                # identical failing call repeated -> halted as "stuck"
pytest -q
```

Hard limits (`planner.PLANNER_BUDGET`): 8 steps, 20k tokens, 60 s wall clock (+5 s per tool call).
Trace table columns: step, tool, args, ms, tokens, status (`ok|error|denied|blocked|final`).
`StuckDetector` halts on a repeated identical call (3rd attempt) or an A,B,A,B ping-pong. `cancel_booking` is not even exposed to the planner (least privilege).

## Adversarial tests (all in `tests/test_planner.py`)
Book 50 travellers; injection in a tool result; `get_price` timeout and hang; human denial; step, token and wall-clock budgets; loop and ping-pong detection.

## Tasks
1. Add a `max_cost_eur` approval threshold: auto-approve confirmations under EUR 500, ask above.
2. Add a "reflection" step: before `confirm_booking`, require the model to restate the draft; test that a mismatch blocks the call.
3. Persist the trace as JSON lines and compute p95 latency across scenarios.
4. Design the refund-agent answer from day 28 and sketch which of these rails each risk needs.
