import { render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it } from 'vitest';
import App from './App';

describe('ProtectedRoute', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('redirects unauthenticated users from protected routes to /login', async () => {
    window.history.pushState({}, '', '/profile');
    render(<App />);

    expect(await screen.findByText(/sign in to stridex/i)).toBeInTheDocument();
  });
});
