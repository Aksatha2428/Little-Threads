import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { extractApiError } from '../api/apiClient';
import {
  advanceOrderTracking,
  cancelOrder,
  confirmOrderPayment,
  getOrderById,
  getOrderTracking,
} from '../api/orderApi';
import ErrorAlert from '../components/ErrorAlert';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { formatDateTime, formatInr } from '../utils/formatters';

const TRACKABLE_STAGES = [
  'IN_PRODUCTION',
  'QUALITY_CHECK',
  'PACKED',
  'DISPATCHED',
  'DELIVERED',
];

export default function OrderDetailPage({ session }) {
  const { orderId } = useParams();
  const [order, setOrder] = useState(null);
  const [tracking, setTracking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState('');
  const [busyAction, setBusyAction] = useState(false);

  const [paymentAmount, setPaymentAmount] = useState('');
  const [paymentReference, setPaymentReference] = useState('');

  const [stage, setStage] = useState('IN_PRODUCTION');
  const [location, setLocation] = useState('');
  const [trackingNumber, setTrackingNumber] = useState('');
  const [remarks, setRemarks] = useState('');

  const loadOrderData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [orderData, trackingData] = await Promise.all([
        getOrderById(orderId),
        getOrderTracking(orderId),
      ]);
      setOrder(orderData);
      setTracking(trackingData);
      setPaymentAmount(orderData.balanceDue != null ? String(orderData.balanceDue) : '');
      const nextStageIdx = TRACKABLE_STAGES.indexOf(orderData.status) + 1;
      if (nextStageIdx > 0 && nextStageIdx < TRACKABLE_STAGES.length) {
        setStage(TRACKABLE_STAGES[nextStageIdx]);
      } else {
        setStage('IN_PRODUCTION');
      }
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [orderId, session.userId, session.userRole]);

  useEffect(() => {
    loadOrderData();
  }, [loadOrderData]);

  const handleCancel = async () => {
    setBusyAction(true);
    setError(null);
    setNotice('');
    try {
      await cancelOrder(orderId);
      setNotice('Order cancelled and any reserved inventory released.');
      await loadOrderData();
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setBusyAction(false);
    }
  };

  const handleConfirmPayment = async (e) => {
    e.preventDefault();
    setBusyAction(true);
    setError(null);
    setNotice('');
    try {
      await confirmOrderPayment(orderId, {
        amount: Number(paymentAmount),
        paymentReference: paymentReference.trim() || undefined,
      });
      setPaymentReference('');
      setNotice('Payment recorded and order status updated.');
      await loadOrderData();
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setBusyAction(false);
    }
  };

  const handleAdvanceTracking = async (e) => {
    e.preventDefault();
    setBusyAction(true);
    setError(null);
    setNotice('');
    try {
      await advanceOrderTracking(orderId, {
        stage,
        location: location.trim() || undefined,
        trackingNumber: trackingNumber.trim() || undefined,
        remarks: remarks.trim(),
      });
      setLocation('');
      setTrackingNumber('');
      setRemarks('');
      setNotice(`Order tracking updated to ${stage}.`);
      await loadOrderData();
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setBusyAction(false);
    }
  };

  if (loading) {
    return <LoadingSpinner message={`Loading order #${orderId}...`} />;
  }

  const canPay = order && order.status !== 'CANCELLED' && Number(order.balanceDue) > 0;
  const canCancel = order && order.status === 'PENDING_PAYMENT';
  const isAdmin = session.userRole === 'ADMIN';
  const canAdvanceTracking =
    isAdmin && order && order.status !== 'CANCELLED' && order.status !== 'DELIVERED';

  const timelineStages = tracking?.stagesTimeline || [];
  const currentIdx = timelineStages.indexOf(tracking?.currentStatus);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">
            Order {order ? order.orderNumber : `#${orderId}`}
          </h1>
          <p className="page-subtitle">
            Order details, payment confirmation, cancellation, and production tracking.
          </p>
        </div>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <Link to="/orders" className="btn btn-secondary btn-sm">
            ← Back to Orders
          </Link>
          <button type="button" className="btn btn-secondary btn-sm" onClick={loadOrderData}>
            Refresh
          </button>
        </div>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} onRetry={loadOrderData} />

      {notice && (
        <div className="alert alert-success" role="status">
          <span>{notice}</span>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setNotice('')}>
            Dismiss
          </button>
        </div>
      )}

      {order && (
        <>
          <div className="card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.75rem', marginBottom: '1rem' }}>
              <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
                <StatusBadge status={order.status} />
                <StatusBadge status={order.orderType} />
                {order.rfqId && (
                  <Link to={`/rfqs/${order.rfqId}`} className="btn btn-secondary btn-sm">
                    View Linked RFQ #{order.rfqId}
                  </Link>
                )}
              </div>
              {canCancel && (
                <button
                  type="button"
                  className="btn btn-danger btn-sm"
                  disabled={busyAction}
                  onClick={handleCancel}
                >
                  Cancel Unpaid Order
                </button>
              )}
            </div>

            <div className="kv-grid">
              <div className="kv-item">
                <div className="kv-label">Customer</div>
                <div className="kv-value mono">{order.userId}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Subtotal</div>
                <div className="kv-value">{formatInr(order.subtotal)}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Tax (GST)</div>
                <div className="kv-value">{formatInr(order.taxAmount)}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Total Amount</div>
                <div className="kv-value">{formatInr(order.totalAmount)}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Advance Paid</div>
                <div className="kv-value">{formatInr(order.advancePaid)}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Balance Due</div>
                <div className="kv-value">{formatInr(order.balanceDue)}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Shipping Address</div>
                <div className="kv-value">{order.shippingAddress || '—'}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Created</div>
                <div className="kv-value">{formatDateTime(order.createdAt)}</div>
              </div>
            </div>

            {order.notes && (
              <p className="muted" style={{ marginTop: '0.85rem', marginBottom: 0 }}>
                <strong>Notes:</strong> {order.notes}
              </p>
            )}
          </div>

          <div className="card">
            <h2 className="card-title">Order Line Items ({order.items?.length || 0})</h2>
            {!order.items || order.items.length === 0 ? (
              <p className="muted">Custom RFQ order (specifications tracked on the linked RFQ).</p>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>SKU</th>
                      <th>Product</th>
                      <th>Size / Color</th>
                      <th>Qty</th>
                      <th>Unit Price</th>
                      <th>Line Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    {order.items.map((item) => (
                      <tr key={item.itemId}>
                        <td className="mono">{item.skuCode}</td>
                        <td>{item.productName}</td>
                        <td>
                          {item.size} / {item.color}
                        </td>
                        <td>{item.quantity}</td>
                        <td>{formatInr(item.unitPrice)}</td>
                        <td>
                          <strong>{formatInr(item.lineTotal)}</strong>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="grid-2">
            {canPay && (
              <form className="card" onSubmit={handleConfirmPayment}>
                <h2 className="card-title">Confirm Payment</h2>
                <div className="form-group">
                  <label htmlFor="pay-amount">Payment Amount (INR)</label>
                  <input
                    id="pay-amount"
                    type="number"
                    step="0.01"
                    min="0.01"
                    max={order.balanceDue}
                    required
                    className="form-control"
                    value={paymentAmount}
                    onChange={(e) => setPaymentAmount(e.target.value)}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="pay-ref">Payment Reference</label>
                  <input
                    id="pay-ref"
                    type="text"
                    maxLength={100}
                    className="form-control"
                    value={paymentReference}
                    onChange={(e) => setPaymentReference(e.target.value)}
                    placeholder="e.g. UPI-998877 or NEFT-ADV-01"
                  />
                </div>
                <button type="submit" className="btn btn-success" disabled={busyAction}>
                  {busyAction ? 'Submitting...' : 'Confirm Payment'}
                </button>
              </form>
            )}

            {isAdmin && (
              <form className="card" onSubmit={handleAdvanceTracking}>
                <h2 className="card-title">Admin: Advance Manufacturing / Delivery Stage</h2>
                <div className="form-grid">
                  <div className="form-group">
                    <label htmlFor="trk-stage">Next Stage</label>
                    <select
                      id="trk-stage"
                      className="form-control"
                      value={stage}
                      onChange={(e) => setStage(e.target.value)}
                      disabled={!canAdvanceTracking}
                    >
                      {TRACKABLE_STAGES.map((st) => (
                        <option key={st} value={st}>
                          {st}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="form-group">
                    <label htmlFor="trk-location">Location</label>
                    <input
                      id="trk-location"
                      type="text"
                      maxLength={150}
                      className="form-control"
                      value={location}
                      onChange={(e) => setLocation(e.target.value)}
                      placeholder="e.g. Tiruppur Factory Unit 2"
                      disabled={!canAdvanceTracking}
                    />
                  </div>
                  <div className="form-group">
                    <label htmlFor="trk-number">Tracking Number</label>
                    <input
                      id="trk-number"
                      type="text"
                      maxLength={100}
                      className="form-control"
                      value={trackingNumber}
                      onChange={(e) => setTrackingNumber(e.target.value)}
                      placeholder="Optional courier AWB"
                      disabled={!canAdvanceTracking}
                    />
                  </div>
                  <div className="form-group full">
                    <label htmlFor="trk-remarks">Remarks *</label>
                    <input
                      id="trk-remarks"
                      type="text"
                      required
                      maxLength={500}
                      className="form-control"
                      value={remarks}
                      onChange={(e) => setRemarks(e.target.value)}
                      placeholder="e.g. Cutting & stitching started"
                      disabled={!canAdvanceTracking}
                    />
                  </div>
                </div>
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={busyAction || !canAdvanceTracking}
                >
                  {busyAction ? 'Updating...' : 'Update Tracking Stage'}
                </button>
              </form>
            )}
          </div>

          {tracking && (
            <div className="card">
              <h2 className="card-title">Tracking Timeline</h2>
              <div className="stages-row">
                {timelineStages.map((st, idx) => {
                  const cls =
                    st === tracking.currentStatus
                      ? 'current'
                      : currentIdx > -1 && idx < currentIdx
                      ? 'done'
                      : '';
                  return (
                    <span key={st} className={`stage-step ${cls}`}>
                      {st}
                    </span>
                  );
                })}
              </div>

              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Stage</th>
                      <th>Remarks</th>
                      <th>Location</th>
                      <th>Tracking #</th>
                      <th>Updated By</th>
                      <th>Time</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(tracking.events || []).map((ev) => (
                      <tr key={ev.trackingId}>
                        <td>
                          <StatusBadge status={ev.stage} />
                        </td>
                        <td>{ev.remarks}</td>
                        <td>{ev.location || '—'}</td>
                        <td className="mono">{ev.trackingNumber || '—'}</td>
                        <td className="mono">{ev.updatedBy}</td>
                        <td className="muted">{formatDateTime(ev.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
