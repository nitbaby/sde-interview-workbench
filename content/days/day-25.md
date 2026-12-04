---
{
  "day": 25,
  "week": 4,
  "title": "React & TypeScript for backend-leaning seniors",
  "summary": "Hooks, rendering model, data fetching and performance, and build the TripDesk UI skeleton.",
  "quiz": "react",
  "labs": [
    {"label": "React + TanStack Query UI with a mock API", "path": "labs/tripdesk-ui"}
  ],
  "deeper": [
    {"label": "React: learn", "url": "https://react.dev/learn", "kind": "docs"},
    {"label": "React: you might not need an effect", "url": "https://react.dev/learn/you-might-not-need-an-effect", "kind": "article"},
    {"label": "TanStack Query overview", "url": "https://tanstack.com/query/latest/docs/framework/react/overview", "kind": "docs"},
    {"label": "TypeScript Handbook", "url": "https://www.typescriptlang.org/docs/handbook/intro.html", "kind": "docs"},
    {"label": "MDN: the JavaScript event loop", "url": "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Event_loop", "kind": "docs"}
  ],
  "tasks": [
    { "title": "React mental model: render/commit, state, effects, keys, reconciliation, memoization", "track": "react", "type": "learn", "minutes": 45 },
    { "title": "Lab: Vite + React + TS app: trips list, search with debounce, create form with validation", "track": "react", "type": "hands-on", "minutes": 70 },
    { "title": "Data fetching with TanStack Query: caching, loading/error states, optimistic update", "track": "react", "type": "hands-on", "minutes": 35 },
    { "title": "JS/TS gotchas: closures, this, event loop, promises vs async/await, generics, utility types", "track": "react", "type": "learn", "minutes": 30 }
  ]
}
---
## Concepts interviewers probe
1. **Rendering**: a component is a function of props+state. State change → re-render of that subtree → diff (reconciliation) → commit to DOM. Re-render ≠ DOM update.
2. **Keys**: stable identity for list items; using the index breaks state when order changes.
3. **`useEffect`**: synchronise with *external* systems; not for deriving state (compute during render) or reacting to events (use handlers). Cleanup function; dependency array is *not* optional guesswork. The linter is right.
4. **State placement**: keep it as local as possible; lift only when shared; context for low-frequency global values (theme, auth), a store/query lib for the rest.
5. **Memoization**: `React.memo`, `useMemo`, `useCallback` help only when a measured re-render is expensive and props are referentially stable. Don't sprinkle them.
6. **Controlled vs uncontrolled** inputs. Accessibility: labels, keyboard, focus.

## Lab: the trips UI
```bash
npm create vite@latest tripdesk-ui -- --template react-ts && cd tripdesk-ui
npm i @tanstack/react-query
```
```tsx
// api.ts
export interface Trip { id: number; destination: string; startDate: string; nights: number; travellers: number }
const BASE = import.meta.env.VITE_API_URL ?? '/api';
export const getTrips = async (q: string): Promise<Trip[]> => {
  const r = await fetch(`${BASE}/trips?destination=${encodeURIComponent(q)}`);
  if (!r.ok) throw new Error(`HTTP ${r.status}`);
  return (await r.json()).content;
};

// useDebounced.ts
import { useEffect, useState } from 'react';
export function useDebounced<T>(value: T, ms = 300) {
  const [v, setV] = useState(value);
  useEffect(() => { const t = setTimeout(() => setV(value), ms); return () => clearTimeout(t); }, [value, ms]);
  return v;
}

// TripList.tsx
import { useQuery } from '@tanstack/react-query';
export function TripList() {
  const [q, setQ] = useState('');
  const debounced = useDebounced(q);
  const { data, isPending, error } = useQuery({ queryKey: ['trips', debounced], queryFn: () => getTrips(debounced) });
  return (
    <section>
      <label>Search <input value={q} onChange={(e) => setQ(e.target.value)} /></label>
      {isPending && <p>Loading…</p>}
      {error && <p role="alert">{error.message}</p>}
      <ul>{data?.map((t) => <li key={t.id}>{t.destination}: {t.nights} nights</li>)}</ul>
    </section>
  );
}
```
Tasks: (1) add the create form with client validation mirroring server rules and display `errors` from the 422 problem+json; (2) add an **optimistic** delete using `useMutation` `onMutate` + rollback; (3) explain what `queryKey` does and why typing fast doesn't fire 10 requests; (4) add a Vitest + Testing Library test for the empty state.

## JavaScript and TypeScript essentials
- **Event loop**: call stack → microtasks (promises) → macrotasks (timers, I/O). `await` yields to microtasks. Predict: `setTimeout(0)` vs `Promise.resolve().then` order.
- **Closures** in loops, `var` vs `let`, hoisting, `this` binding (arrow functions capture lexical `this`).
- TypeScript: `unknown` vs `any`, discriminated unions, `Partial/Pick/Omit/Record`, generics with constraints, `satisfies`, narrowing.
```ts
type Result<T> = { ok: true; value: T } | { ok: false; error: string };
function show<T>(r: Result<T>) { return r.ok ? String(r.value) : r.error; }   // narrowing via discriminant
```
