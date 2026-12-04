import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { createTrip, deleteTrip, getTrips, type Trip } from './api';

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

/** Optimistic delete: remove the row immediately, roll back from a snapshot if the server refuses. */
export function useDeleteTrip() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: deleteTrip,
    onMutate: async (id: number) => {
      await qc.cancelQueries({ queryKey: ['trips'] });                       // an in-flight refetch must not overwrite the optimistic state
      const snapshot = qc.getQueriesData<Trip[]>({ queryKey: ['trips'] });   // every cached search, not just the visible one
      qc.setQueriesData<Trip[]>({ queryKey: ['trips'] }, (old) => old?.filter((t) => t.id !== id));
      return { snapshot };
    },
    onError: (_err, _id, ctx) => {
      ctx?.snapshot.forEach(([key, data]) => qc.setQueryData(key, data));    // rollback
    },
    onSettled: () => qc.invalidateQueries({ queryKey: ['trips'] }),          // success or failure: re-sync with the server
  });
}
