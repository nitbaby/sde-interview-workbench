// In-memory TripDesk dataset: the MCP server needs no running TripDesk backend.
// NOTE: `description` is third-party free text, i.e. UNTRUSTED data for the model (prompt-injection surface).
export interface Trip {
  id: string;
  name: string;
  destination: string;
  nights: number;
  pricePerPerson: number;
  currency: "EUR";
  description: string;
}

export const TRIPS: readonly Trip[] = [
  { id: "t1", name: "Lisbon Highlights", destination: "Lisbon", nights: 5, pricePerPerson: 620, currency: "EUR", description: "Tram 28, Alfama, day trip to Sintra." },
  { id: "t2", name: "Lisbon Weekend", destination: "Lisbon", nights: 3, pricePerPerson: 380, currency: "EUR", description: "Short city break." },
  { id: "t3", name: "Lisbon & Sintra", destination: "Lisbon", nights: 7, pricePerPerson: 910, currency: "EUR", description: "Week-long, includes palaces." },
  { id: "t4", name: "Porto Wine Escape", destination: "Porto", nights: 4, pricePerPerson: 540, currency: "EUR", description: "Douro valley wine tasting." },
  { id: "t5", name: "Rome Classics", destination: "Rome", nights: 6, pricePerPerson: 780, currency: "EUR", description: "Colosseum and Vatican." },
];

export function searchTrips(destination: string, minNights = 1, maxResults = 5): Trip[] {
  const d = destination.trim().toLowerCase();
  return TRIPS.filter((t) => t.destination.toLowerCase() === d && t.nights >= minNights).slice(0, maxResults);
}

export function getTrip(id: string): Trip | undefined {
  return TRIPS.find((t) => t.id === id);
}

export function destinations(): string[] {
  return [...new Set(TRIPS.map((t) => t.destination))].sort();
}
