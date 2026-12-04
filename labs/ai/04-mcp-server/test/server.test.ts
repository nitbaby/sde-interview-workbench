import assert from "node:assert/strict";
import { test } from "node:test";
import { Client } from "@modelcontextprotocol/sdk/client/index.js";
import { StdioClientTransport } from "@modelcontextprotocol/sdk/client/stdio.js";
import { InMemoryTransport } from "@modelcontextprotocol/sdk/inMemory.js";
import { createServer } from "../src/server.js";

async function connectInMemory() {
  const [clientT, serverT] = InMemoryTransport.createLinkedPair();
  const server = createServer();
  const client = new Client({ name: "test", version: "0.0.0" });
  await Promise.all([server.connect(serverT), client.connect(clientT)]);
  return { client, close: () => client.close() };
}

const text = (r: any): string => r.content[0].text;

test("lists search_trips and get_trip as read-only tools", async () => {
  const { client, close } = await connectInMemory();
  const { tools } = await client.listTools();
  assert.deepEqual(tools.map((t) => t.name).sort(), ["get_trip", "search_trips"]);
  assert.ok(tools.every((t) => t.annotations?.readOnlyHint === true));
  assert.deepEqual(tools.find((t) => t.name === "search_trips")!.inputSchema.required, ["destination"]);
  await close();
});

test("search_trips filters by destination and min_nights", async () => {
  const { client, close } = await connectInMemory();
  const r = await client.callTool({ name: "search_trips", arguments: { destination: "lisbon", min_nights: 4 } });
  const trips = JSON.parse(text(r));
  assert.deepEqual(trips.map((t: any) => t.id), ["t1", "t3"]);
  await close();
});

test("get_trip returns a trip, and an error result for unknown ids", async () => {
  const { client, close } = await connectInMemory();
  assert.equal(JSON.parse(text(await client.callTool({ name: "get_trip", arguments: { trip_id: "t4" } }))).destination, "Porto");
  const bad = await client.callTool({ name: "get_trip", arguments: { trip_id: "t99" } });
  assert.equal(bad.isError, true);
  await close();
});

test("invalid arguments are rejected by the zod schema", async () => {
  const { client, close } = await connectInMemory();
  const r = await client.callTool({ name: "search_trips", arguments: { destination: "Lisbon", max_results: 50 } }).catch((e) => e);
  assert.ok(r instanceof Error || (r as any).isError === true);
  const r2 = await client.callTool({ name: "get_trip", arguments: { trip_id: "../../etc/passwd" } }).catch((e) => e);
  assert.ok(r2 instanceof Error || (r2 as any).isError === true);
  await close();
});

test("resources: static list + template read", async () => {
  const { client, close } = await connectInMemory();
  const { resources } = await client.listResources();
  assert.ok(resources.some((r) => r.uri === "tripdesk://destinations"));
  const dest = await client.readResource({ uri: "tripdesk://destinations" });
  assert.deepEqual(JSON.parse(dest.contents[0].text as string), ["Lisbon", "Porto", "Rome"]);
  const t = await client.readResource({ uri: "tripdesk://trips/t2" });
  assert.equal(JSON.parse(t.contents[0].text as string).name, "Lisbon Weekend");
  await close();
});

test("real stdio: spawn the server process, initialize, list tools, call one", async () => {
  const transport = new StdioClientTransport({ command: process.execPath, args: ["--import", "tsx", "src/index.ts"], stderr: "pipe" });
  const client = new Client({ name: "stdio-test", version: "0.0.0" });
  await client.connect(transport); // performs the initialize handshake
  assert.equal(client.getServerVersion()?.name, "tripdesk");
  assert.equal((await client.listTools()).tools.length, 2);
  assert.match(text(await client.callTool({ name: "search_trips", arguments: { destination: "Rome" } })), /Rome Classics/);
  await client.close();
});
