import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).+$/;

export default function LoginPage() {
  const { athlete, login, register } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (athlete) {
    return <Navigate to="/upload" replace />;
  }

  function validateForm() {
    if (!email.trim() || !email.includes('@')) {
      return 'Please enter a valid email address';
    }
    if (mode === 'register') {
      if (name.trim().length < 2) {
        return 'Athlete name must be at least 2 characters';
      }
      if (password.length < 8 || !PASSWORD_PATTERN.test(password)) {
        return 'Password must be at least 8 characters and include uppercase, lowercase, and a digit';
      }
    } else if (!password) {
      return 'Password is required';
    }
    return '';
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const validationError = validateForm();
    if (validationError) {
      setError(validationError);
      return;
    }

    setError('');
    setSubmitting(true);
    try {
      if (mode === 'register') {
        await register({ name, email, password });
      } else {
        await login({ email, password });
      }
      navigate('/upload');
    } catch (err) {
      setError(err.message || 'Authentication failed');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="container">
      <div className="auth-shell">
        <section className="auth-intro">
          <h1 className="hero-title">
            Turn your runs into <span style={{ color: 'var(--accent)' }}>race predictions</span>
          </h1>
          <p className="muted" style={{ fontSize: '1rem', lineHeight: 1.6, marginBottom: '1.35rem' }}>
            Upload a GPX file from your watch or phone and see your distance, pace, elevation and route. StrideX also estimates what you could run for a 5K, 10K or half marathon.
          </p>

          <ul className="auth-feature-list">
            <li>Distance and pace</li>
            <li>Elevation and route map</li>
            <li>Race time predictions</li>
          </ul>
        </section>

        <section className="card auth-card">
          <h2 style={{ margin: '0 0 0.45rem', fontSize: '1.5rem' }}>
            {mode === 'login' ? 'Sign in to StrideX' : 'Create Athlete Account'}
          </h2>
          <p className="muted" style={{ marginTop: 0, marginBottom: '1.25rem', fontSize: '0.92rem' }}>
            {mode === 'login'
              ? 'Sign in to see your runs and predictions.'
              : 'Create an account to save your runs and predictions.'}
          </p>

          {error && (
            <div className="alert-error" role="alert">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate>
            {mode === 'register' && (
              <div className="form-group">
                <label htmlFor="name">Athlete Name</label>
                <input
                  id="name"
                  type="text"
                  required
                  minLength={2}
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Lakshya Kumrawat"
                />
              </div>
            )}

            <div className="form-group">
              <label htmlFor="email">Email</label>
              <input
                id="email"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
              />
            </div>

            <div className="form-group">
              <label htmlFor="password">Password</label>
              <input
                id="password"
                type="password"
                required
                minLength={mode === 'register' ? 8 : 1}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder={mode === 'register' ? 'Min 8 chars, upper/lower/digit' : 'Enter your password'}
              />
            </div>

            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>
              {submitting ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Account'}
            </button>
          </form>

          <hr className="divider" />

          <button
            type="button"
            className="btn btn-secondary"
            style={{ width: '100%' }}
            onClick={() => {
              setMode(mode === 'login' ? 'register' : 'login');
              setError('');
            }}
          >
            {mode === 'login' ? 'Need an account? Register' : 'Already registered? Sign In'}
          </button>
        </section>
      </div>
    </div>
  );
}
