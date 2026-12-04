export interface Trip {
  id: number;
  destination: string;
  startDate: string; // YYYY-MM-DD
  nights: number;
  travellers: number;
}
export type NewTrip = Omit<Trip, 'id'>;

/** RFC 7807 problem details, plus the `errors` map the TripDesk API adds on 422. */
export interface Problem {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  errors?: Record<string, string>;
}

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    /** field name -> message (only populated for 422 validation problems) */
    public readonly errors: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

// `npm run dev` points this at http://localhost:8099/api (see .env.development) -> cross-origin -> CORS.
// `npm run dev:proxy` and production builds use the same-origin '/api'.
const BASE = import.meta.env.VITE_API_URL ?? '/api';

async function toApiError(r: Response): Promise<ApiError> {
  let problem: Problem = {};
  try {
    problem = (await r.json()) as Problem;
  } catch {
    /* body was empty or not JSON */
  }
  return new ApiError(problem.detail ?? problem.title ?? `HTTP ${r.status}`, r.status, problem.errors ?? {});
}

export async function getTrips(destination: string): Promise<Trip[]> {
  const r = await fetch(`${BASE}/trips?destination=${encodeURIComponent(destination)}`);
  if (!r.ok) throw await toApiError(r);
  return ((await r.json()) as { content: Trip[] }).content;
}

export async function createTrip(trip: NewTrip): Promise<Trip> {
  const r = await fetch(`${BASE}/trips`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(trip),
  });
  if (!r.ok) throw await toApiError(r);
  return (await r.json()) as Trip;
}

export async function deleteTrip(id: number): Promise<void> {
  const r = await fetch(`${BASE}/trips/${id}`, { method: 'DELETE' });
  if (!r.ok) throw await toApiError(r);
}
