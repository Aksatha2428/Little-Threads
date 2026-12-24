import { FormEvent, useState } from 'react';
import {
  BillingApiError,
  downloadInvoicePdf,
  formatMoney,
  getInvoiceById,
  getInvoiceByOrderId,
  getPaymentById,
  getPaymentsByOrderId,
  triggerPdfDownload,
} from './billingApi';
import { StatusBadge } from './StatusBadge';
import type { InvoiceResponse, PaymentResponse } from './types';

interface InvoiceTrackingPageProps {
  token: string;
}

type LookupMode = 'invoiceId' | 'orderId' | 'paymentId';

export function InvoiceTrackingPage({ token }: InvoiceTrackingPageProps) {
  const [mode, setMode] = useState<LookupMode>('orderId');
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [downloadingPdf, setDownloadingPdf] = useState(false);
  const [invoice, setInvoice] = useState<InvoiceResponse | null>(null);
  const [payments, setPayments] = useState<PaymentResponse[]>([]);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  async function handleLookup(event: FormEvent) {
    event.preventDefault();
    const trimmed = query.trim();
    if (!trimmed) {
      setErrorMsg('Please enter an ID to look up.');
      return;
    }

    setLoading(true);
    setErrorMsg(null);
    setInvoice(null);
    setPayments([]);

    try {
      const opts = { token };
      if (mode === 'orderId') {
        const [inv, pmts] = await Promise.all([
          getInvoiceByOrderId(trimmed, opts),
          getPaymentsByOrderId(trimmed, opts),
        ]);
        setInvoice(inv);
        setPayments(pmts);
      } else if (mode === 'invoiceId') {
        const inv = await getInvoiceById(trimmed, opts);
        setInvoice(inv);
        const pmts = await getPaymentsByOrderId(inv.orderId, opts).catch(() => []);
        setPayments(pmts);
      } else {
        const pmt = await getPaymentById(trimmed, opts);
        setPayments([pmt]);
        const inv = await getInvoiceById(pmt.invoiceId, opts).catch(() => null);
        setInvoice(inv);
      }
    } catch (err) {
      if (err instanceof BillingApiError) {
        setErrorMsg(err.userMessage);
      } else {
        setErrorMsg('Unable to fetch billing details. Check network connectivity and token.');
      }
    } finally {
      setLoading(false);
    }
  }

  async function handleDownloadPdf() {
    if (!invoice) {
      return;
    }
    setDownloadingPdf(true);
    setErrorMsg(null);
    try {
      const blob = await downloadInvoicePdf(invoice.id, { token });
      triggerPdfDownload(blob, `${invoice.invoiceNumber}.pdf`);
    } catch (err) {
      setErrorMsg(err instanceof BillingApiError ? err.userMessage : 'PDF download failed.');
    } finally {
      setDownloadingPdf(false);
    }
  }

  return (
    <section className="lt-panel">
      <div className="lt-panel-header">
        <div>
          <h2 className="lt-title">Invoice &amp; Payment Tracking</h2>
          <p className="lt-subtitle">
            Look up tax invoices and payment statuses by Order ID, Invoice UUID, or Payment UUID.
          </p>
        </div>
      </div>

      <form className="lt-toolbar" onSubmit={handleLookup}>
        <label className="lt-field lt-field-compact">
          <span className="lt-field-label">Lookup By</span>
          <select
            className="lt-select"
            value={mode}
            onChange={(e) => setMode(e.target.value as LookupMode)}
          >
            <option value="orderId">Order ID</option>
            <option value="invoiceId">Invoice UUID</option>
            <option value="paymentId">Payment UUID</option>
          </select>
        </label>

        <label className="lt-field">
          <span className="lt-field-label">
            {mode === 'orderId' ? 'Order ID' : mode === 'invoiceId' ? 'Invoice UUID' : 'Payment UUID'}
          </span>
          <input
            type="text"
            className="lt-input"
            placeholder={
              mode === 'orderId' ? 'e.g. ORD-2026-1004' : 'e.g. 550e8400-e29b-41d4-a716-446655440000'
            }
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </label>

        <div className="lt-toolbar-actions">
          <button type="submit" className="lt-btn lt-btn-primary" disabled={loading}>
            {loading ? 'Searching...' : 'Find Record'}
          </button>
        </div>
      </form>

      {errorMsg && (
        <div className="lt-alert lt-alert-error" role="alert">
          {errorMsg}
        </div>
      )}

      {invoice && (
        <div className="lt-card lt-stack-gap">
          <div className="lt-panel-header">
            <div>
              <h3 className="lt-card-title">Invoice {invoice.invoiceNumber}</h3>
              <p className="lt-item-meta">
                Order: <strong>{invoice.orderId}</strong> &middot; Customer: {invoice.customerId}
                {invoice.customerStateCode ? ` · State ${invoice.customerStateCode}` : ''}
              </p>
            </div>
            <div className="lt-status-cluster">
              <StatusBadge status={invoice.status} />
              <button
                type="button"
                className="lt-btn lt-btn-primary"
                disabled={downloadingPdf}
                onClick={handleDownloadPdf}
              >
                {downloadingPdf ? 'Preparing PDF...' : 'Download PDF'}
              </button>
            </div>
          </div>

          <div className="lt-table-wrap">
            <table className="lt-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Description</th>
                  <th className="lt-num">Qty</th>
                  <th className="lt-num">Unit Price</th>
                  <th className="lt-num">Tax %</th>
                  <th className="lt-num">Line Total</th>
                </tr>
              </thead>
              <tbody>
                {invoice.items.map((item) => (
                  <tr key={item.sku}>
                    <td>
                      <code className="lt-code">{item.sku}</code>
                    </td>
                    <td>{item.description}</td>
                    <td className="lt-num">{item.quantity}</td>
                    <td className="lt-num">{formatMoney(item.unitPrice, invoice.currency)}</td>
                    <td className="lt-num">{item.taxRate.toFixed(2)}%</td>
                    <td className="lt-num lt-strong">{formatMoney(item.lineTotal, invoice.currency)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <dl className="lt-summary-inline">
            <div>
              <dt>Subtotal</dt>
              <dd>{formatMoney(invoice.subtotal, invoice.currency)}</dd>
            </div>
            <div>
              <dt>Tax</dt>
              <dd>{formatMoney(invoice.taxAmount, invoice.currency)}</dd>
            </div>
            <div>
              <dt>Shipping</dt>
              <dd>{formatMoney(invoice.shippingAmount, invoice.currency)}</dd>
            </div>
            <div>
              <dt>Total</dt>
              <dd className="lt-strong">{formatMoney(invoice.totalAmount, invoice.currency)}</dd>
            </div>
          </dl>
        </div>
      )}

      {payments.length > 0 && (
        <div className="lt-card">
          <h3 className="lt-card-title">Payment Transactions</h3>
          <div className="lt-table-wrap">
            <table className="lt-table">
              <thead>
                <tr>
                  <th>Payment ID</th>
                  <th>Provider</th>
                  <th>Reference</th>
                  <th>Idempotency Key</th>
                  <th className="lt-num">Amount</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {payments.map((pmt) => (
                  <tr key={pmt.id}>
                    <td>
                      <code className="lt-code">{pmt.id}</code>
                    </td>
                    <td>{pmt.provider}</td>
                    <td>{pmt.providerReference || '—'}</td>
                    <td>
                      <code className="lt-code">{pmt.idempotencyKey}</code>
                    </td>
                    <td className="lt-num lt-strong">{formatMoney(pmt.amount, pmt.currency)}</td>
                    <td>
                      <StatusBadge status={pmt.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </section>
  );
}
