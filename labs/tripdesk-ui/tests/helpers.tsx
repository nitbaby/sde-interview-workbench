import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import { vi } from 'vitest';
import { App } from '../src/App';

export interface Trip { id: number; destination: string; startDate: string; nights: number; travellers: number }

export const LISBON: Trip = { id: 1, destination: 'Lisbon', startDate: '2099-01-10', nights: 5, travellers: 2 };
export const TOKYO: Trip = { id: 2, destination: 'Tokyo', startDate: '2099-02-10', nights: 10, travellers: 2 };

export const json = (status: number, body: unknown, contentType = 'application/json') =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': contentType } });
export const problem = (status: number, extra: Record<string, unknown> = {}) =>
  json(status, { title: 'Problem', status, detail: `server said ${status}`, ...extra }, 'application/problem+json');

export interface RecordedRequest { method: string; path: string; search: string; body?: any }

/**
 * Installs an in-memory fake of the TripDesk API as global fetch.
 * Knobs (set them on the returned object before/while the UI runs):
 *   listFails      -> GET /api/trips answers 500
 *   deleteGate     -> a promise; DELETE waits for it (resolve it to let the server answer)
 *   deleteFails    -> DELETE answers 500 (after the gate)
 *   postResponse   -> a function that may return a custom Response for POST (e.g. a 422 problem+json)
 */
export function installFakeApi(initial: Trip[] = []) {
  const api = {
    trips: [...initial],
    requests: [] as RecordedRequest[],
    listFails: false,
    deleteGate: undefined as Promise<void> | undefined,
    deleteFails: false,
    postResponse: undefined as ((body: any) => Response | undefined) | undefined,
    nextId: 100,
    calls: (method: string) => api.requests.filter((r) => r.method === method),
  };

  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit): Promise<Response> => {
    const url = new URL(String(input), 'http://localhost');
    const method = (init?.method ?? 'GET').toUpperCase();
    const body = init?.body ? JSON.parse(String(init.body)) : undefined;
    api.requests.push({ method, path: url.pathname, search: url.search, body });

    if (method === 'GET' && url.pathname === '/api/trips') {
      if (api.listFails) return problem(500);
      const q = (url.searchParams.get('destination') ?? '').toLowerCase();
      return json(200, { content: api.trips.filter((t) => t.destination.toLowerCase().includes(q)) });
    }
    if (method === 'POST' && url.pathname === '/api/trips') {
      const custom = api.postResponse?.(body);
      if (custom) return custom;
      const trip = { id: api.nextId++, ...body };
      api.trips.push(trip);
      return json(201, trip);
    }
    const m = url.pathname.match(/^\/api\/trips\/(\d+)$/);
    if (method === 'DELETE' && m) {
      if (api.deleteGate) await api.deleteGate;
      if (api.deleteFails) return problem(500, { detail: 'delete refused' });
      api.trips = api.trips.filter((t) => t.id !== Number(m[1]));
      return new Response(null, { status: 204 });
    }
    return problem(404);
  });
  vi.stubGlobal('fetch', fetchMock);
  return api;
}

/** A promise you resolve by hand: lets a test freeze the server mid-request. */
export function deferred() {
  let resolve!: () => void;
  const promise = new Promise<void>((r) => { resolve = r; });
  return { promise, resolve };
}

export function renderApp() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <App />
    </QueryClientProvider>,
  );
}

export const futureDate = () => `${new Date().getFullYear() + 1}-06-15`;
