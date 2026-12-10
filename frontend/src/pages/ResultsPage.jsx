import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import 'leaflet/dist/leaflet.css';
import { CircleMarker, MapContainer, Polyline, TileLayer, useMap } from 'react-leaflet';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';
import { fetchActivityById } from '../api/client';
import { IconClock, IconMountain, IconRoute, IconTrend } from '../components/Icons';

function FitRouteBounds({ positions }) {
  const map = useMap();
  useEffect(() => {
    if (positions.length >= 2) {
      map.fitBounds(positions, { padding: [24, 24] });
    }
  }, [map, positions]);
  return null;
}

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
  }, [id, activity]);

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
  const routePoints = activity.routePoints || [];
  const positions = routePoints.map((p) => [p.latitude, p.longitude]);
  const elevationData = routePoints
    .filter((p) => p.elevationMeters !== null && p.elevationMeters !== undefined)
    .map((p) => ({
      distanceKm: Number((p.cumulativeDistanceMeters / 1000).toFixed(2)),
      elevationMeters: p.elevationMeters
    }));

  return (
    <div className="container page-stack">
      <section className="card">
        <div className="row-between">
          <div>
            <div className="eyebrow">
              <IconRoute size={14} />
              Activity Analysis &bull; #{activity.id}
            </div>
            <h1 className="page-title">{activity.title}</h1>
            <p className="muted" style={{ margin: 0, fontSize: '0.92rem' }}>
              {new Date(activity.activityDate).toLocaleString()} &bull; {activity.trackPointCount} trackpoints
              {activity.sourceFilename ? ` • ${activity.sourceFilename}` : ''}
            </p>
          </div>
          <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            <Link to="/profile" className="btn btn-secondary">
              <IconTrend size={15} />
              History Predictions
            </Link>
            <Link to="/upload" className="btn btn-secondary">
              Upload Another
            </Link>
            <Link to="/history" className="btn btn-primary">
              All Activities
            </Link>
          </div>
        </div>

        <div className="grid-4" style={{ marginTop: '1.35rem' }}>
          <div className="stat-box stat-box-featured">
            <div className="stat-label">
              <IconRoute size={13} />
              Distance (Haversine)
            </div>
            <div className="stat-value stat-value-accent">{activity.distanceKm.toFixed(2)} km</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">
              <IconClock size={13} />
              Duration
            </div>
            <div className="stat-value">{activity.durationFormatted}</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">
              <IconTrend size={13} />
              Average Pace
            </div>
            <div className="stat-value">{activity.averagePaceFormatted}</div>
          </div>
          <div className="stat-box">
            <div className="stat-label">
              <IconMountain size={13} />
              Elevation Gain
            </div>
            <div className="stat-value" style={{ color: 'var(--success-text)' }}>
              +{activity.elevationGainMeters.toFixed(1)} m
            </div>
          </div>
        </div>
      </section>

      {positions.length >= 2 && (
        <section className="card">
          <div className="row-between" style={{ marginBottom: '0.85rem' }}>
            <h2 className="section-title">Running Route Map</h2>
            <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center', flexWrap: 'wrap' }}>
              <span className="pill pill-success">Start</span>
              <span className="pill pill-neutral">Finish</span>
              <span className="muted" style={{ fontSize: '0.84rem' }}>
                {positions.length} sampled points
              </span>
            </div>
          </div>
          <div className="map-container">
            <MapContainer
              center={positions[0]}
              zoom={13}
              style={{ height: '100%', width: '100%' }}
              scrollWheelZoom={false}
            >
              <TileLayer
                attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
                url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
              />
              <Polyline positions={positions} pathOptions={{ color: '#BF392B', weight: 4, opacity: 0.92 }} />
              <CircleMarker
                center={positions[0]}
                radius={7}
                pathOptions={{ color: '#FBF7F1', weight: 2, fillColor: '#4FA879', fillOpacity: 1 }}
              />
              <CircleMarker
                center={positions[positions.length - 1]}
                radius={7}
                pathOptions={{ color: '#FBF7F1', weight: 2, fillColor: '#211D1A', fillOpacity: 1 }}
              />
              <FitRouteBounds positions={positions} />
            </MapContainer>
          </div>
        </section>
      )}

      {elevationData.length >= 2 && (
        <section className="card">
          <div className="row-between" style={{ marginBottom: '0.85rem' }}>
            <h2 className="section-title">Elevation Profile</h2>
            <span className="pill pill-success">+{activity.elevationGainMeters.toFixed(1)} m gain</span>
          </div>
          <div style={{ width: '100%', height: 250 }}>
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={elevationData} margin={{ top: 10, right: 20, left: 5, bottom: 5 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#D8CFC2" />
                <XAxis
                  dataKey="distanceKm"
                  stroke="#746B61"
                  fontSize={12}
                  tickFormatter={(v) => `${v} km`}
                />
                <YAxis
                  stroke="#746B61"
                  fontSize={12}
                  domain={['auto', 'auto']}
                  tickFormatter={(v) => `${v} m`}
                />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#FBF7F1',
                    border: '1px solid #D8CFC2',
                    borderRadius: '8px',
                    color: '#211D1A'
                  }}
                  formatter={(value) => [`${value} m`, 'Elevation']}
                  labelFormatter={(label) => `Distance: ${label} km`}
                />
                <Area
                  type="monotone"
                  dataKey="elevationMeters"
                  stroke="#BF392B"
                  fill="rgba(191, 57, 43, 0.14)"
                  strokeWidth={2.25}
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </section>
      )}

      {prediction && (
        <>
          <section className="card">
            <div className="row-between" style={{ marginBottom: '0.9rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', flexWrap: 'wrap' }}>
                <h2 className="section-title">Riegel Race-Time Predictions</h2>
                <span className="pill pill-neutral">{prediction.basisLabel || 'this run'}</span>
              </div>
              <span className="muted" style={{ fontSize: '0.84rem' }}>
                T2 = T1 &times; (D2 / D1)^{prediction.riegelExponent}
              </span>
            </div>
            <div className="grid-3">
              <div className="stat-box stat-box-featured">
                <div className="stat-label">5K Prediction</div>
                <div className="stat-value stat-value-accent">{prediction.predicted5kFormatted}</div>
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
          </section>

          <section className="card">
            <h2 className="section-title" style={{ marginBottom: '0.6rem' }}>
              Training Pace Zones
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
                  {prediction.trainingPaceZones.map((zone) => (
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
        </>
      )}
    </div>
  );
}
