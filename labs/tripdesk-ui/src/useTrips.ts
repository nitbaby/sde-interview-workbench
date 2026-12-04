import { useMutation, useQuery, useQueryClient, keepPreviousData } from '@tanstack/react-query';
import { createTrip, deleteTrip, getTrips } from './api';

/** The queryKey is the cache identity: ['trips', 'Rome'] and ['trips', ''] are different cache entries. */
export const tripsKey = (destination: string) => ['trips', destination] as const;

export function useTrips(destination: string) {
  return useQuery({
    queryKey: tripsKey(destination),
    queryFn: () => getTrips(destination),
    placeholderData: keepPreviousData, // keep showing the old list while a new search loads
  });
}

export function useCreateTrip() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: createTrip,
    onSuccess: () => qc.invalidateQueries({ queryKey: ['trips'] }), // refetch every cached trips list
  });
}

/**
 * TODO 3 (optimistic delete with rollback). Right now this waits for the server and then refetches,
 * so the row stays visible until the DELETE returns. Make it feel instant:
 *
 *   onMutate(id):  await qc.cancelQueries({ queryKey: ['trips'] })        // stop in-flight refetches overwriting us
 *                  snapshot = qc.getQueriesData<Trip[]>({ queryKey: ['trips'] })
 *                  qc.setQueriesData<Trip[]>({ queryKey: ['trips'] }, old => old?.filter(t => t.id !== id))
 *                  return { snapshot }                                     // becomes `context`
 *   onError(_e, _id, ctx): put every [key, data] pair of ctx.snapshot back with qc.setQueryData
 *   onSettled:     qc.invalidateQueries({ queryKey: ['trips'] })           // re-sync with the server either way
 *
 * Try it by hand: delete "Atlantis" (id 13); the mock server always answers 500 for it.
 */
export function useDeleteTrip() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: deleteTrip,
    onSuccess: () => qc.invalidateQueries({ queryKey: ['trips'] }),
  });
}
