# Lab 04: TripDesk MCP server (day 28)

TypeScript server using `@modelcontextprotocol/sdk` (1.x, `McpServer.registerTool` / `registerResource`; the older `server.tool()` is deprecated) and `zod`. Data is in memory (`src/data.ts`); no TripDesk needed.

Exposes: tools `search_trips`, `get_trip` (both read-only); resource `tripdesk://destinations`; resource template `tripdesk://trips/{id}`.

```bash
npm install          # a local .npmrc forces the public registry for @modelcontextprotocol
npm run build        # tsc -> dist/
npm test             # node:test via tsx: in-memory client/server + a real stdio spawn
npm run dev          # run the server on stdio (logs go to stderr only)
```

## Register in Claude Code
```bash
claude mcp add tripdesk -- node /ABSOLUTE/PATH/labs/ai/04-mcp-server/dist/index.js
# or without building:
claude mcp add tripdesk -- npx --prefix /ABSOLUTE/PATH/labs/ai/04-mcp-server tsx /ABSOLUTE/PATH/labs/ai/04-mcp-server/src/index.ts
claude mcp list
```
Then ask: "Find Lisbon trips longer than 3 nights using tripdesk."

## Test with the MCP Inspector
```bash
npx @modelcontextprotocol/inspector node dist/index.js
```
Open the printed URL, connect, then try Tools > List > `search_trips` and Resources.

## Trust and security notes
- **Tool descriptions and results are prompt input.** A malicious or compromised server can put instructions in descriptions or in data (`description` fields here are marked untrusted for that reason).
- Prefer an **allow-list** of servers, review the source (or pin versions) before installing, re-review on update.
- **Scope credentials**: give a server the minimum token; this one needs none. Do not hand a server your broad tokens.
- Keep tools **read-only** unless needed; require **human approval** for writes in the client; enforce authorization in server code with the end user's identity, never from model-supplied arguments.
- Validate inputs (zod schemas here) and never log to stdout on stdio transport (it corrupts the protocol).

## Tasks
1. Add a `get_price` tool with zod validation and a test.
2. Add a prompt (`registerPrompt`) such as "plan_trip" and list it in a test.
3. Switch to Streamable HTTP transport and think about what authentication you would now need.
