#!/usr/bin/env node
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import { createServer } from "./server.js";

// stdio transport: NEVER write logs to stdout (it carries the protocol). Use stderr.
await createServer().connect(new StdioServerTransport());
console.error("tripdesk MCP server running on stdio");
