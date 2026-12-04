// TODO tests: these FAIL on the starter by design (`npm run test:todo`).
// Implement validation.ts, TripForm.tsx and useDeleteTrip in useTrips.ts until they are green.
import { fireEvent, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { validateTrip } from '../src/validation';
import { deferred, futureDate, installFakeApi, json, LISBON, problem, renderApp, TOKYO } from './helpers';

const valid = { destination: 'Porto', startDate: futureDate(), nights: '4', travellers: '2' };

describe('TODO 1: validateTrip', () => {
  it('accepts valid input', () => {
    expect(validateTrip(valid)).toEqual({});
  });
  it('requires a destination of 2-60 characters (after trimming)', () => {
    expect(validateTrip({ ...valid, destination: '   ' }).destination).toBe('Destination is required');
    expect(validateTrip({ ...valid, destination: 'A' }).destination).toBe('Destination must be 2-60 characters');
    expect(validateTrip({ ...valid, destination: 'x'.repeat(61) }).destination).toBe('Destination must be 2-60 characters');
    expect(validateTrip({ ...valid, destination: 'Oslo' }).destination).toBeUndefined();
  });
  it('requires a start date that is not in the past', () => {
    expect(validateTrip({ ...valid, startDate: '' }).startDate).toBe('Start date is required');
    expect(validateTrip({ ...valid, startDate: '2001-01-01' }).startDate).toBe('Start date cannot be in the past');
  });
  it('requires whole-number nights 1..60 and travellers 1..9', () => {
    const nights = 'Nights must be a whole number between 1 and 60';
    for (const bad of ['', '0', '61', '2.5', 'abc']) expect(validateTrip({ ...valid, nights: bad }).nights, `nights=${bad}`).toBe(nights);
    for (const ok of ['1', '60']) expect(validateTrip({ ...valid, nights: ok }).nights).toBeUndefined();
    const travellers = 'Travellers must be a whole number between 1 and 9';
    for (const bad of ['', '0', '10', '1.5']) expect(validateTrip({ ...valid, travellers: bad }).travellers, `travellers=${bad}`).toBe(travellers);
    for (const ok of ['1', '9']) expect(validateTrip({ ...valid, travellers: ok }).travellers).toBeUndefined();
  });
});

async function fillForm(user: ReturnType<typeof userEvent.setup>, v: Partial<typeof valid> = {}) {
  const f = { ...valid, ...v };
  if (f.destination) await user.type(screen.getByLabelText('Destination'), f.destination);
  if (f.startDate) fireEvent.change(screen.getByLabelText('Start date'), { target: { value: f.startDate } });
  if (f.nights) await user.type(screen.getByLabelText('Nights'), f.nights);
  if (f.travellers) await user.type(screen.getByLabelText('Travellers'), f.travellers);
}
const submit = (user: ReturnType<typeof userEvent.setup>) => user.click(screen.getByRole('button', { name: /add trip/i }));

describe('TODO 2: create form', () => {
  it('shows client-side errors and does NOT call the API when input is invalid', async () => {
    const api = installFakeApi([LISBON]);
    renderApp();
    await screen.findByText('Lisbon: 5 nights');
    const user = userEvent.setup();
    await submit(user);
    expect(await screen.findByText('Destination is required')).toBeInTheDocument();
    expect(screen.getByText('Start date is required')).toBeInTheDocument();
    expect(screen.getByText('Nights must be a whole number between 1 and 60')).toBeInTheDocument();
    expect(screen.getByText('Travellers must be a whole number between 1 and 9')).toBeInTheDocument();
    expect(api.calls('POST')).toHaveLength(0);
  });

  it('POSTs the typed values (numbers as numbers), refreshes the list and clears the form', async () => {
    const api = installFakeApi([LISBON]);
    renderApp();
    await screen.findByText('Lisbon: 5 nights');
    const user = userEvent.setup();
    await fillForm(user);
    await submit(user);

    expect(await screen.findByText('Porto: 4 nights')).toBeInTheDocument();
    expect(api.calls('POST')).toHaveLength(1);
    expect(api.calls('POST')[0].body).toEqual({ destination: 'Porto', startDate: futureDate(), nights: 4, travellers: 2 });
    expect(screen.getByLabelText('Destination')).toHaveValue('');
    expect(screen.queryByText(/is required/i)).not.toBeInTheDocument();
  });

  it('displays the server 422 `errors` map next to the field and keeps what the user typed', async () => {
    const api = installFakeApi([LISBON]);
    api.postResponse = () =>
      problem(422, { title: 'Validation failed', errors: { destination: 'Destination is already booked for this start date' } });
    renderApp();
    await screen.findByText('Lisbon: 5 nights');
    const user = userEvent.setup();
    await fillForm(user);
    await submit(user);

    expect(await screen.findByText('Destination is already booked for this start date')).toBeInTheDocument();
    expect(screen.getByLabelText('Destination')).toHaveValue('Porto');
    expect(screen.getByLabelText('Destination')).toHaveAttribute('aria-invalid', 'true');
  });

  it('shows a general error for non-validation failures', async () => {
    const api = installFakeApi([]);
    api.postResponse = () => json(500, { title: 'Boom', detail: 'database down' }, 'application/problem+json');
    renderApp();
    await screen.findByText(/no trips found/i);
    const user = userEvent.setup();
    await fillForm(user);
    await submit(user);
    expect(await screen.findByText(/could not save trip: database down/i)).toBeInTheDocument();
  });
});

describe('TODO 3: optimistic delete with rollback', () => {
  it('removes the row immediately, while the server has not answered yet', async () => {
    const gate = deferred();
    const api = installFakeApi([LISBON, TOKYO]);
    api.deleteGate = gate.promise;
    renderApp();
    await userEvent.setup().click(await screen.findByRole('button', { name: 'Delete Lisbon' }));

    await waitFor(() => expect(screen.queryByText('Lisbon: 5 nights')).not.toBeInTheDocument(), { timeout: 1000 });
    expect(screen.getByText('Tokyo: 10 nights')).toBeInTheDocument();
    expect(api.calls('DELETE')).toHaveLength(1); // request is still pending (gate closed)

    gate.resolve();
    await waitFor(() => expect(api.trips.map((t) => t.id)).toEqual([2]));
    expect(screen.queryByText('Lisbon: 5 nights')).not.toBeInTheDocument();
  });

  it('rolls back and tells the user when the server refuses', async () => {
    const gate = deferred();
    const api = installFakeApi([LISBON, TOKYO]);
    api.deleteGate = gate.promise;
    api.deleteFails = true;
    renderApp();
    await userEvent.setup().click(await screen.findByRole('button', { name: 'Delete Lisbon' }));

    await waitFor(() => expect(screen.queryByText('Lisbon: 5 nights')).not.toBeInTheDocument(), { timeout: 1000 }); // optimistic
    gate.resolve();

    expect(await screen.findByText('Lisbon: 5 nights')).toBeInTheDocument();                                          // rolled back
    expect(await screen.findByText(/could not delete trip: delete refused/i)).toBeInTheDocument();
    expect(screen.getByText('Tokyo: 10 nights')).toBeInTheDocument();
  });
});
