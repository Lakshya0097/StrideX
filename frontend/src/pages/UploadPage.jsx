import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { uploadGpxActivity } from '../api/client';
import { IconDownload, IconUpload } from '../components/Icons';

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
      <div className="card" style={{ maxWidth: 720, margin: '0 auto' }}>
        <div className="row-between" style={{ marginBottom: '0.5rem' }}>
          <div>
            <div className="eyebrow">
              <IconUpload size={14} />
              GPX Analysis
            </div>
            <h1 className="page-title" style={{ marginTop: 0 }}>
              Upload Activity
            </h1>
          </div>
          <button type="button" className="btn btn-secondary" onClick={handleDownloadSample}>
            <IconDownload size={15} />
            Download Sample GPX
          </button>
        </div>

        <p className="muted" style={{ marginTop: 0, marginBottom: '1.5rem' }}>
          Upload your running activity in GPX format to compute Haversine distance, elevation profile, route map, and Riegel race predictions.
        </p>

        {error && (
          <div className="alert-error" role="alert">
            {error}
          </div>
        )}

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
            <div className="dropzone">
              <IconUpload size={22} />
              <span style={{ fontWeight: 600, color: 'var(--text)' }}>
                {file ? file.name : 'Choose a .gpx track file'}
              </span>
              <span className="muted" style={{ fontSize: '0.82rem' }}>
                Requires at least 2 trackpoints with timestamps
              </span>
              <input
                id="gpx-file"
                type="file"
                accept=".gpx,application/gpx+xml,application/xml,text/xml"
                onChange={(e) => setFile(e.target.files?.[0] || null)}
              />
            </div>
          </div>

          <button type="submit" className="btn btn-primary" disabled={uploading}>
            <IconUpload size={16} />
            {uploading ? 'Analyzing GPX...' : 'Upload & Predict Race Times'}
          </button>
        </form>
      </div>
    </div>
  );
}
