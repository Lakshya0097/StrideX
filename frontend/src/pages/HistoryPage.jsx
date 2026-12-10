import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { deleteActivityById, fetchActivities } from '../api/client';

export default function HistoryPage() {
  const [pageData, setPageData] = useState(null);
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState('activityDate,desc');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async (targetPage = page, targetSort = sort) => {
    setLoading(true);
    setError('');
    try {
      const data = await fetchActivities({ page: targetPage, size: 8, sort: targetSort });
      setPageData(data);
    } catch (err) {
      setError(err.message || 'Failed to load activities');
    } finally {
      setLoading(false);
    }
  }, [page, sort]);

  useEffect(() => {
    load(page, sort);
  }, [load, page, sort]);

  async function handleDelete(id) {
    try {
      await deleteActivityById(id);
      load(page, sort);
    } catch (err) {
      setError(err.message || 'Failed to delete activity');
    }
  }

  return (
    <div className="container">
      <div className="card">
        <div className="row-between" style={{ marginBottom: '1rem' }}>
          <div>
            <h1 style={{ margin: 0, fontSize: '1.5rem' }}>Activity History</h1>
            <p className="muted" style={{ margin: '0.25rem 0 0' }}>
              Paginated &amp; sortable log of uploaded GPX runs and Riegel race predictions.
            </p>
          </div>

          <div style={{ display: 'flex', gap: '0.75rem', alignItems: 'center' }}>
            <select
              aria-label="Sort activities"
              value={sort}
              onChange={(e) => {
                setPage(0);
                setSort(e.target.value);
              }}
              style={{ width: 'auto' }}
            >
              <option value="activityDate,desc">Date (Newest)</option>
              <option value="activityDate,asc">Date (Oldest)</option>
              <option value="distanceMeters,desc">Distance (Longest)</option>
              <option value="averagePaceSecondsPerKm,asc">Pace (Fastest)</option>
              <option value="elevationGainMeters,desc">Elevation Gain (Highest)</option>
            </select>
            <Link to="/upload" className="btn btn-primary">
              + Upload GPX
            </Link>
          </div>
        </div>

        {error && <div className="alert-error">{error}</div>}

        {loading ? (
          <p className="muted">Loading activities...</p>
        ) : !pageData || pageData.content.length === 0 ? (
          <div className="alert-info">
            No activities uploaded yet. <Link to="/upload">Upload your first GPX file</Link> to see predictions.
          </div>
        ) : (
          <>
            <table>
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Date</th>
                  <th>Distance</th>
                  <th>Duration</th>
                  <th>Avg Pace</th>
                  <th>5K Pred</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {pageData.content.map((act) => (
                  <tr key={act.id}>
                    <td>
                      <Link to={`/activities/${act.id}`} state={{ activity: act }} style={{ fontWeight: 600 }}>
                        {act.title}
                      </Link>
                    </td>
                    <td className="muted">{new Date(act.activityDate).toLocaleDateString()}</td>
                    <td>{act.distanceKm.toFixed(2)} km</td>
                    <td>{act.durationFormatted}</td>
                    <td>{act.averagePaceFormatted}</td>
                    <td>{act.prediction?.predicted5kFormatted || '—'}</td>
                    <td style={{ display: 'flex', gap: '0.4rem' }}>
                      <Link to={`/activities/${act.id}`} state={{ activity: act }} className="btn btn-secondary">
                        View
                      </Link>
                      <button
                        type="button"
                        className="btn btn-danger"
                        onClick={() => handleDelete(act.id)}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            <div className="row-between" style={{ marginTop: '1.25rem' }}>
              <span className="muted" style={{ fontSize: '0.88rem' }}>
                Page {pageData.page + 1} of {Math.max(1, pageData.totalPages)} ({pageData.totalElements} total)
              </span>
              <div style={{ display: 'flex', gap: '0.5rem' }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  disabled={pageData.first}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
                  Previous
                </button>
                <button
                  type="button"
                  className="btn btn-secondary"
                  disabled={pageData.last}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </button>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
