import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { fetchActivityById } from '../api/client';

export default function ResultsPage() {
  const { id } = useParams();
  const location = useLocation();
  const [activity, setActivity] = useState(location.state?.activity || null);
  const [loading, setLoading] = useState(!location.state?.activity);
  const [error, setError] = useState('');

  useEffect(() => {
    if (activity && String(activity.id) === String(id)) {
      return;
    }
    setLoading(true);
    fetchActivityById(id)
      .then((data) => setActivity(data))
      .catch((err) => setError(err.message || 'Failed to load activity'))
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) {
    return (
      <div className="container">
        <div className="card">Loading activity analysis...</div>
      </div>
    );
  }

  if (error || !activity) {
    return (
      <div className="container">
        <div className="card">
          <div className="alert-error">{error || 'Activity not found'}</div>
          <Link to="/history" className="btn btn-secondary">
            Back to History
          </Link>
        </div>
      </div>
    );
  }

  const { prediction } = activity;

  return (
    <div className="container" style={{ display: 'grid', gap: '1.25rem' }}>
      <div className="card">
        <div className="row-between">
          <div>
            <span className="pill">Activity #{activity.id}</span>
            <h1 style={{ margin: '0.45rem 0 0.2rem' }}>{activity.title}</h1>
            <p className="muted" style={{ margin: 0 }}>
              {new Date(activity.activityDate).toLocaleString()} &bull; {activity.trackPointCount} trackpoints
              {activity.sourceFilename ? ` • ${activity.sourceFilename}` : ''}
            </p>
          </div>
          <div style={{ display: 'flex', gap: '0.5rem' }}>
            <Link to="/upload" className="btn btn-secondary">
              Upload Another
            </Link>
            <Link to="/history" className="btn btn-primary">
              All Activities
            </Link>
          </div>
        </div>

        <div className="grid-3" style={{ marginTop: '1.25rem' }}>
          <div className="stat-box">
            <div className="stat-label">Distance (Haversine)</div>
            <div className="stat-value">{activity.distanceKm.toFixed(2)} km</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">Duration</div>
            <div className="stat-value">{activity.durationFormatted}</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">Average Pace</div>
            <div className="stat-value">{activity.averagePaceFormatted}</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">Elevation Gain</div>
            <div className="stat-value">{activity.elevationGainMeters.toFixed(1)} m</div>
          </div>
        </div>
      </div>

      {prediction && (
        <>
          <div className="card">
            <div className="row-between" style={{ marginBottom: '0.75rem' }}>
              <h2 style={{ margin: 0, fontSize: '1.2rem' }}>Riegel Race-Time Predictions</h2>
              <span className="muted" style={{ fontSize: '0.85rem' }}>
                T2 = T1 &times; (D2 / D1)^{prediction.riegelExponent}
              </span>
            </div>
            <div className="grid-3">
              <div className="stat-box">
                <div className="stat-label">5K Prediction</div>
                <div className="stat-value">{prediction.predicted5kFormatted}</div>
              </div>
              <div className="stat-box">
                <div className="stat-label">10K Prediction</div>
                <div className="stat-value">{prediction.predicted10kFormatted}</div>
              </div>
              <div className="stat-box">
                <div className="stat-label">Half Marathon (21.1K)</div>
                <div className="stat-value">{prediction.predictedHalfMarathonFormatted}</div>
              </div>
            </div>
          </div>

          <div className="card">
            <h2 style={{ marginTop: 0, fontSize: '1.2rem' }}>Training Pace Zones</h2>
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
                {prediction.trainingPaceZones.map((zone) => (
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
        </>
      )}
    </div>
  );
}
