export interface TripFormValues {
  destination: string;
  startDate: string; // YYYY-MM-DD from <input type="date">
  nights: string;    // raw input text
  travellers: string;
}
export type FieldErrors = Partial<Record<keyof TripFormValues, string>>;

/** local date as YYYY-MM-DD (not toISOString(), which is UTC and can be off by a day) */
function today(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

function wholeBetween(raw: string, min: number, max: number): boolean {
  if (raw.trim() === '') return false;           // Number('') === 0, so reject empty explicitly
  const n = Number(raw);
  return Number.isInteger(n) && n >= min && n <= max;
}

/** Mirrors the server rules in mock-server/server.mjs. Empty object = valid. */
export function validateTrip(values: TripFormValues): FieldErrors {
  const errors: FieldErrors = {};

  const destination = values.destination.trim();
  if (!destination) errors.destination = 'Destination is required';
  else if (destination.length < 2 || destination.length > 60) errors.destination = 'Destination must be 2-60 characters';

  if (!values.startDate) errors.startDate = 'Start date is required';
  else if (values.startDate < today()) errors.startDate = 'Start date cannot be in the past';

  if (!wholeBetween(values.nights, 1, 60)) errors.nights = 'Nights must be a whole number between 1 and 60';
  if (!wholeBetween(values.travellers, 1, 9)) errors.travellers = 'Travellers must be a whole number between 1 and 9';

  return errors;
}
