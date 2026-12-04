// BASELINE tests: these must be green on the starter (`npm test`).
import { act, renderHook, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { useDebounced } from '../src/useDebounced';
import { installFakeApi, LISBON, renderApp, TOKYO } from './helpers';

describe('trip list', () => {
  it('shows the empty state when there are no trips', async () => {
    installFakeApi([]);
    renderApp();
    expect(await screen.findByText(/no trips found/i)).toBeInTheDocument();
    expect(screen.queryByRole('listitem')).not.toBeInTheDocument();
  });

  it('shows a loading indicator, then the trips', async () => {
    installFakeApi([LISBON, TOKYO]);
    renderApp();
    expect(screen.getByText(/loading/i)).toBeInTheDocument();
    expect(await screen.findByText('Lisbon: 5 nights')).toBeInTheDocument();
    expect(screen.getByText('Tokyo: 10 nights')).toBeInTheDocument();
    expect(screen.queryByText(/loading/i)).not.toBeInTheDocument();
  });

  it('shows an alert when the API fails', async () => {
    installFakeApi([LISBON]).listFails = true;
    renderApp();
    expect(await screen.findByRole('alert')).toHaveTextContent(/could not load trips/i);
  });
});

describe('search', () => {
  it('debounces: typing "Rome" quickly sends ONE filtered request, not one per keystroke', async () => {
    const api = installFakeApi([LISBON, { ...TOKYO, id: 3, destination: 'Rome' }]);
    renderApp();
    await screen.findByText('Lisbon: 5 nights');

    await userEvent.setup().type(screen.getByLabelText(/search/i), 'Rome');
    await waitFor(() => expect(screen.queryByText('Lisbon: 5 nights')).not.toBeInTheDocument(), { timeout: 3000 });
    expect(screen.getByText('Rome: 10 nights')).toBeInTheDocument();

    const searches = api.calls('GET').map((r) => new URLSearchParams(r.search).get('destination'));
    expect(searches).toEqual(['', 'Rome']); // initial load + one debounced search; no 'R', 'Ro', 'Rom'
  });
});

describe('delete (plain, waits for the server)', () => {
  it('removes the trip once the server confirms', async () => {
    const api = installFakeApi([LISBON, TOKYO]);
    renderApp();
    await userEvent.setup().click(await screen.findByRole('button', { name: 'Delete Lisbon' }));
    await waitFor(() => expect(screen.queryByText('Lisbon: 5 nights')).not.toBeInTheDocument());
    expect(within(screen.getByRole('list')).getAllByRole('listitem')).toHaveLength(1);
    expect(api.calls('DELETE')).toHaveLength(1);
  });
});

describe('useDebounced', () => {
  it('only publishes the latest value after the quiet period', () => {
    vi.useFakeTimers();
    const { result, rerender } = renderHook(({ v }) => useDebounced(v, 300), { initialProps: { v: 'a' } });
    rerender({ v: 'ab' });
    act(() => { vi.advanceTimersByTime(200); });
    rerender({ v: 'abc' });
    act(() => { vi.advanceTimersByTime(299); });
    expect(result.current).toBe('a');
    act(() => { vi.advanceTimersByTime(1); });
    expect(result.current).toBe('abc');
  });
});
