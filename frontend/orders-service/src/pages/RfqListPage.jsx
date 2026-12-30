import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { extractApiError } from '../api/apiClient';
import { getAllRfqsAdmin, getMyRfqs } from '../api/rfqApi';
import ErrorAlert from '../components/ErrorAlert';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { formatDate, formatInr } from '../utils/formatters';

const RFQ_STATUSES = ['ALL', 'SUBMITTED', 'UNDER_REVIEW', 'QUOTED', 'ACCEPTED', 'REJECTED', 'EXPIRED'];

export default function RfqListPage({ session }) {
  const isAdmin = session.userRole === 'ADMIN';
  const [scope, setScope] = useState(isAdmin ? 'admin' : 'mine');
  const [rfqs, setRfqs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [query, setQuery] = useState('');

  useEffect(() => {
    if (!isAdmin && scope === 'admin') {
      setScope('mine');
    }
  }, [isAdmin, scope]);

  const loadRfqs = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = scope === 'admin' && isAdmin ? await getAllRfqsAdmin() : await getMyRfqs();
      setRfqs(data);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [scope, isAdmin, session.userId, session.userRole]);

  useEffect(() => {
    loadRfqs();
  }, [loadRfqs]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return rfqs.filter((r) => {
      if (statusFilter !== 'ALL' && r.status !== statusFilter) return false;
      if (!q) return true;
      return (
        String(r.rfqId).includes(q) ||
        (r.rfqNumber || '').toLowerCase().includes(q) ||
        (r.title || '').toLowerCase().includes(q) ||
        (r.garmentType || '').toLowerCase().includes(q) ||
        (r.userId || '').toLowerCase().includes(q)
      );
    });
  }, [rfqs, statusFilter, query]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Custom Orders (RFQ)</h1>
          <p className="page-subtitle">
            Submit custom garment specifications, issue quotes, and convert accepted quotes into B2B orders.
          </p>
        </div>
        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
          {isAdmin && (
            <div style={{ display: 'flex', gap: '0.35rem' }}>
              <button
                type="button"
                className={`btn btn-sm ${scope === 'admin' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setScope('admin')}
              >
                All RFQs (Admin)
              </button>
              <button
                type="button"
                className={`btn btn-sm ${scope === 'mine' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setScope('mine')}
              >
                My RFQs
              </button>
            </div>
          )}
          <Link to="/rfqs/new" className="btn btn-primary btn-sm">
            + Create RFQ
          </Link>
          <button type="button" className="btn btn-secondary btn-sm" onClick={loadRfqs}>
            Refresh
          </button>
        </div>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} onRetry={loadRfqs} />

      <div className="card">
        <div className="filter-bar">
          <input
            type="text"
            className="form-control"
            style={{ maxWidth: '250px' }}
            placeholder="Search RFQ #, title, garment..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          {RFQ_STATUSES.map((st) => (
            <button
              key={st}
              type="button"
              className={`pill ${statusFilter === st ? 'active' : ''}`}
              onClick={() => setStatusFilter(st)}
            >
              {st}
            </button>
          ))}
        </div>

        {loading ? (
          <LoadingSpinner message="Fetching RFQs..." />
        ) : filtered.length === 0 ? (
          <p className="muted">No RFQs match the current filter.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>RFQ #</th>
                  <th>Title / Garment</th>
                  <th>Customer</th>
                  <th>Qty</th>
                  <th>Quote Total</th>
                  <th>Status</th>
                  <th>Valid Until</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((r) => (
                  <tr key={r.rfqId}>
                    <td>
                      <Link to={`/rfqs/${r.rfqId}`} className="mono" style={{ fontWeight: 600 }}>
                        {r.rfqNumber}
                      </Link>
                      {r.convertedOrderId && (
                        <div className="muted">
                          Order <Link to={`/orders/${r.convertedOrderId}`}>#{r.convertedOrderId}</Link>
                        </div>
                      )}
                    </td>
                    <td>
                      <div style={{ fontWeight: 600 }}>{r.title}</div>
                      <div className="muted">
                        {r.garmentType} · {r.fabric}
                      </div>
                    </td>
                    <td className="mono">{r.userId}</td>
                    <td>{r.quantity}</td>
                    <td>{r.quotedTotalAmount ? formatInr(r.quotedTotalAmount) : 'Pending quote'}</td>
                    <td>
                      <StatusBadge status={r.status} />
                    </td>
                    <td className="muted">{formatDate(r.validUntil)}</td>
                    <td>
                      <Link to={`/rfqs/${r.rfqId}`} className="btn btn-secondary btn-sm">
                        View / Act
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
