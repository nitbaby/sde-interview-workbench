# Agentic AI labs (days 27-28)

Runnable, tested versions of the labs in `content/days/day-27.md` and `day-28.md`.
**Every lab runs fully offline by default** with a deterministic scripted model. No API key, no network.
Pass `--live` (with `ANTHROPIC_API_KEY` set) to swap in the real Anthropic API.

| Lab | Day | What you run | Tests |
|---|---|---|---|
| [01-tool-use](01-tool-use/) | 27 | TripDesk tool-calling loop: budgets, trace table, approval gate, authz in tool code | `pytest` (26) |
| [02-rag](02-rag/) | 27 | Mini-RAG over `content/days/*.md`: BM25 + toy vectors + RRF, citations, "I don't know", eval harness | `pytest` (17) |
| [03-agent-planner](03-agent-planner/) | 28 | Planner agent: 8 steps / 20k tokens / 60 s, stuck detection, adversarial tests | `pytest` (14) |
| [04-mcp-server](04-mcp-server/) | 28 | TypeScript MCP server (tools + resources) with in-memory TripDesk data | `npm test` (6) |

## Prerequisites
- Python 3.10+ (developed on 3.12), Node 20+ (for lab 04). No Docker.

## Setup
```bash
cd labs/ai
python3 -m venv .venv && source .venv/bin/activate
pip install -r 01-tool-use/requirements.txt        # just pytest; add `anthropic` only for --live
cd 01-tool-use && pytest -q                        # run pytest from inside each lab directory
```
Each Python lab is a flat set of modules; run `pytest` and the CLIs from inside the lab directory.
Lab 03 imports lab 01's modules via a documented `sys.path` insert (no copies).

## Offline vs live
| | offline (default) | `--live` |
|---|---|---|
| Model | `fake_model.py` scripted responses shaped like Anthropic content blocks | `anthropic` SDK, model `claude-sonnet-5-5` (override with env `MODEL`) |
| Needs | nothing | `pip install anthropic`, `ANTHROPIC_API_KEY` |
| Purpose | tests, CI, learning the loop and the safety rails | seeing real model behaviour |

Live mode is a thin wrapper and has **not** been exercised in this repo (no key was available). Treat it as untested.
The scripted model deliberately plays a *badly behaved* model (obeys injections, loops) so tests prove the **code** is safe, not that the model behaves.

## Safety notes
- Authorization is enforced inside tool code using the **end user's** identity; the model can never pass identity.
- Irreversible tools need human approval (`--approve` / `--deny` flags exist for tests and demos; the default asks on a TTY and denies otherwise).
- Tool output and retrieved text are **untrusted data**: delimited in `<tool_output>` / `<doc>` tags, never treated as instructions.
- Do not point `TRIPDESK_URL` at anything you do not control; do not paste real PII or secrets into prompts.
- Lab 04: connecting third-party MCP servers is a trust decision, see its README.
