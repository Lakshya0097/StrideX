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
import { IconTrend, IconUpload } from '../components/Icons';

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
          <div className="eyebrow">
            <IconTrend size={14} />
            Fitness &amp; Predictions
          </div>
          <h1 className="page-title" style={{ marginTop: 0 }}>
            Performance Profile
          </h1>
          <div className="alert-info">
            Upload at least one run (at least 1.0 km and 5 minutes) to unlock history-based race predictions and your fitness trend.
          </div>
          <Link to="/upload" className="btn btn-primary">
            <IconUpload size={16} />
            Upload GPX Run
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="container page-stack">
      <section className="card">
        <div className="row-between" style={{ marginBottom: '1rem' }}>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', flexWrap: 'wrap' }}>
              <span className="pill">{predictions.basisLabel}</span>
              <span className="pill pill-neutral">
                {predictions.activitiesConsidered} of {predictions.historyWindowSize} recent runs
              </span>
            </div>
            <h1 className="page-title">Historical Race Predictions</h1>
            <p className="muted" style={{ margin: 0, fontSize: '0.92rem' }}>
              Fastest equivalent effort basis:{' '}
              <Link to={`/activities/${predictions.basisActivityId}`} style={{ fontWeight: 600 }}>
                {predictions.basisActivityTitle}
              </Link>{' '}
              ({new Date(predictions.basisActivityDate).toLocaleDateString()})
            </p>
          </div>
          <Link to="/upload" className="btn btn-secondary">
            <IconUpload size={15} />
            Upload Run
          </Link>
        </div>

        <div className="grid-3">
          <div className="stat-box stat-box-featured">
            <div className="stat-label">5K Prediction</div>
            <div className="stat-value stat-value-accent">{predictions.predicted5kFormatted}</div>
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
      </section>

      <section className="card">
        <div className="row-between" style={{ marginBottom: '0.9rem' }}>
          <h2 className="section-title">Fitness Progression (Equivalent 5K Trend)</h2>
          <span className="pill pill-success">Lower time = faster fitness</span>
        </div>

        {trend.length === 0 ? (
          <p className="muted">No trend data available yet.</p>
        ) : (
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={trend} margin={{ top: 10, right: 20, left: 10, bottom: 5 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#D8CFC2" />
                <XAxis dataKey="dateLabel" stroke="#746B61" fontSize={12} />
                <YAxis
                  stroke="#746B61"
                  fontSize={12}
                  tickFormatter={formatSeconds}
                  domain={['auto', 'auto']}
                />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#FBF7F1',
                    border: '1px solid #D8CFC2',
                    borderRadius: '8px',
                    color: '#211D1A'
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
                  stroke="#BF392B"
                  strokeWidth={2.5}
                  dot={{ r: 4, fill: '#BF392B', stroke: '#FBF7F1', strokeWidth: 1.5 }}
                  activeDot={{ r: 6, fill: '#BF392B' }}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        )}
      </section>

      <section className="card">
        <h2 className="section-title" style={{ marginBottom: '0.6rem' }}>
          Personalized Training Pace Zones
        </h2>
        <div className="table-wrap">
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
                  <td style={{ fontWeight: 600 }}>{zone.name}</td>
                  <td className="mono-num" style={{ fontWeight: 700, color: 'var(--accent)' }}>
                    {zone.paceFormatted}
                  </td>
                  <td className="muted">{zone.description}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
