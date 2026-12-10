import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import * as client from '../api/client';
import HistoryPage from './HistoryPage';

vi.mock('../api/client', async () => {
  const actual = await vi.importActual('../api/client');
  return {
    ...actual,
    fetchActivities: vi.fn(),
    deleteActivityById: vi.fn()
  };
});

describe('HistoryPage delete confirmation', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    client.fetchActivities.mockResolvedValue({
      content: [
        {
          id: 42,
          title: 'Cubbon Park 5K',
          activityDate: '2026-06-02T06:00:00Z',
          distanceKm: 5.01,
          durationFormatted: '25:00',
          averagePaceFormatted: '5:00 /km',
          prediction: { predicted5kFormatted: '24:55' }
        }
      ],
      page: 0,
      size: 8,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true
    });
    client.deleteActivityById.mockResolvedValue(null);
  });

  it('requires confirmation before deleting an activity', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <HistoryPage />
      </MemoryRouter>
    );

    const rowDeleteBtn = await screen.findByRole('button', { name: /^delete$/i });
    await user.click(rowDeleteBtn);

    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveTextContent('Cubbon Park 5K');
    expect(client.deleteActivityById).not.toHaveBeenCalled();

    await user.click(screen.getByRole('button', { name: /cancel/i }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(client.deleteActivityById).not.toHaveBeenCalled();

    await user.click(screen.getByRole('button', { name: /^delete$/i }));
    await user.click(screen.getByRole('button', { name: /delete activity/i }));

    await waitFor(() => {
      expect(client.deleteActivityById).toHaveBeenCalledWith(42);
    });
  });
});
