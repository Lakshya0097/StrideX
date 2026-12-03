import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { uploadGpxActivity } from '../api/client';

const SAMPLE_GPX = `<?xml version="1.0" encoding="UTF-8"?>
<gpx version="1.1" creator="StrideX Sample" xmlns="http://www.topografix.com/GPX/1/1">
  <trk>
    <name>Cubbon Park Morning 5K</name>
    <trkseg>
      <trkpt lat="12.9716" lon="77.5946"><ele>902.0</ele><time>2026-06-02T06:00:00Z</time></trkpt>
      <trkpt lat="12.9806" lon="77.5946"><ele>908.5</ele><time>2026-06-02T06:05:00Z</time></trkpt>
      <trkpt lat="12.9896" lon="77.5946"><ele>914.0</ele><time>2026-06-02T06:10:00Z</time></trkpt>
      <trkpt lat="12.9986" lon="77.5946"><ele>910.0</ele><time>2026-06-02T06:15:00Z</time></trkpt>
      <trkpt lat="13.0076" lon="77.5946"><ele>919.5</ele><time>2026-06-02T06:20:00Z</time></trkpt>
      <trkpt lat="13.0166" lon="77.5946"><ele>925.0</ele><time>2026-06-02T06:25:00Z</time></trkpt>
    </trkseg>
  </trk>
</gpx>`;

export default function UploadPage() {
  const navigate = useNavigate();
  const [title, setTitle] = useState('');
  const [file, setFile] = useState(null);
  const [error, setError] = useState('');
  const [uploading, setUploading] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    if (!file) {
      setError('Please select a .gpx file to upload.');
      return;
    }

    setError('');
    setUploading(true);
    try {
      const activity = await uploadGpxActivity(file, title);
      navigate(`/activities/${activity.id}`, { state: { activity } });
    } catch (err) {
      setError(err.message || 'Upload failed');
    } finally {
      setUploading(false);
    }
  }

  function handleDownloadSample() {
    const blob = new Blob([SAMPLE_GPX], { type: 'application/gpx+xml' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'sample-5k-run.gpx';
    link.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="container">
      <div className="card" style={{ maxWidth: 680, margin: '0 auto' }}>
        <div className="row-between" style={{ marginBottom: '0.75rem' }}>
          <h1 style={{ margin: 0, fontSize: '1.5rem' }}>Upload GPX Activity</h1>
          <button type="button" className="btn btn-secondary" onClick={handleDownloadSample}>
            Download Sample GPX
          </button>
        </div>

        <p className="muted" style={{ marginTop: 0, marginBottom: '1.25rem' }}>
          We parse GPS trackpoints (<code>lat</code>, <code>lon</code>, <code>ele</code>, <code>time</code>), compute Haversine distance, average pace, and elevation gain, and persist Riegel race predictions &amp; training pace zones in one transaction.
        </p>

        {error && <div className="alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="title">Activity Title (optional)</label>
            <input
              id="title"
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Defaults to GPX track name or filename"
            />
          </div>

          <div className="form-group">
            <label htmlFor="gpx-file">GPX File (.gpx, max 5 MB)</label>
            <input
              id="gpx-file"
              type="file"
              accept=".gpx,application/gpx+xml,application/xml,text/xml"
              onChange={(e) => setFile(e.target.files?.[0] || null)}
            />
          </div>

          <button type="submit" className="btn btn-primary" disabled={uploading}>
            {uploading ? 'Analyzing GPX...' : 'Upload & Predict Race Times'}
          </button>
        </form>
      </div>
    </div>
  );
}
