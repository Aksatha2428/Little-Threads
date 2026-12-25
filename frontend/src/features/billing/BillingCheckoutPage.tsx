import { useEffect, useMemo, useState } from 'react';
import {
  BillingApiError,
  calculateAndFetchInvoice,
  confirmQrPayment,
  createIdempotencyKey,
  downloadInvoicePdf,
  fetchInvoiceQrBlob,
  formatMoney,
  getPaymentsByOrderId,
  triggerPdfDownload,
} from './billingApi';
import { StatusBadge } from './StatusBadge';
import type {
  CheckoutItemDraft,
  CustomerType,
  InvoiceResponse,
  PaymentResponse,
  PaymentStatus,
} from './types';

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

export function BillingCheckoutPage({
  token,
  initialOrderId = 'ORD-2026-1004',
}: BillingCheckoutPageProps) {
  const [orderId, setOrderId] = useState(initialOrderId);
  const [customerType, setCustomerType] = useState<CustomerType>('B2C');
  const [regionCode, setRegionCode] = useState('19');
  const [shippingAmount] = useState(75.0);
  const [items] = useState<CheckoutItemDraft[]>(SAMPLE_GARMENTS);
  const [idempotencyKey, setIdempotencyKey] = useState(() => createIdempotencyKey());
  const [calculating, setCalculating] = useState(false);
  const [confirmingQr, setConfirmingQr] = useState(false);
  const [retryCount, setRetryCount] = useState(0);
  const [invoice, setInvoice] = useState<InvoiceResponse | null>(null);
  const [payments, setPayments] = useState<PaymentResponse[]>([]);
  const [qrImageUrl, setQrImageUrl] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const localSummary = useMemo(() => {
    const subtotal = items.reduce((acc, item) => acc + item.unitPrice * item.quantity, 0);
    const totalTax = Number(
      items
        .reduce((acc, item) => {
          const lineSub = item.unitPrice * item.quantity;
          return acc + Number(((lineSub * item.taxRate) / 100).toFixed(2));
        }, 0)
        .toFixed(2),
    );

    const cgstAmount =
      customerType === 'B2B' ? totalTax : Number((totalTax / 2).toFixed(2));
    const sgstAmount =
      customerType === 'B2B' ? 0 : Number((totalTax - cgstAmount).toFixed(2));
    const grandTotal = Number((subtotal + totalTax + shippingAmount).toFixed(2));

    return { subtotal, totalTax, cgstAmount, sgstAmount, grandTotal };
  }, [customerType, items, shippingAmount]);

  useEffect(() => {
    const trimmedOrderId = orderId.trim();
    if (!trimmedOrderId || !token.trim()) {
      return;
    }

    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      setCalculating(true);
      setErrorMsg(null);
      try {
        const fetched = await calculateAndFetchInvoice(
          {
            orderId: trimmedOrderId,
            customerType,
            regionCode: regionCode.trim() || '19',
            currency: 'INR',
            shippingAmount,
            items,
          },
          { token, signal: controller.signal },
        );
        setInvoice(fetched);

        const existingPayments = await getPaymentsByOrderId(trimmedOrderId, {
          token,
          signal: controller.signal,
        }).catch(() => []);
        setPayments(existingPayments);
      } catch (err) {
        if (controller.signal.aborted) {
          return;
        }
        setErrorMsg(
          err instanceof BillingApiError
            ? err.userMessage
            : 'Unable to auto-fetch calculated invoice. Showing local tax preview.',
        );
      } finally {
        if (!controller.signal.aborted) {
          setCalculating(false);
        }
      }
    }, 250);

    return () => {
      controller.abort();
      window.clearTimeout(timer);
    };
  }, [customerType, items, orderId, regionCode, shippingAmount, token]);

  useEffect(() => {
    if (!invoice?.id || !token.trim()) {
      setQrImageUrl(null);
      return;
    }

    let objectUrl: string | null = null;
    const controller = new AbortController();

    fetchInvoiceQrBlob(invoice.id, { token, signal: controller.signal })
      .then((blob) => {
        objectUrl = URL.createObjectURL(blob);
        setQrImageUrl(objectUrl);
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setQrImageUrl(null);
        }
      });

    return () => {
      controller.abort();
      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [invoice?.id, invoice?.grandTotal, token]);

  const activePaymentStatus: PaymentStatus = useMemo(() => {
    if (payments.length > 0) {
      return payments[payments.length - 1].status;
    }
    return invoice?.status === 'PAID' ? 'SUCCEEDED' : 'PENDING';
  }, [invoice, payments]);

  async function handleConfirmQrPayment() {
    if (!invoice || confirmingQr) {
      return;
    }
    setConfirmingQr(true);
    setErrorMsg(null);
    setRetryCount((count) => count + 1);

    try {
      const payment = await confirmQrPayment(
        { invoiceId: invoice.id },
        { token, idempotencyKey },
      );
      setPayments((prev) => {
        const filtered = prev.filter((p) => p.id !== payment.id);
        return [...filtered, payment];
      });
      setInvoice((prev) => (prev ? { ...prev, status: 'PAID' } : prev));
    } catch (err) {
      setErrorMsg(
        err instanceof BillingApiError
          ? err.userMessage
          : 'Failed to confirm UPI QR payment. Retry safely with the same Idempotency-Key.',
      );
    } finally {
      setConfirmingQr(false);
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

  const displayItems = invoice ? invoice.items : items;
  const currency = invoice?.currency ?? 'INR';
  const displaySubtotal = invoice ? invoice.subtotal : localSummary.subtotal;
  const displayCgst = invoice ? invoice.cgstAmount : localSummary.cgstAmount;
  const displaySgst = invoice ? invoice.sgstAmount : localSummary.sgstAmount;
  const displayTotalTax = invoice ? invoice.taxAmount : localSummary.totalTax;
  const displayShipping = invoice ? invoice.shippingAmount : shippingAmount;
  const displayGrandTotal = invoice ? invoice.grandTotal : localSummary.grandTotal;

  return (
    <section className="lt-panel">
      <div className="lt-panel-header">
        <div>
          <h2 className="lt-title">Billing Checkout &amp; UPI QR Payment</h2>
          <p className="lt-subtitle">
            Automatic B2B/B2C GST split, live bill calculation, and owner-linked UPI QR code.
          </p>
        </div>
        <div className="lt-status-cluster">
          <span className="lt-label-muted">Payment Status</span>
          <StatusBadge status={activePaymentStatus} />
        </div>
      </div>

      <div className="lt-toolbar">
        <div className="lt-field lt-field-compact">
          <span className="lt-field-label">Customer Type</span>
          <div className="lt-toggle-group" role="group" aria-label="Customer type">
            <button
              type="button"
              className={`lt-toggle-btn ${customerType === 'B2C' ? 'lt-toggle-active' : ''}`}
              onClick={() => setCustomerType('B2C')}
            >
              B2C (CGST + SGST)
            </button>
            <button
              type="button"
              className={`lt-toggle-btn ${customerType === 'B2B' ? 'lt-toggle-active' : ''}`}
              onClick={() => setCustomerType('B2B')}
            >
              B2B (CGST only)
            </button>
          </div>
        </div>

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
      </div>

      <div className="lt-idempotency-bar">
        <span className="lt-field-label">Idempotency-Key Guard:</span>
        <code className="lt-code">{idempotencyKey}</code>
        {calculating && <span className="lt-meta-pill">Calculating...</span>}
        {retryCount > 0 && <span className="lt-meta-pill">Confirm Attempts: {retryCount}</span>}
        <button
          type="button"
          className="lt-btn lt-btn-secondary"
          disabled={confirmingQr}
          onClick={handleResetIdempotencyKey}
        >
          New Key
        </button>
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
          <h3 className="lt-card-title">
            {customerType === 'B2B' ? 'B2B Tax Breakdown (CGST Only)' : 'B2C Tax Breakdown (CGST + SGST)'}
          </h3>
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
              <dt>CGST</dt>
              <dd>{formatMoney(displayCgst, currency)}</dd>
            </div>
            <div className="lt-summary-row">
              <dt>SGST</dt>
              <dd>{formatMoney(displaySgst, currency)}</dd>
            </div>
            <div className="lt-summary-row">
              <dt>Total GST</dt>
              <dd>{formatMoney(displayTotalTax, currency)}</dd>
            </div>
            <div className="lt-summary-row">
              <dt>Shipping</dt>
              <dd>{formatMoney(displayShipping, currency)}</dd>
            </div>
            <div className="lt-summary-row lt-summary-total">
              <dt>Grand Total</dt>
              <dd>{formatMoney(displayGrandTotal, currency)}</dd>
            </div>
          </dl>

          <div className="lt-qr-box">
            <div className="lt-qr-header">
              <span className="lt-field-label">Owner UPI QR Code</span>
              <span className="lt-strong">{formatMoney(displayGrandTotal, currency)}</span>
            </div>

            {qrImageUrl ? (
              <img
                src={qrImageUrl}
                alt={`UPI QR for ${invoice?.invoiceNumber ?? orderId}`}
                className="lt-qr-img"
              />
            ) : (
              <div className="lt-qr-placeholder">
                {token.trim()
                  ? 'Calculating invoice & generating owner UPI QR...'
                  : 'Enter a Bearer token above to generate the live scannable UPI QR.'}
              </div>
            )}

            {invoice?.upiPayload && (
              <code className="lt-code lt-qr-uri">{invoice.upiPayload}</code>
            )}

            {invoice && (
              <div className="lt-card-footer">
                <div className="lt-meta-line">
                  Invoice <strong>{invoice.invoiceNumber}</strong> &middot;{' '}
                  <StatusBadge status={invoice.status} />
                </div>
                <div className="lt-toolbar-actions">
                  <button
                    type="button"
                    className="lt-btn lt-btn-primary"
                    disabled={confirmingQr || activePaymentStatus === 'SUCCEEDED'}
                    onClick={handleConfirmQrPayment}
                  >
                    {activePaymentStatus === 'SUCCEEDED'
                      ? 'Payment Confirmed'
                      : confirmingQr
                        ? 'Confirming...'
                        : 'Confirm Payment Received'}
                  </button>
                  <button
                    type="button"
                    className="lt-btn lt-btn-secondary"
                    onClick={handleDownloadPdf}
                  >
                    Download PDF
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
