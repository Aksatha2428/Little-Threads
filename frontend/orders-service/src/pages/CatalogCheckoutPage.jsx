import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/apiClient';
import { checkoutOrder, listCatalogSkus } from '../api/orderApi';
import ErrorAlert from '../components/ErrorAlert';
import LoadingSpinner from '../components/LoadingSpinner';
import { formatInr } from '../utils/formatters';

export default function CatalogCheckoutPage({ session }) {
  const navigate = useNavigate();
  const [skus, setSkus] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [cart, setCart] = useState({});
  const [orderType, setOrderType] = useState(session.userRole === 'B2B' ? 'B2B_STOCK' : 'B2C_RETAIL');
  const [shippingAddress, setShippingAddress] = useState('');
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (session.userRole === 'B2C') {
      setOrderType('B2C_RETAIL');
    } else if (session.userRole === 'B2B') {
      setOrderType('B2B_STOCK');
    }
  }, [session.userRole]);

  const fetchSkus = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await listCatalogSkus();
      setSkus(data);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchSkus();
  }, [fetchSkus]);

  const updateQty = (skuId, rawQty) => {
    const qty = Math.max(0, Number.parseInt(rawQty || '0', 10) || 0);
    setCart((prev) => {
      const next = { ...prev };
      if (qty === 0) {
        delete next[skuId];
      } else {
        next[skuId] = qty;
      }
      return next;
    });
  };

  const selectedItems = useMemo(() => {
    return skus
      .filter((sku) => (cart[sku.skuId] || 0) > 0)
      .map((sku) => {
        const qty = cart[sku.skuId];
        const useBulk = orderType === 'B2B_STOCK' && qty >= sku.minB2bQty;
        const unitPrice = Number(useBulk ? sku.b2bBulkPrice : sku.retailPrice);
        const gstRate = unitPrice > 1000 ? 0.12 : 0.05;
        const lineSubtotal = unitPrice * qty;
        const lineTax = lineSubtotal * gstRate;
        return {
          ...sku,
          qty,
          useBulk,
          unitPrice,
          gstRate,
          lineSubtotal,
          lineTax,
        };
      });
  }, [skus, cart, orderType]);

  const totals = useMemo(() => {
    const subtotal = selectedItems.reduce((sum, item) => sum + item.lineSubtotal, 0);
    const tax = selectedItems.reduce((sum, item) => sum + item.lineTax, 0);
    return { subtotal, tax, total: subtotal + tax };
  }, [selectedItems]);

  const handleCheckout = async (e) => {
    e.preventDefault();
    if (selectedItems.length === 0) {
      setError({ message: 'Add at least one SKU quantity to place an order.' });
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      const payload = {
        orderType,
        items: selectedItems.map((i) => ({ skuId: i.skuId, quantity: i.qty })),
        shippingAddress: shippingAddress.trim() || undefined,
        notes: notes.trim() || undefined,
      };
      const created = await checkoutOrder(payload);
      setCart({});
      navigate(`/orders/${created.orderId}`);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Catalog &amp; Order Checkout</h1>
          <p className="page-subtitle">
            Browse live SKU stock, apply B2C retail or B2B bulk pricing, and place transactional orders.
          </p>
        </div>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <Link to="/rfqs/new" className="btn btn-secondary">
            Need Custom Garments? Create RFQ
          </Link>
          <button type="button" className="btn btn-secondary" onClick={fetchSkus}>
            Refresh Stock
          </button>
        </div>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} onRetry={fetchSkus} />

      {loading ? (
        <LoadingSpinner message="Loading SKU catalog and live inventory..." />
      ) : (
        <div className="grid-checkout">
          <div className="card">
            <h2 className="card-title">Available Garment SKUs ({skus.length})</h2>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>SKU / Product</th>
                    <th>Variant</th>
                    <th>Retail</th>
                    <th>B2B Bulk</th>
                    <th>Stock</th>
                    <th>Order Qty</th>
                  </tr>
                </thead>
                <tbody>
                  {skus.map((sku) => {
                    const qty = cart[sku.skuId] || 0;
                    return (
                      <tr key={sku.skuId}>
                        <td>
                          <div style={{ fontWeight: 600 }}>{sku.productName}</div>
                          <div className="muted mono">{sku.skuCode}</div>
                        </td>
                        <td>
                          <div>{sku.size}</div>
                          <div className="muted">{sku.color}</div>
                        </td>
                        <td>{formatInr(sku.retailPrice)}</td>
                        <td>
                          <div>{formatInr(sku.b2bBulkPrice)}</div>
                          <div className="muted">Min {sku.minB2bQty}</div>
                        </td>
                        <td>
                          <div>
                            <strong>{sku.availableQuantity}</strong> avail
                          </div>
                          <div className="muted">{sku.reservedQuantity} reserved</div>
                        </td>
                        <td>
                          <div style={{ display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() => updateQty(sku.skuId, qty - 1)}
                              disabled={qty <= 0}
                            >
                              -
                            </button>
                            <input
                              type="number"
                              min="0"
                              max={sku.availableQuantity}
                              value={qty}
                              onChange={(e) => updateQty(sku.skuId, e.target.value)}
                              className="form-control"
                              style={{ width: '68px', textAlign: 'center', padding: '0.32rem' }}
                              aria-label={`Quantity for ${sku.skuCode}`}
                            />
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() => updateQty(sku.skuId, qty + 1)}
                              disabled={qty >= sku.availableQuantity}
                            >
                              +
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>

          <form className="card" onSubmit={handleCheckout}>
            <h2 className="card-title">Checkout Summary</h2>

            <div className="form-group">
              <label htmlFor="checkout-order-type">Order Type</label>
              <select
                id="checkout-order-type"
                className="form-control"
                value={orderType}
                onChange={(e) => setOrderType(e.target.value)}
              >
                <option value="B2C_RETAIL">B2C_RETAIL (Retail Pricing)</option>
                <option value="B2B_STOCK">B2B_STOCK (Bulk Pricing — B2B / ADMIN)</option>
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="checkout-address">Shipping Address</label>
              <textarea
                id="checkout-address"
                className="form-control"
                rows={2}
                maxLength={500}
                value={shippingAddress}
                onChange={(e) => setShippingAddress(e.target.value)}
                placeholder="e.g. St. Marys School, Anna Salai, Chennai"
              />
            </div>

            <div className="form-group">
              <label htmlFor="checkout-notes">Order Notes</label>
              <input
                id="checkout-notes"
                type="text"
                className="form-control"
                maxLength={500}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Optional delivery or packing instructions"
              />
            </div>

            <hr style={{ border: 'none', borderTop: '1px solid var(--border)', margin: '0.9rem 0' }} />

            {selectedItems.length === 0 ? (
              <p className="muted">No items selected yet. Use + or enter quantities from the catalog.</p>
            ) : (
              <div>
                <ul style={{ listStyle: 'none', padding: 0, margin: '0 0 0.85rem', display: 'grid', gap: '0.45rem' }}>
                  {selectedItems.map((item) => (
                    <li
                      key={item.skuId}
                      style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.86rem' }}
                    >
                      <span>
                        {item.skuCode} × {item.qty}
                        {item.useBulk && <span className="muted"> (Bulk)</span>}
                      </span>
                      <strong>{formatInr(item.lineSubtotal)}</strong>
                    </li>
                  ))}
                </ul>

                <div className="kv-grid" style={{ marginBottom: '1rem' }}>
                  <div className="kv-item">
                    <div className="kv-label">Est. Subtotal</div>
                    <div className="kv-value">{formatInr(totals.subtotal)}</div>
                  </div>
                  <div className="kv-item">
                    <div className="kv-label">Est. GST (5%/12%)</div>
                    <div className="kv-value">{formatInr(totals.tax)}</div>
                  </div>
                  <div className="kv-item">
                    <div className="kv-label">Est. Total</div>
                    <div className="kv-value">{formatInr(totals.total)}</div>
                  </div>
                </div>
              </div>
            )}

            <button
              type="submit"
              className="btn btn-primary"
              style={{ width: '100%' }}
              disabled={submitting || selectedItems.length === 0}
            >
              {submitting ? 'Reserving Stock & Placing Order...' : 'Place Order'}
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
