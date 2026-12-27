import { useState } from 'react';
import { clearCart, formatInr, removeCartItem, updateCartItem } from './api/catalogApi.js';

export default function CartTab({ auth, pricingMode, cart, setCart, refreshCart }) {
  const [busyId, setBusyId] = useState(null);
  const [clearing, setClearing] = useState(false);
  const [feedback, setFeedback] = useState(null);

  const items = cart?.items || [];

  const getUnitPrice = (variant = {}) => {
    const useBulk = pricingMode === 'B2B' && variant.b2bBulkPrice != null;
    return Number(useBulk ? variant.b2bBulkPrice : variant.retailPrice || 0);
  };

  const handleQuantityChange = async (item, nextQuantity) => {
    if (nextQuantity < 1) return;
    setBusyId(item.id);
    setFeedback(null);
    try {
      const updated = await updateCartItem(item.id, item.variant?.id, nextQuantity, auth);
      setCart(updated);
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusyId(null);
    }
  };

  const handleRemove = async (itemId) => {
    setBusyId(itemId);
    setFeedback(null);
    try {
      const updated = await removeCartItem(itemId, auth);
      setCart(updated);
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusyId(null);
    }
  };

  const handleClear = async () => {
    setClearing(true);
    setFeedback(null);
    try {
      await clearCart(auth);
      await refreshCart();
      setFeedback({ type: 'success', text: 'Cart cleared.' });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setClearing(false);
    }
  };

  const totalUnits = items.reduce((sum, i) => sum + (i.quantity || 0), 0);
  const subtotal = items.reduce(
    (sum, i) => sum + getUnitPrice(i.variant) * (i.quantity || 0),
    0
  );

  return (
    <>
      {feedback && (
        <div className={`lt-alert ${feedback.type}`}>{feedback.text}</div>
      )}

      <div className="lt-grid-65-35">
        <section className="lt-card">
          <div className="lt-card-header">
            <h3>Shopping Cart</h3>
            <span className="lt-mono">User {auth.userId || '1'}</span>
          </div>

          <div className="lt-table-wrap">
            <table className="lt-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Garment</th>
                  <th>Qty</th>
                  <th>Unit Price</th>
                  <th>Line Total</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.length === 0 && (
                  <tr>
                    <td colSpan="6" className="lt-empty">
                      No items in cart.
                    </td>
                  </tr>
                )}
                {items.map((item) => {
                  const v = item.variant || {};
                  const unitPrice = getUnitPrice(v);
                  const lineTotal = unitPrice * (item.quantity || 0);

                  return (
                    <tr key={item.id}>
                      <td className="lt-mono">{v.sku || `#${v.id}`}</td>
                      <td>
                        <div className="lt-item-title">
                          {v.product?.name || 'Variant Item'}
                        </div>
                        <div className="lt-item-sub">
                          {v.size} · {v.color}
                        </div>
                      </td>
                      <td>
                        <div className="lt-stepper">
                          <button
                            type="button"
                            disabled={busyId === item.id || item.quantity <= 1}
                            onClick={() => handleQuantityChange(item, item.quantity - 1)}
                          >
                            -
                          </button>
                          <span className="lt-num">{item.quantity}</span>
                          <button
                            type="button"
                            disabled={busyId === item.id}
                            onClick={() => handleQuantityChange(item, item.quantity + 1)}
                          >
                            +
                          </button>
                        </div>
                      </td>
                      <td className="lt-num">{formatInr(unitPrice)}</td>
                      <td className="lt-num lt-item-title">{formatInr(lineTotal)}</td>
                      <td>
                        <button
                          type="button"
                          className="lt-btn text-danger"
                          disabled={busyId === item.id}
                          onClick={() => handleRemove(item.id)}
                        >
                          Remove
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </section>

        <aside className="lt-card">
          <div className="lt-card-header">
            <h3>Order Summary</h3>
          </div>

          <div className="lt-summary-row">
            <span>Distinct SKUs</span>
            <strong className="lt-num">{items.length}</strong>
          </div>
          <div className="lt-summary-row">
            <span>Total Units</span>
            <strong className="lt-num">{totalUnits}</strong>
          </div>
          <div className="lt-summary-row">
            <span>Pricing Mode</span>
            <strong>{pricingMode === 'B2B' ? 'B2B Bulk (MOQ)' : 'B2C Retail'}</strong>
          </div>

          <hr className="lt-divider" />

          <div className="lt-total-row">
            <span>Subtotal</span>
            <span className="lt-num">{formatInr(subtotal)}</span>
          </div>

          <button
            type="button"
            className="lt-btn secondary full"
            disabled={clearing || items.length === 0}
            onClick={handleClear}
          >
            {clearing ? 'Clearing...' : 'Clear Cart'}
          </button>
        </aside>
      </div>
    </>
  );
}
