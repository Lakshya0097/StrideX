import { beforeEach, describe, expect, it, vi } from 'vitest';
import {
  fetchCurrentAthlete,
  fetchHistoricalPredictions,
  setStoredToken
} from './client';

describe('API client', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('attaches Bearer token from localStorage to authenticated requests', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      text: async () => JSON.stringify({ id: 1, email: 'runner@example.com' })
    });
    vi.stubGlobal('fetch', fetchMock);

    setStoredToken('sample-jwt-token');
    await fetchCurrentAthlete();
    await fetchHistoricalPredictions();

    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/athlete\/me$/);
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer sample-jwt-token');
    expect(fetchMock.mock.calls[1][0]).toMatch(/\/api\/v1\/athlete\/me\/predictions$/);
    expect(fetchMock.mock.calls[1][1].headers.Authorization).toBe('Bearer sample-jwt-token');
  });
});
