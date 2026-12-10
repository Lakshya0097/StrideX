import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';
import { fetchHistoricalPredictions, fetchPerformanceTrend } from '../api/client';

function formatSeconds(totalSeconds) {
  if (!Number.isFinite(totalSeconds) || totalSeconds <= 0) {
    return '00:00';
  }
  const mins = Math.floor(totalSeconds / 60);
  const secs = Math.round(totalSeconds % 60);
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export default function ProfilePage() {
  const [predictions, setPredictions] = useState(null);
  const [trend, setTrend] = useState([]);
  const [loading, setLoading] = useState(true);
  const [empty, setEmpty] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    async function loadProfileInsights() {
      setLoading(true);
      setError('');
      setEmpty(false);
      try {
        const [predData, trendData] = await Promise.all([
          fetchHistoricalPredictions(),
          fetchPerformanceTrend()
        ]);
        if (!active) return;
        setPredictions(predData);
        setTrend(
          (trendData || []).map((pt) => ({
            ...pt,
            dateLabel: new Date(pt.activityDate).toLocaleDateString()
          }))
        );
      } catch (err) {
        if (!active) return;
        if (err.status === 404) {
          setEmpty(true);
        } else {
          setError(err.message || 'Failed to load historical performance profile');
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadProfileInsights();
    return () => {
      active = false;
    };
  }, []);

  if (loading) {
    return (
      <div className="container">
        <div className="card">Loading performance insights...</div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="container">
        <div className="card">
          <div className="alert-error">{error}</div>
        </div>
      </div>
    );
  }

  if (empty || !predictions) {
    return (
      <div className="container">
        <div className="card">
          <h1 style={{ marginTop: 0, fontSize: '1.5rem' }}>Performance Profile</h1>
          <div className="alert-info">
            Upload at least one run (at least 1.0 km and 5 minutes) to unlock history-based race predictions and your fitness trend.
          </div>
          <Link to="/upload" className="btn btn-primary">
            Upload GPX Run
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="container" style={{ display: 'grid', gap: '1.25rem' }}>
      <div className="card">
        <div className="row-between" style={{ marginBottom: '0.75rem' }}>
          <div>
            <span className="pill">{predictions.basisLabel}</span>
            <h1 style={{ margin: '0.45rem 0 0.25rem', fontSize: '1.5rem' }}>
              Historical Race Predictions
            </h1>
            <p className="muted" style={{ margin: 0 }}>
              Best equivalent effort across your last {predictions.activitiesConsidered} qualifying run
              {predictions.activitiesConsidered === 1 ? '' : 's'} (window: {predictions.historyWindowSize}) &bull; Basis:{' '}
              <Link to={`/activities/${predictions.basisActivityId}`}>
                {predictions.basisActivityTitle}
              </Link>{' '}
              ({new Date(predictions.basisActivityDate).toLocaleDateString()})
            </p>
          </div>
          <Link to="/upload" className="btn btn-secondary">
            + Upload Run
          </Link>
        </div>

        <div className="grid-3">
          <div className="stat-box">
            <div className="stat-label">5K Prediction</div>
            <div className="stat-value">{predictions.predicted5kFormatted}</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">10K Prediction</div>
            <div className="stat-value">{predictions.predicted10kFormatted}</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">Half Marathon (21.1K)</div>
            <div className="stat-value">{predictions.predictedHalfMarathonFormatted}</div>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="row-between" style={{ marginBottom: '0.75rem' }}>
          <h2 style={{ margin: 0, fontSize: '1.2rem' }}>Equivalent 5K Trend</h2>
          <span className="muted" style={{ fontSize: '0.85rem' }}>
            Lower time = faster fitness
          </span>
        </div>

        {trend.length === 0 ? (
          <p className="muted">No trend data available yet.</p>
        ) : (
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={trend} margin={{ top: 10, right: 20, left: 10, bottom: 5 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#25324d" />
                <XAxis dataKey="dateLabel" stroke="#94a3b8" fontSize={12} />
                <YAxis
                  stroke="#94a3b8"
                  fontSize={12}
                  tickFormatter={formatSeconds}
                  domain={['auto', 'auto']}
                />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#121a2b',
                    border: '1px solid #25324d',
                    borderRadius: '8px',
                    color: '#eef2ff'
                  }}
                  formatter={(value) => [formatSeconds(value), 'Equivalent 5K']}
                  labelFormatter={(label, payload) =>
                    payload?.[0]?.payload?.title
                      ? `${payload[0].payload.title} (${label})`
                      : label
                  }
                />
                <Line
                  type="monotone"
                  dataKey="equivalent5kSeconds"
                  stroke="#38bdf8"
                  strokeWidth={2.5}
                  dot={{ r: 4, fill: '#38bdf8' }}
                  activeDot={{ r: 6 }}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>

      <div className="card">
        <h2 style={{ marginTop: 0, fontSize: '1.2rem' }}>Personalized Training Pace Zones</h2>
        <table>
          <thead>
            <tr>
              <th>Zone</th>
              <th>Name</th>
              <th>Target Pace</th>
              <th>Purpose</th>
            </tr>
          </thead>
          <tbody>
            {predictions.trainingPaceZones.map((zone) => (
              <tr key={zone.zone}>
                <td>
                  <span className="pill">{zone.zone}</span>
                </td>
                <td>{zone.name}</td>
                <td style={{ fontWeight: 700 }}>{zone.paceFormatted}</td>
                <td className="muted">{zone.description}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
