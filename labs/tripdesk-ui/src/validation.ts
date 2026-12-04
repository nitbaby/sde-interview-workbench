export interface TripFormValues {
  destination: string;
  startDate: string; // YYYY-MM-DD from <input type="date">
  nights: string;    // raw input text; parse it yourself
  travellers: string;
}
export type FieldErrors = Partial<Record<keyof TripFormValues, string>>;

/**
 * TODO 1 (client-side validation): return a map of field -> message. An empty object means "valid".
 * Mirror the server rules in mock-server/server.mjs and use EXACTLY these messages (tests/todo.test.tsx checks them):
 *
 *   destination: trimmed is empty            -> 'Destination is required'
 *                trimmed length < 2 or > 60  -> 'Destination must be 2-60 characters'
 *   startDate:   empty                       -> 'Start date is required'
 *                before today (local date)   -> 'Start date cannot be in the past'
 *   nights:      not a whole number 1..60    -> 'Nights must be a whole number between 1 and 60'
 *   travellers:  not a whole number 1..9     -> 'Travellers must be a whole number between 1 and 9'
 *
 * Tip: Number('') is 0 and Number('2.5') is 2.5: use Number.isInteger on the parsed value.
 * Tip: compare dates as YYYY-MM-DD strings; they sort lexicographically.
 */
export function validateTrip(values: TripFormValues): FieldErrors {
  return {};
}
