import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { extractApiError } from '../api/apiClient';
import { getAllOrdersAdmin, getMyOrders } from '../api/orderApi';
import ErrorAlert from '../components/ErrorAlert';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { formatDateTime, formatInr } from '../utils/formatters';

const ORDER_STATUSES = [
  'ALL',
  'PENDING_PAYMENT',
  'PARTIALLY_PAID',
  'CONFIRMED',
  'IN_PRODUCTION',
  'QUALITY_CHECK',
  'PACKED',
  'DISPATCHED',
  'DELIVERED',
  'CANCELLED',
];

export default function OrdersListPage({ session }) {
  const isAdmin = session.userRole === 'ADMIN';
  const [scope, setScope] = useState(isAdmin ? 'admin' : 'mine');
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [query, setQuery] = useState('');

  useEffect(() => {
    if (!isAdmin && scope === 'admin') {
      setScope('mine');
    }
  }, [isAdmin, scope]);

  const loadOrders = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = scope === 'admin' && isAdmin ? await getAllOrdersAdmin() : await getMyOrders();
      setOrders(data);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [scope, isAdmin, session.userId, session.userRole]);

  useEffect(() => {
    loadOrders();
  }, [loadOrders]);

  const filteredOrders = useMemo(() => {
    const q = query.trim().toLowerCase();
    return orders.filter((o) => {
      if (statusFilter !== 'ALL' && o.status !== statusFilter) return false;
      if (!q) return true;
      return (
        String(o.orderId).includes(q) ||
        (o.orderNumber || '').toLowerCase().includes(q) ||
        (o.userId || '').toLowerCase().includes(q)
      );
    });
  }, [orders, statusFilter, query]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Orders</h1>
          <p className="page-subtitle">
            Track B2C retail, B2B stock, and converted custom RFQ orders.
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
                All Customers (Admin)
              </button>
              <button
                type="button"
                className={`btn btn-sm ${scope === 'mine' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setScope('mine')}
              >
                My Orders
              </button>
            </div>
          )}
          <Link to="/" className="btn btn-primary btn-sm">
            + New Order
          </Link>
          <button type="button" className="btn btn-secondary btn-sm" onClick={loadOrders}>
            Refresh
          </button>
        </div>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} onRetry={loadOrders} />

      <div className="card">
        <div className="filter-bar">
          <input
            type="text"
            className="form-control"
            style={{ maxWidth: '250px' }}
            placeholder="Search order #, ID, or user..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          {ORDER_STATUSES.map((st) => (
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
          <LoadingSpinner message="Fetching orders..." />
        ) : filteredOrders.length === 0 ? (
          <p className="muted">No orders match the current filter.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order #</th>
                  <th>Customer</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Total</th>
                  <th>Paid / Balance</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredOrders.map((o) => (
                  <tr key={o.orderId}>
                    <td>
                      <Link to={`/orders/${o.orderId}`} className="mono" style={{ fontWeight: 600 }}>
                        {o.orderNumber}
                      </Link>
                      {o.rfqId && (
                        <div className="muted">
                          From <Link to={`/rfqs/${o.rfqId}`}>RFQ #{o.rfqId}</Link>
                        </div>
                      )}
                    </td>
                    <td className="mono">{o.userId}</td>
                    <td>
                      <StatusBadge status={o.orderType} />
                    </td>
                    <td>
                      <StatusBadge status={o.status} />
                    </td>
                    <td>
                      <strong>{formatInr(o.totalAmount)}</strong>
                    </td>
                    <td>
                      <div>Paid: {formatInr(o.advancePaid)}</div>
                      <div className="muted">Due: {formatInr(o.balanceDue)}</div>
                    </td>
                    <td className="muted">{formatDateTime(o.createdAt)}</td>
                    <td>
                      <Link to={`/orders/${o.orderId}`} className="btn btn-secondary btn-sm">
                        Manage &amp; Track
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
