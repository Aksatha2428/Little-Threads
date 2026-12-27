import { Fragment, useCallback, useEffect, useState } from 'react';
import {
  addCartItem,
  formatInr,
  getCategories,
  getInventoryByVariant,
  getProducts,
  getVariantsByProduct,
} from './api/catalogApi.js';

export default function StorefrontTab({
  auth,
  pricingMode,
  setPricingMode,
  cart,
  setCart,
  setConnected,
  onOpenCart,
}) {
  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [variantsByProduct, setVariantsByProduct] = useState({});
  const [inventoryByVariant, setInventoryByVariant] = useState({});
  const [expandedProductIds, setExpandedProductIds] = useState({});
  const [categoryId, setCategoryId] = useState('');
  const [genderGroup, setGenderGroup] = useState('');
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(false);
  const [addingId, setAddingId] = useState(null);
  const [feedback, setFeedback] = useState(null);

  const loadVariantsForProduct = useCallback(
    async (productId) => {
      const variants = await getVariantsByProduct(productId, auth).catch(() => []);
      setVariantsByProduct((prev) => ({ ...prev, [productId]: variants || [] }));

      const invPairs = await Promise.all(
        (variants || []).map(async (v) => {
          const inv = await getInventoryByVariant(v.id, auth).catch(() => null);
          return [v.id, inv];
        })
      );
      setInventoryByVariant((prev) => {
        const next = { ...prev };
        invPairs.forEach(([vid, inv]) => {
          next[vid] = inv;
        });
        return next;
      });
    },
    [auth.bearerToken]
  );

  const loadStorefront = useCallback(async () => {
    setLoading(true);
    try {
      const [cats, prods] = await Promise.all([
        getCategories(auth),
        getProducts({ categoryId, genderGroup, search }, auth),
      ]);
      const safeProds = Array.isArray(prods) ? prods : [];
      setCategories(Array.isArray(cats) ? cats : []);
      setProducts(safeProds);

      // Expand and load variants for visible products cleanly
      const initialExpanded = {};
      safeProds.forEach((p) => {
        initialExpanded[p.id] = true;
      });
      setExpandedProductIds(initialExpanded);
      await Promise.all(safeProds.map((p) => loadVariantsForProduct(p.id)));
      setConnected(true);
    } catch (err) {
      setConnected(false);
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setLoading(false);
    }
  }, [auth.bearerToken, categoryId, genderGroup, search, loadVariantsForProduct, setConnected]);

  useEffect(() => {
    loadStorefront();
  }, [loadStorefront]);

  const toggleProduct = async (productId) => {
    const isOpen = !!expandedProductIds[productId];
    setExpandedProductIds((prev) => ({ ...prev, [productId]: !isOpen }));
    if (!isOpen && !variantsByProduct[productId]) {
      await loadVariantsForProduct(productId);
    }
  };

  const handleAdd = async (variant) => {
    setAddingId(variant.id);
    setFeedback(null);
    const qty = pricingMode === 'B2B' ? variant.minB2bQty || 10 : 1;
    try {
      const updated = await addCartItem(variant.id, qty, auth);
      setCart(updated);
      setFeedback({ type: 'success', text: `Added ${qty} x ${variant.sku} to cart.` });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setAddingId(null);
    }
  };

  const cartItems = cart?.items || [];
  const itemCount = cartItems.reduce((sum, item) => sum + (item.quantity || 0), 0);
  const getUnitPrice = (v = {}) => {
    const useBulk = pricingMode === 'B2B' && v.b2bBulkPrice != null;
    return Number(useBulk ? v.b2bBulkPrice : v.retailPrice || 0);
  };
  const subtotal = cartItems.reduce(
    (sum, item) => sum + getUnitPrice(item.variant) * (item.quantity || 0),
    0
  );

  return (
    <>
      <section className="lt-card">
        <div className="lt-toolbar" style={{ marginBottom: '12px' }}>
          <div>
            <h2>Storefront Filters</h2>
            <p className="lt-subtitle">Filter active garments and switch between B2C retail and B2B bulk pricing.</p>
          </div>

          <div className="lt-segmented" role="group" aria-label="Pricing mode">
            <button
              type="button"
              className={pricingMode === 'B2C' ? 'active' : ''}
              onClick={() => setPricingMode('B2C')}
            >
              B2C Retail
            </button>
            <button
              type="button"
              className={pricingMode === 'B2B' ? 'active' : ''}
              onClick={() => setPricingMode('B2B')}
            >
              B2B Bulk (MOQ)
            </button>
          </div>
        </div>

        <div className="lt-filters">
          <div className="lt-field">
            <label htmlFor="lt-filter-category">Category</label>
            <select
              id="lt-filter-category"
              className="lt-select"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
            >
              <option value="">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          <div className="lt-field">
            <label htmlFor="lt-filter-gender">Gender</label>
            <select
              id="lt-filter-gender"
              className="lt-select"
              value={genderGroup}
              onChange={(e) => setGenderGroup(e.target.value)}
            >
              <option value="">All</option>
              <option value="BOYS">Boys</option>
              <option value="GIRLS">Girls</option>
              <option value="UNISEX">Unisex</option>
            </select>
          </div>

          <div className="lt-field">
            <label htmlFor="lt-filter-search">Search</label>
            <input
              id="lt-filter-search"
              type="text"
              className="lt-input"
              placeholder="Search garment name..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
        </div>
      </section>

      {feedback && (
        <div className={`lt-alert ${feedback.type}`}>{feedback.text}</div>
      )}

      <div className="lt-grid-65-35">
        <section className="lt-card">
          <div className="lt-card-header">
            <h3>Catalog &amp; Variants</h3>
            <span className="lt-subtitle">{products.length} products</span>
          </div>

          <div className="lt-table-wrap">
            <table className="lt-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Garment</th>
                  <th>Price</th>
                  <th>Stock</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {loading && (
                  <tr>
                    <td colSpan="5" className="lt-empty">
                      Loading catalog...
                    </td>
                  </tr>
                )}
                {!loading && products.length === 0 && (
                  <tr>
                    <td colSpan="5" className="lt-empty">
                      No active products found. Add categories, products, and variants in Admin Stock.
                    </td>
                  </tr>
                )}
                {!loading &&
                  products.map((product) => {
                    const variants = variantsByProduct[product.id] || [];
                    const isExpanded = !!expandedProductIds[product.id];

                    return (
                      <Fragment key={product.id}>
                        <tr
                          className="lt-row-clickable"
                          onClick={() => toggleProduct(product.id)}
                        >
                          <td className="lt-mono">PRD-{product.id}</td>
                          <td colSpan="3">
                            <div className="lt-item-title">{product.name}</div>
                            <div className="lt-item-sub">
                              {product.category?.name || 'UNCATEGORIZED'} · {product.fabric || product.genderGroup}
                            </div>
                          </td>
                          <td style={{ textAlign: 'right' }}>
                            <span className="lt-subtitle">
                              {isExpanded ? 'Hide SKUs' : 'Show SKUs'}
                            </span>
                          </td>
                        </tr>

                        {isExpanded &&
                          variants.map((variant) => {
                            const inv = inventoryByVariant[variant.id];
                            const available = inv?.availableQuantity;
                            const threshold = inv?.lowStockThreshold ?? 5;
                            const isOut = available !== undefined && available <= 0;
                            const isLow = available !== undefined && available > 0 && available <= threshold;
                            const price =
                              pricingMode === 'B2B' && variant.b2bBulkPrice != null
                                ? variant.b2bBulkPrice
                                : variant.retailPrice;

                            return (
                              <tr key={variant.id}>
                                <td className="lt-mono">{variant.sku}</td>
                                <td>
                                  <div className="lt-item-title">
                                    {product.name} — {variant.size}, {variant.color}
                                  </div>
                                  <div className="lt-item-sub">
                                    {product.category?.name || 'UNCATEGORIZED'} · {product.fabric || product.genderGroup}
                                  </div>
                                </td>
                                <td className="lt-num">
                                  <div>{formatInr(price)}</div>
                                  {pricingMode === 'B2B' && (
                                    <div className="lt-item-sub">MOQ {variant.minB2bQty || 10}</div>
                                  )}
                                </td>
                                <td>
                                  {available === undefined ? (
                                    <span className="lt-pill amber">UNSET</span>
                                  ) : isOut ? (
                                    <span className="lt-pill red lt-num">0</span>
                                  ) : isLow ? (
                                    <span className="lt-pill amber lt-num">LOW ({available})</span>
                                  ) : (
                                    <span className="lt-pill green lt-num">{available}</span>
                                  )}
                                </td>
                                <td>
                                  <button
                                    type="button"
                                    className="lt-btn"
                                    disabled={addingId === variant.id || isOut}
                                    onClick={() => handleAdd(variant)}
                                  >
                                    {addingId === variant.id ? 'Adding' : 'Add'}
                                  </button>
                                </td>
                              </tr>
                            );
                          })}
                      </Fragment>
                    );
                  })}
              </tbody>
            </table>
          </div>
        </section>

        <aside className="lt-card">
          <div className="lt-card-header">
            <h3>Cart Summary</h3>
            <span className="lt-num">{itemCount} items</span>
          </div>

          <div className="lt-summary-row">
            <span>User ID</span>
            <strong className="lt-mono">{auth.userId || '1'}</strong>
          </div>
          <div className="lt-summary-row">
            <span>Pricing Tier</span>
            <strong>{pricingMode === 'B2B' ? 'B2B Bulk (MOQ)' : 'B2C Retail'}</strong>
          </div>

          {cartItems.length > 0 && (
            <ul className="lt-mini-list">
              {cartItems.map((item) => (
                <li key={item.id}>
                  <span className="lt-mono">
                    {item.variant?.sku || `#${item.variant?.id}`} x {item.quantity}
                  </span>
                  <span className="lt-num">
                    {formatInr(getUnitPrice(item.variant) * (item.quantity || 0))}
                  </span>
                </li>
              ))}
            </ul>
          )}

          <hr className="lt-divider" />

          <div className="lt-total-row">
            <span>Subtotal</span>
            <span className="lt-num">{formatInr(subtotal)}</span>
          </div>

          <button type="button" className="lt-btn full" onClick={onOpenCart}>
            Open Cart
          </button>
        </aside>
      </div>
    </>
  );
}
