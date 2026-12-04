import { useState } from 'react';
import { useDebounced } from './useDebounced';
import { useDeleteTrip, useTrips } from './useTrips';

export function TripList() {
  const [q, setQ] = useState('');
  const debounced = useDebounced(q, 300);          // typing "Rome" fires ONE request, not four
  const { data, isPending, error } = useTrips(debounced);
  const remove = useDeleteTrip();

  return (
    <section aria-label="Trips">
      <label>
        Search
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Destination" />
      </label>

      {isPending && <p>Loading…</p>}
      {error && <p role="alert" className="error">Could not load trips: {error.message}</p>}
      {remove.isError && <p role="alert" className="error">Could not delete trip: {remove.error.message}</p>}

      {data && data.length === 0 && <p className="muted">No trips found</p>}
      <ul>
        {data?.map((t) => (
          <li key={t.id}>
            <span>{t.destination}: {t.nights} nights</span>
            <button type="button" className="link" aria-label={`Delete ${t.destination}`} onClick={() => remove.mutate(t.id)}>
              Delete
            </button>
          </li>
        ))}
      </ul>
    </section>
  );
}
