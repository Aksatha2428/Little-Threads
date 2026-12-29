import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { extractApiError } from '../api/apiClient';
import {
  acceptRfqQuote,
  getRfqById,
  rejectRfqQuote,
  resolveDesignUrl,
  submitRfqQuote,
} from '../api/rfqApi';
import ErrorAlert from '../components/ErrorAlert';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { formatDate, formatDateTime, formatInr } from '../utils/formatters';

function defaultValidUntil() {
  const d = new Date();
  d.setDate(d.getDate() + 14);
  return d.toISOString().slice(0, 10);
}

export default function RfqDetailPage({ session }) {
  const { rfqId } = useParams();
  const navigate = useNavigate();

  const [rfq, setRfq] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  const [quoteForm, setQuoteForm] = useState({
    quotedUnitPrice: '',
    quotedTaxRate: '5.00',
    advancePercentage: '40.00',
    estimatedLeadDays: '14',
    validUntil: defaultValidUntil(),
    adminNotes: '',
  });

  const [acceptAddress, setAcceptAddress] = useState('');
  const [acceptNotes, setAcceptNotes] = useState('');
  const [rejectReason, setRejectReason] = useState('');

  const loadRfq = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await getRfqById(rfqId);
      setRfq(data);
      if (data.quotedUnitPrice) {
        setQuoteForm((prev) => ({
          ...prev,
          quotedUnitPrice: String(data.quotedUnitPrice),
          quotedTaxRate: String(data.quotedTaxRate ?? '5.00'),
          advancePercentage: String(data.advancePercentage ?? '40.00'),
          estimatedLeadDays: String(data.estimatedLeadDays ?? '14'),
          validUntil: data.validUntil || prev.validUntil,
          adminNotes: data.adminNotes || '',
        }));
      } else if (data.targetUnitPrice) {
        setQuoteForm((prev) => ({ ...prev, quotedUnitPrice: String(data.targetUnitPrice) }));
      }
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [rfqId, session.userId, session.userRole]);

  useEffect(() => {
    loadRfq();
  }, [loadRfq]);

  const handleSubmitQuote = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setNotice('');
    try {
      await submitRfqQuote(rfqId, {
        quotedUnitPrice: Number(quoteForm.quotedUnitPrice),
        quotedTaxRate: Number(quoteForm.quotedTaxRate),
        advancePercentage: Number(quoteForm.advancePercentage),
        estimatedLeadDays: Number(quoteForm.estimatedLeadDays),
        validUntil: quoteForm.validUntil,
        adminNotes: quoteForm.adminNotes.trim() || undefined,
      });
      setNotice('Quotation issued successfully.');
      await loadRfq();
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setBusy(false);
    }
  };

  const handleAcceptQuote = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setNotice('');
    try {
      const createdOrder = await acceptRfqQuote(rfqId, {
        shippingAddress: acceptAddress.trim() || undefined,
        notes: acceptNotes.trim() || undefined,
      });
      navigate(`/orders/${createdOrder.orderId}`);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setBusy(false);
    }
  };

  const handleRejectQuote = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setNotice('');
    try {
      await rejectRfqQuote(rfqId, {
        reason: rejectReason.trim() || undefined,
      });
      setNotice('Quotation rejected.');
      await loadRfq();
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setBusy(false);
    }
  };

  if (loading) {
    return <LoadingSpinner message={`Loading RFQ #${rfqId}...`} />;
  }

  const isAdmin = session.userRole === 'ADMIN';
  const canQuote = isAdmin && rfq && (rfq.status === 'SUBMITTED' || rfq.status === 'UNDER_REVIEW');
  const canAcceptOrReject = rfq && rfq.status === 'QUOTED';
  const designHref = resolveDesignUrl(rfq?.designFileUrl);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">{rfq ? `${rfq.rfqNumber} — ${rfq.title}` : `RFQ #${rfqId}`}</h1>
          <p className="page-subtitle">
            Review custom garment requirements, admin quotation, and order conversion.
          </p>
        </div>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <Link to="/rfqs" className="btn btn-secondary btn-sm">
            ← Back to RFQs
          </Link>
          <button type="button" className="btn btn-secondary btn-sm" onClick={loadRfq}>
            Refresh
          </button>
        </div>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} onRetry={loadRfq} />

      {notice && (
        <div className="alert alert-success" role="status">
          <span>{notice}</span>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setNotice('')}>
            Dismiss
          </button>
        </div>
      )}

      {rfq && (
        <>
          {rfq.convertedOrderId && (
            <div className="alert alert-info">
              <span>
                This quotation was accepted and converted into <strong>B2B_CUSTOM</strong> Order{' '}
                <strong>#{rfq.convertedOrderId}</strong>.
              </span>
              <Link to={`/orders/${rfq.convertedOrderId}`} className="btn btn-primary btn-sm">
                Open Converted Order →
              </Link>
            </div>
          )}

          <div className="card">
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', marginBottom: '1rem' }}>
              <StatusBadge status={rfq.status} />
              <span className="muted">Customer: <strong className="mono">{rfq.userId}</strong></span>
              <span className="muted">Created: {formatDateTime(rfq.createdAt)}</span>
            </div>

            <div className="kv-grid">
              <div className="kv-item">
                <div className="kv-label">Garment Type</div>
                <div className="kv-value">{rfq.garmentType}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Fabric</div>
                <div className="kv-value">{rfq.fabric}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Colors</div>
                <div className="kv-value">{rfq.colors}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Quantity</div>
                <div className="kv-value">{rfq.quantity}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Target Unit Price</div>
                <div className="kv-value">{formatInr(rfq.targetUnitPrice)}</div>
              </div>
              <div className="kv-item">
                <div className="kv-label">Size Breakdown</div>
                <div className="kv-value">{rfq.sizeBreakdown}</div>
              </div>
            </div>

            {rfq.customerNotes && (
              <p className="muted" style={{ marginTop: '0.85rem' }}>
                <strong>Customer Notes:</strong> {rfq.customerNotes}
              </p>
            )}

            <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', marginTop: '0.75rem' }}>
              {designHref && (
                <a href={designHref} target="_blank" rel="noreferrer" className="btn btn-secondary btn-sm">
                  View / Download Design File
                </a>
              )}
              {rfq.logoUrl && (
                <a href={rfq.logoUrl} target="_blank" rel="noreferrer" className="btn btn-secondary btn-sm">
                  External Logo Link
                </a>
              )}
            </div>
          </div>

          {rfq.quotedTotalAmount && (
            <div className="card">
              <h2 className="card-title">Quotation Breakdown</h2>
              <div className="kv-grid">
                <div className="kv-item">
                  <div className="kv-label">Quoted Unit Price</div>
                  <div className="kv-value">{formatInr(rfq.quotedUnitPrice)}</div>
                </div>
                <div className="kv-item">
                  <div className="kv-label">Quoted Subtotal</div>
                  <div className="kv-value">{formatInr(rfq.quotedSubtotal)}</div>
                </div>
                <div className="kv-item">
                  <div className="kv-label">GST ({rfq.quotedTaxRate}%)</div>
                  <div className="kv-value">{formatInr(rfq.quotedTaxAmount)}</div>
                </div>
                <div className="kv-item">
                  <div className="kv-label">Quoted Total</div>
                  <div className="kv-value">{formatInr(rfq.quotedTotalAmount)}</div>
                </div>
                <div className="kv-item">
                  <div className="kv-label">Required Advance ({rfq.advancePercentage}%)</div>
                  <div className="kv-value">{formatInr(rfq.requiredAdvanceAmount)}</div>
                </div>
                <div className="kv-item">
                  <div className="kv-label">Lead Time / Valid Until</div>
                  <div className="kv-value">
                    {rfq.estimatedLeadDays} days · {formatDate(rfq.validUntil)}
                  </div>
                </div>
              </div>
              {rfq.adminNotes && (
                <p className="muted" style={{ marginTop: '0.85rem', marginBottom: 0 }}>
                  <strong>Admin Notes:</strong> {rfq.adminNotes}
                </p>
              )}
            </div>
          )}

          {canQuote && (
            <form className="card" onSubmit={handleSubmitQuote}>
              <h2 className="card-title">Admin: Issue Price Quotation</h2>
              <div className="form-grid">
                <div className="form-group">
                  <label htmlFor="q-unit-price">Quoted Unit Price (INR) *</label>
                  <input
                    id="q-unit-price"
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    className="form-control"
                    value={quoteForm.quotedUnitPrice}
                    onChange={(e) => setQuoteForm((p) => ({ ...p, quotedUnitPrice: e.target.value }))}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="q-tax">GST Rate (%) *</label>
                  <input
                    id="q-tax"
                    type="number"
                    step="0.01"
                    min="0"
                    max="100"
                    required
                    className="form-control"
                    value={quoteForm.quotedTaxRate}
                    onChange={(e) => setQuoteForm((p) => ({ ...p, quotedTaxRate: e.target.value }))}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="q-adv">Advance Percentage (%) *</label>
                  <input
                    id="q-adv"
                    type="number"
                    step="0.01"
                    min="0"
                    max="100"
                    required
                    className="form-control"
                    value={quoteForm.advancePercentage}
                    onChange={(e) => setQuoteForm((p) => ({ ...p, advancePercentage: e.target.value }))}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="q-lead">Estimated Lead Days *</label>
                  <input
                    id="q-lead"
                    type="number"
                    min="1"
                    required
                    className="form-control"
                    value={quoteForm.estimatedLeadDays}
                    onChange={(e) => setQuoteForm((p) => ({ ...p, estimatedLeadDays: e.target.value }))}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="q-valid">Valid Until *</label>
                  <input
                    id="q-valid"
                    type="date"
                    required
                    className="form-control"
                    value={quoteForm.validUntil}
                    onChange={(e) => setQuoteForm((p) => ({ ...p, validUntil: e.target.value }))}
                  />
                </div>
                <div className="form-group full">
                  <label htmlFor="q-notes">Admin Notes</label>
                  <input
                    id="q-notes"
                    type="text"
                    maxLength={1000}
                    className="form-control"
                    value={quoteForm.adminNotes}
                    onChange={(e) => setQuoteForm((p) => ({ ...p, adminNotes: e.target.value }))}
                    placeholder="Includes custom crest embroidery"
                  />
                </div>
              </div>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                {busy ? 'Submitting Quote...' : 'Submit Quotation'}
              </button>
            </form>
          )}

          {canAcceptOrReject && (
            <div className="grid-2">
              <form className="card" onSubmit={handleAcceptQuote}>
                <h2 className="card-title">Accept Quotation &amp; Create Order</h2>
                <div className="form-group">
                  <label htmlFor="acc-addr">Shipping Address</label>
                  <input
                    id="acc-addr"
                    type="text"
                    maxLength={500}
                    className="form-control"
                    value={acceptAddress}
                    onChange={(e) => setAcceptAddress(e.target.value)}
                    placeholder="e.g. St. Marys School, Chennai"
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="acc-notes">Order Notes</label>
                  <input
                    id="acc-notes"
                    type="text"
                    maxLength={500}
                    className="form-control"
                    value={acceptNotes}
                    onChange={(e) => setAcceptNotes(e.target.value)}
                    placeholder="Optional production or delivery notes"
                  />
                </div>
                <button type="submit" className="btn btn-success" disabled={busy}>
                  {busy ? 'Converting to Order...' : 'Accept Quote & Create B2B_CUSTOM Order'}
                </button>
              </form>

              <form className="card" onSubmit={handleRejectQuote}>
                <h2 className="card-title">Reject Quotation</h2>
                <div className="form-group">
                  <label htmlFor="rej-reason">Rejection Reason</label>
                  <input
                    id="rej-reason"
                    type="text"
                    maxLength={500}
                    className="form-control"
                    value={rejectReason}
                    onChange={(e) => setRejectReason(e.target.value)}
                    placeholder="Optional reason for rejecting quote"
                  />
                </div>
                <button type="submit" className="btn btn-danger" disabled={busy}>
                  {busy ? 'Rejecting...' : 'Reject Quotation'}
                </button>
              </form>
            </div>
          )}
        </>
      )}
    </div>
  );
}
