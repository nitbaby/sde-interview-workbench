---
{
  "day": 28,
  "week": 4,
  "title": "Agentic AI II: agents, MCP, multi-agent design & production concerns",
  "summary": "Design agents that are reliable, observable and safe, then build one for TripDesk.",
  "quiz": "ai",
  "labs": [
    {"label": "Planner agent with budgets and approval gate", "path": "labs/ai/03-agent-planner"},
    {"label": "MCP server for TripDesk", "path": "labs/ai/04-mcp-server"}
  ],
  "deeper": [
    {"label": "Anthropic: building effective agents", "url": "https://www.anthropic.com/engineering/building-effective-agents", "kind": "article"},
    {"label": "Model Context Protocol: introduction", "url": "https://modelcontextprotocol.io/introduction", "kind": "docs"},
    {"label": "OWASP Top 10 for LLM applications", "url": "https://owasp.org/www-project-top-10-for-large-language-model-applications/", "kind": "article"},
    {"label": "ReAct: synergizing reasoning and acting", "url": "https://arxiv.org/abs/2210.03629", "kind": "paper"}
  ],
  "tasks": [
    { "title": "Agent patterns: ReAct loop, planning, reflection, routing, orchestrator-workers, human-in-the-loop", "track": "ai", "type": "learn", "minutes": 40 },
    { "title": "MCP (Model Context Protocol): servers, tools/resources/prompts; build a tiny MCP server exposing TripDesk", "track": "ai", "type": "hands-on", "minutes": 60, "links": [{ "label": "MCP docs", "url": "https://modelcontextprotocol.io" }] },
    { "title": "Lab: TripDesk trip-planning agent with budget, step limit, tracing and an approval gate for bookings", "track": "ai", "type": "hands-on", "minutes": 60 },
    { "title": "Production: guardrails, cost control, latency, evals, observability, prompt injection defences", "track": "ai", "type": "learn", "minutes": 30 }
  ]
}
---
## Workflow or agent?
Anthropic's guidance: start with the **simplest** thing. A *workflow* has code-defined control flow (prompt chaining, routing, parallelisation); an *agent* lets the model decide its own steps in a loop. Use agents only when the path can't be predetermined. They cost more, are slower, and compound errors.

| Pattern | Use when |
|---|---|
| Prompt chain | fixed sequence (extract → validate → draft) |
| Routing | classify then dispatch to specialised handlers |
| Parallelisation | independent subtasks or voting |
| Orchestrator-workers | subtasks unknown upfront (code edits, research) |
| Evaluator-optimizer | clear quality criteria, iterate |
| **Agent loop** | open-ended, tool-rich, verifiable results |

## The agent loop (and its safety rails)
```
while not done and steps < MAX_STEPS and spend < BUDGET:
    action = model(state, tools)            # think + choose a tool
    if action.requires_approval: wait_for_human()
    observation = execute(action)           # sandboxed, authorised as the END USER
    state.append(observation)               # summarise/trim to protect the context window
```
Rails: step & token budgets, timeouts, idempotent tools, **least-privilege** credentials, human approval for irreversible actions (payments, deletes), loop/stuck detection, full **traces** of every thought/tool call for debugging.

## Lab: MCP server for TripDesk (TypeScript)
MCP standardises how AI apps discover and call tools/resources, so you write the integration once and any MCP client can use it.
```bash
mkdir tripdesk-mcp && cd tripdesk-mcp && npm init -y && npm i @modelcontextprotocol/sdk zod
```
```ts
// server.ts (check the SDK docs for current API names; they evolve)
import { McpServer } from '@modelcontextprotocol/sdk/server/mcp.js';
import { StdioServerTransport } from '@modelcontextprotocol/sdk/server/stdio.js';
import { z } from 'zod';

const server = new McpServer({ name: 'tripdesk', version: '0.1.0' });

server.tool('search_trips', 'Search trips by destination', { destination: z.string() }, async ({ destination }) => {
  const r = await fetch(`http://localhost:8080/api/trips?destination=${encodeURIComponent(destination)}`);
  return { content: [{ type: 'text', text: await r.text() }] };
});

await server.connect(new StdioServerTransport());
```
Register it in an MCP-capable client (Claude Desktop/Claude Code: `claude mcp add tripdesk -- npx tsx server.ts`) and ask it to find Lisbon trips. Answer: what are the **trust** implications of connecting a third-party MCP server? (Tool descriptions are prompt input; prefer allow-lists, review code, scope credentials.)

## Lab: the planner agent
Extend day 27's loop:
1. Tools: `search_trips`, `get_price(trip_id)`, `propose_booking(trip_id, travellers)` (returns a draft), `confirm_booking(draft_id)` (**requires human y/n**).
2. Hard limits: 8 steps, 20k tokens, 60 s wall clock.
3. Print a trace table: step, tool, args, latency, tokens.
4. Adversarial tests: ask it to book 50 travellers; give it a tool result containing an injection string; make `get_price` time out. Does it fail safely?

## Production concerns checklist
- **Evals in CI** on a golden set; track pass rate, cost/task, latency p95.
- **Prompt injection**: treat all retrieved/tool content as untrusted data; separate instructions from data; constrain tools; validate outputs; don't let the model decide authorisation.
- **Cost/latency**: choose smaller models for easy steps (routing/classification), cache prompts/prefixes, stream output, parallel tool calls, trim context.
- **Reliability**: retries with backoff, schema-validated outputs, fallbacks, idempotent side effects.
- **Observability**: log prompts, tool calls, token usage, version of prompt/model; redact PII.
- **Governance**: data residency, retention, human oversight, audit trail.

## Be ready to answer
"Design an AI agent that handles customer-service refunds." Cover: tools and permissions, approval thresholds, grounding in policy docs (RAG), eval strategy, failure/abuse handling, metrics (resolution rate, escalation rate, cost per ticket), rollout (shadow mode → assisted → autonomous for low-risk).
