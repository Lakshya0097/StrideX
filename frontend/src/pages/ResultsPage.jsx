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
          <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            <Link to="/profile" className="btn btn-secondary">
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

      {positions.length >= 2 && (
        <div className="card">
          <div className="row-between" style={{ marginBottom: '0.75rem' }}>
            <h2 style={{ margin: 0, fontSize: '1.2rem' }}>Route Map</h2>
            <span className="muted" style={{ fontSize: '0.85rem' }}>
              {positions.length} sampled GPS points
            </span>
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
              <Polyline positions={positions} pathOptions={{ color: '#38bdf8', weight: 4 }} />
              <CircleMarker
                center={positions[0]}
                radius={6}
                pathOptions={{ color: '#34d399', fillColor: '#34d399', fillOpacity: 1 }}
              />
              <CircleMarker
                center={positions[positions.length - 1]}
                radius={6}
                pathOptions={{ color: '#f87171', fillColor: '#f87171', fillOpacity: 1 }}
              />
              <FitRouteBounds positions={positions} />
            </MapContainer>
          </div>
        </div>
      )}

      {elevationData.length >= 2 && (
        <div className="card">
          <h2 style={{ marginTop: 0, fontSize: '1.2rem' }}>Elevation Profile</h2>
          <div style={{ width: '100%', height: 240 }}>
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={elevationData} margin={{ top: 10, right: 20, left: 5, bottom: 5 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#25324d" />
                <XAxis
                  dataKey="distanceKm"
                  stroke="#94a3b8"
                  fontSize={12}
                  tickFormatter={(v) => `${v} km`}
                />
                <YAxis
                  stroke="#94a3b8"
                  fontSize={12}
                  domain={['auto', 'auto']}
                  tickFormatter={(v) => `${v} m`}
                />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#121a2b',
                    border: '1px solid #25324d',
                    borderRadius: '8px',
                    color: '#eef2ff'
                  }}
                  formatter={(value) => [`${value} m`, 'Elevation']}
                  labelFormatter={(label) => `Distance: ${label} km`}
                />
                <Area
                  type="monotone"
                  dataKey="elevationMeters"
                  stroke="#34d399"
                  fill="rgba(52, 211, 153, 0.2)"
                  strokeWidth={2}
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      {prediction && (
        <>
          <div className="card">
            <div className="row-between" style={{ marginBottom: '0.75rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', flexWrap: 'wrap' }}>
                <h2 style={{ margin: 0, fontSize: '1.2rem' }}>Riegel Race-Time Predictions</h2>
                <span className="pill">{prediction.basisLabel || 'this run'}</span>
              </div>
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
