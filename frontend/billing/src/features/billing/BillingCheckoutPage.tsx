import { useMemo, useState } from 'react';
import {
  BillingApiError,
  createIdempotencyKey,
  downloadInvoicePdf,
  formatMoney,
  getInvoiceByOrderId,
  getPaymentsByOrderId,
  triggerPdfDownload,
} from './billingApi';
import { StatusBadge } from './StatusBadge';
import type { CheckoutItemDraft, InvoiceResponse, PaymentResponse, PaymentStatus } from './types';

interface BillingCheckoutPageProps {
  token: string;
  initialOrderId?: string;
}

const SAMPLE_GARMENTS: CheckoutItemDraft[] = [
  {
    sku: 'LT-ORG-TEE-04Y',
    description: 'Organic Cotton Everyday Tee (4-5Y, Sage)',
    category: 'APPAREL',
    quantity: 2,
    unitPrice: 499.0,
    taxRate: 5.0,
  },
  {
    sku: 'LT-DENIM-OVER-04Y',
    description: 'Soft-Wash Denim Overalls (4-5Y, Indigo)',
    category: 'APPAREL',
    quantity: 1,
    unitPrice: 1299.0,
    taxRate: 12.0,
  },
];

export function BillingCheckoutPage({ token, initialOrderId = '' }: BillingCheckoutPageProps) {
  const [orderId, setOrderId] = useState(initialOrderId);
  const [regionCode, setRegionCode] = useState('19');
  const [shippingAmount] = useState(75.0);
  const [idempotencyKey, setIdempotencyKey] = useState(() => createIdempotencyKey());
  const [inFlight, setInFlight] = useState(false);
  const [retryCount, setRetryCount] = useState(0);
  const [invoice, setInvoice] = useState<InvoiceResponse | null>(null);
  const [payments, setPayments] = useState<PaymentResponse[]>([]);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const summary = useMemo(() => {
    const subtotal = SAMPLE_GARMENTS.reduce(
      (acc, item) => acc + item.unitPrice * item.quantity,
      0,
    );
    const taxAmount = SAMPLE_GARMENTS.reduce((acc, item) => {
      const lineSub = item.unitPrice * item.quantity;
      return acc + Number(((lineSub * item.taxRate) / 100).toFixed(2));
    }, 0);
    const total = subtotal + taxAmount + shippingAmount;
    return { subtotal, taxAmount, total };
  }, [shippingAmount]);

  const activePaymentStatus: PaymentStatus = useMemo(() => {
    if (payments.length > 0) {
      return payments[payments.length - 1].status;
    }
    return invoice?.status === 'PAID' ? 'SUCCEEDED' : 'PENDING';
  }, [invoice, payments]);

  async function handleVerifyAndSyncBilling() {
    if (inFlight) {
      return;
    }
    const trimmedOrderId = orderId.trim();
    if (!trimmedOrderId) {
      setErrorMsg('Enter an Order ID to load its billing record and verify payment status.');
      return;
    }

    setInFlight(true);
    setErrorMsg(null);
    setRetryCount((count) => count + 1);

    try {
      const opts = { token, idempotencyKey };
      const [fetchedInvoice, fetchedPayments] = await Promise.all([
        getInvoiceByOrderId(trimmedOrderId, opts),
        getPaymentsByOrderId(trimmedOrderId, opts),
      ]);
      setInvoice(fetchedInvoice);
      setPayments(fetchedPayments);
    } catch (err) {
      if (err instanceof BillingApiError) {
        setErrorMsg(err.userMessage);
      } else {
        setErrorMsg('Unable to reach billing service. You may safely retry with the same Idempotency-Key.');
      }
    } finally {
      setInFlight(false);
    }
  }

  function handleResetIdempotencyKey() {
    setIdempotencyKey(createIdempotencyKey());
    setRetryCount(0);
    setErrorMsg(null);
  }

  async function handleDownloadPdf() {
    if (!invoice) {
      return;
    }
    try {
      const blob = await downloadInvoicePdf(invoice.id, { token });
      triggerPdfDownload(blob, `${invoice.invoiceNumber}.pdf`);
    } catch (err) {
      setErrorMsg(err instanceof BillingApiError ? err.userMessage : 'Failed to download PDF invoice.');
    }
  }

  const displayItems = invoice ? invoice.items : SAMPLE_GARMENTS;
  const currency = invoice?.currency ?? 'INR';
  const displaySubtotal = invoice ? invoice.subtotal : summary.subtotal;
  const displayTax = invoice ? invoice.taxAmount : summary.taxAmount;
  const displayShipping = invoice ? invoice.shippingAmount : shippingAmount;
  const displayTotal = invoice ? invoice.totalAmount : summary.total;

  return (
    <section className="lt-panel">
      <div className="lt-panel-header">
        <div>
          <h2 className="lt-title">Billing Checkout &amp; Tax Summary</h2>
          <p className="lt-subtitle">
            Itemized children&apos;s garment breakdown, regional GST calculation, and idempotent retry protection.
          </p>
        </div>
        <div className="lt-status-cluster">
          <span className="lt-label-muted">Payment Status</span>
          <StatusBadge status={activePaymentStatus} />
        </div>
      </div>

      <div className="lt-toolbar">
        <label className="lt-field">
          <span className="lt-field-label">Order ID</span>
          <input
            type="text"
            className="lt-input"
            placeholder="e.g. ORD-2026-1004"
            value={orderId}
            onChange={(e) => setOrderId(e.target.value)}
          />
        </label>

        <label className="lt-field lt-field-compact">
          <span className="lt-field-label">Delivery State Code</span>
          <input
            type="text"
            className="lt-input"
            value={regionCode}
            onChange={(e) => setRegionCode(e.target.value)}
            maxLength={16}
          />
        </label>

        <div className="lt-toolbar-actions">
          <button
            type="button"
            className="lt-btn lt-btn-primary"
            disabled={inFlight}
            onClick={handleVerifyAndSyncBilling}
          >
            {inFlight ? 'Checking Billing...' : retryCount > 0 ? 'Retry Billing Sync' : 'Verify Order Billing'}
          </button>
          <button
            type="button"
            className="lt-btn lt-btn-secondary"
            disabled={inFlight}
            onClick={handleResetIdempotencyKey}
          >
            New Idempotency Key
          </button>
        </div>
      </div>

      <div className="lt-idempotency-bar">
        <span className="lt-field-label">Idempotency-Key Guard:</span>
        <code className="lt-code">{idempotencyKey}</code>
        {retryCount > 0 && <span className="lt-meta-pill">Attempts: {retryCount}</span>}
      </div>

      {errorMsg && (
        <div className="lt-alert lt-alert-error" role="alert">
          {errorMsg}
        </div>
      )}

      <div className="lt-grid-two">
        <div className="lt-card">
          <h3 className="lt-card-title">Itemized Garments</h3>
          <div className="lt-table-wrap">
            <table className="lt-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Garment</th>
                  <th className="lt-num">Qty</th>
                  <th className="lt-num">Unit Price</th>
                  <th className="lt-num">GST %</th>
                  <th className="lt-num">Line Total</th>
                </tr>
              </thead>
              <tbody>
                {displayItems.map((item) => {
                  const computedLine =
                    'lineTotal' in item
                      ? item.lineTotal
                      : item.unitPrice * item.quantity * (1 + item.taxRate / 100);
                  return (
                    <tr key={item.sku}>
                      <td>
                        <code className="lt-code">{item.sku}</code>
                      </td>
                      <td>
                        <div className="lt-item-name">{item.description}</div>
                        {item.category && <div className="lt-item-meta">{item.category}</div>}
                      </td>
                      <td className="lt-num">{item.quantity}</td>
                      <td className="lt-num">{formatMoney(item.unitPrice, currency)}</td>
                      <td className="lt-num">{item.taxRate.toFixed(2)}%</td>
                      <td className="lt-num lt-strong">{formatMoney(computedLine, currency)}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>

        <div className="lt-card">
          <h3 className="lt-card-title">Regional Tax &amp; Shipping Breakdown</h3>
          <dl className="lt-summary-list">
            <div className="lt-summary-row">
              <dt>Tax Region / State Code</dt>
              <dd>{invoice?.customerStateCode || regionCode || 'DEFAULT'}</dd>
            </div>
            <div className="lt-summary-row">
              <dt>Garments Subtotal</dt>
              <dd>{formatMoney(displaySubtotal, currency)}</dd>
            </div>
            <div className="lt-summary-row">
              <dt>Regional GST / Tax</dt>
              <dd>{formatMoney(displayTax, currency)}</dd>
            </div>
            <div className="lt-summary-row">
              <dt>Shipping</dt>
              <dd>{formatMoney(displayShipping, currency)}</dd>
            </div>
            <div className="lt-summary-row lt-summary-total">
              <dt>Total Payable</dt>
              <dd>{formatMoney(displayTotal, currency)}</dd>
            </div>
          </dl>

          {invoice && (
            <div className="lt-card-footer">
              <div className="lt-meta-line">
                Invoice <strong>{invoice.invoiceNumber}</strong> &middot; <StatusBadge status={invoice.status} />
              </div>
              <button type="button" className="lt-btn lt-btn-secondary" onClick={handleDownloadPdf}>
                Download Tax Invoice PDF
              </button>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
