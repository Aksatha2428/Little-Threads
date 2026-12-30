import { useCallback, useEffect, useState } from 'react';
import {
  createCategory,
  createProduct,
  createVariant,
  getCategories,
  getInventoryByVariant,
  getLowStockInventory,
  getProducts,
  getVariantsByProduct,
  updateInventory,
} from './api/catalogApi.js';

export default function AdminStockTab({ auth, onDataChanged }) {
  const [viewMode, setViewMode] = useState('all');
  const [stockRows, setStockRows] = useState([]);
  const [lowStockCount, setLowStockCount] = useState(0);
  const [edits, setEdits] = useState({});
  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [formTab, setFormTab] = useState('category');
  const [savingId, setSavingId] = useState(null);
  const [feedback, setFeedback] = useState(null);

  const [catForm, setCatForm] = useState({ name: '', slug: '', description: '' });
  const [prodForm, setProdForm] = useState({
    categoryId: '',
    name: '',
    description: '',
    brand: '',
    fabric: '',
    genderGroup: 'BOYS',
    isActive: true,
  });
  const [varForm, setVarForm] = useState({
    productId: '',
    sku: '',
    size: '4-5Y',
    color: '',
    retailPrice: '',
    b2bBulkPrice: '',
    minB2bQty: '10',
    imageUrl: '',
  });

  const initEdits = (rows) => {
    const next = {};
    rows.forEach((r) => {
      if (r.variant?.id != null) {
        next[r.variant.id] = {
          availableQuantity: String(r.availableQuantity),
          lowStockThreshold: String(r.lowStockThreshold),
        };
      }
    });
    setEdits(next);
  };

  const loadAdminData = useCallback(async () => {
    try {
      const [cats, prods, lowItems] = await Promise.all([
        getCategories(auth),
        getProducts({}, auth),
        getLowStockInventory(auth).catch(() => []),
      ]);
      setCategories(Array.isArray(cats) ? cats : []);
      setProducts(Array.isArray(prods) ? prods : []);
      setLowStockCount(Array.isArray(lowItems) ? lowItems.length : 0);

      if (viewMode === 'low') {
        const mapped = (lowItems || []).map((inv) => ({
          variant: inv.variant,
          productName: inv.variant?.product?.name || '',
          availableQuantity: inv.availableQuantity ?? 0,
          reservedQuantity: inv.reservedQuantity ?? 0,
          lowStockThreshold: inv.lowStockThreshold ?? 5,
        }));
        setStockRows(mapped);
        initEdits(mapped);
      } else {
        const variantGroups = await Promise.all(
          (prods || []).map(async (p) => {
            const variants = await getVariantsByProduct(p.id, auth).catch(() => []);
            return (variants || []).map((v) => ({ variant: v, productName: p.name }));
          })
        );
        const flat = variantGroups.flat();
        const invList = await Promise.all(
          flat.map(async ({ variant, productName }) => {
            const inv = await getInventoryByVariant(variant.id, auth).catch(() => null);
            return {
              variant,
              productName,
              availableQuantity: inv?.availableQuantity ?? 0,
              reservedQuantity: inv?.reservedQuantity ?? 0,
              lowStockThreshold: inv?.lowStockThreshold ?? 5,
            };
          })
        );
        setStockRows(invList);
        initEdits(invList);
      }
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  }, [auth.bearerToken, viewMode]);

  useEffect(() => {
    loadAdminData();
  }, [loadAdminData]);

  const handleSaveStock = async (row) => {
    const variantId = row.variant?.id;
    if (!variantId) return;
    const draft = edits[variantId] || {};
    setSavingId(variantId);
    setFeedback(null);
    try {
      await updateInventory(
        variantId,
        {
          availableQuantity: Number(draft.availableQuantity ?? row.availableQuantity),
          reservedQuantity: row.reservedQuantity ?? 0,
          lowStockThreshold: Number(draft.lowStockThreshold ?? row.lowStockThreshold),
        },
        auth
      );
      setFeedback({ type: 'success', text: `Saved stock for ${row.variant.sku}.` });
      await loadAdminData();
      onDataChanged?.();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setSavingId(null);
    }
  };

  const handleCreateCategory = async (e) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await createCategory(catForm, auth);
      setCatForm({ name: '', slug: '', description: '' });
      setFeedback({ type: 'success', text: 'Category created.' });
      await loadAdminData();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await createProduct(
        {
          categoryId: Number(prodForm.categoryId),
          name: prodForm.name,
          description: prodForm.description,
          brand: prodForm.brand,
          fabric: prodForm.fabric,
          genderGroup: prodForm.genderGroup,
          isActive: prodForm.isActive,
        },
        auth
      );
      setProdForm({
        categoryId: '',
        name: '',
        description: '',
        brand: '',
        fabric: '',
        genderGroup: 'BOYS',
        isActive: true,
      });
      setFeedback({ type: 'success', text: 'Product created.' });
      await loadAdminData();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  const handleCreateVariant = async (e) => {
    e.preventDefault();
    setFeedback(null);
    try {
      const productId = Number(varForm.productId);
      await createVariant(
        productId,
        {
          productId,
          sku: varForm.sku,
          size: varForm.size,
          color: varForm.color,
          retailPrice: Number(varForm.retailPrice),
          b2bBulkPrice: varForm.b2bBulkPrice ? Number(varForm.b2bBulkPrice) : null,
          minB2bQty: varForm.minB2bQty ? Number(varForm.minB2bQty) : 10,
          imageUrl: varForm.imageUrl || null,
        },
        auth
      );
      setVarForm({
        productId: '',
        sku: '',
        size: '4-5Y',
        color: '',
        retailPrice: '',
        b2bBulkPrice: '',
        minB2bQty: '10',
        imageUrl: '',
      });
      setFeedback({ type: 'success', text: 'Variant created.' });
      await loadAdminData();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  return (
    <>
      <section className="lt-card">
        <div className="lt-toolbar">
          <div className="lt-title-row">
            <h2>Inventory &amp; Catalog Admin</h2>
            <span className="lt-pill amber lt-num">
              Low Stock Alerts ({lowStockCount})
            </span>
          </div>

          <div className="lt-segmented" role="group" aria-label="Inventory filter">
            <button
              type="button"
              className={viewMode === 'all' ? 'active' : ''}
              onClick={() => setViewMode('all')}
            >
              All Inventory
            </button>
            <button
              type="button"
              className={viewMode === 'low' ? 'active' : ''}
              onClick={() => setViewMode('low')}
            >
              Low Stock Only
            </button>
          </div>
        </div>
      </section>

      {feedback && (
        <div className={`lt-alert ${feedback.type}`}>{feedback.text}</div>
      )}

      <div className="lt-grid-60-40">
        <section className="lt-card">
          <div className="lt-card-header">
            <h3>Inventory Levels</h3>
            <span className="lt-subtitle lt-num">{stockRows.length} SKUs</span>
          </div>

          <div className="lt-table-wrap">
            <table className="lt-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Product</th>
                  <th>On Hand</th>
                  <th>Reserved</th>
                  <th>Available</th>
                  <th>Threshold</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {stockRows.length === 0 && (
                  <tr>
                    <td colSpan="7" className="lt-empty">
                      No inventory rows found.
                    </td>
                  </tr>
                )}
                {stockRows.map((row) => {
                  const vid = row.variant?.id;
                  const draft = edits[vid] || {};
                  const onHand = (row.availableQuantity ?? 0) + (row.reservedQuantity ?? 0);

                  return (
                    <tr key={vid}>
                      <td className="lt-mono">{row.variant?.sku || `#${vid}`}</td>
                      <td>{row.productName || row.variant?.size || '-'}</td>
                      <td className="lt-num">{onHand}</td>
                      <td className="lt-num">{row.reservedQuantity}</td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          className="lt-input lt-num"
                          style={{ width: '74px' }}
                          value={draft.availableQuantity ?? row.availableQuantity}
                          onChange={(e) =>
                            setEdits((prev) => ({
                              ...prev,
                              [vid]: { ...prev[vid], availableQuantity: e.target.value },
                            }))
                          }
                        />
                      </td>
                      <td className="lt-num">{row.lowStockThreshold}</td>
                      <td>
                        <button
                          type="button"
                          className="lt-btn"
                          disabled={savingId === vid}
                          onClick={() => handleSaveStock(row)}
                        >
                          {savingId === vid ? 'Saving' : 'Save'}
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
            <h3>Manage Catalog</h3>
          </div>

          <div className="lt-segmented" style={{ marginBottom: '12px', width: '100%' }}>
            <button
              type="button"
              style={{ flex: 1 }}
              className={formTab === 'category' ? 'active' : ''}
              onClick={() => setFormTab('category')}
            >
              Category
            </button>
            <button
              type="button"
              style={{ flex: 1 }}
              className={formTab === 'product' ? 'active' : ''}
              onClick={() => setFormTab('product')}
            >
              Product
            </button>
            <button
              type="button"
              style={{ flex: 1 }}
              className={formTab === 'variant' ? 'active' : ''}
              onClick={() => setFormTab('variant')}
            >
              Variant
            </button>
          </div>

          {formTab === 'category' && (
            <form className="lt-form-grid" onSubmit={handleCreateCategory}>
              <div className="lt-field">
                <label>Name</label>
                <input
                  className="lt-input"
                  required
                  value={catForm.name}
                  onChange={(e) => setCatForm({ ...catForm, name: e.target.value })}
                />
              </div>
              <div className="lt-field">
                <label>Slug</label>
                <input
                  className="lt-input lt-mono"
                  required
                  value={catForm.slug}
                  onChange={(e) => setCatForm({ ...catForm, slug: e.target.value })}
                />
              </div>
              <div className="lt-field">
                <label>Description</label>
                <textarea
                  className="lt-textarea"
                  rows="2"
                  value={catForm.description}
                  onChange={(e) => setCatForm({ ...catForm, description: e.target.value })}
                />
              </div>
              <button type="submit" className="lt-btn full">
                Save Category
              </button>
            </form>
          )}

          {formTab === 'product' && (
            <form className="lt-form-grid" onSubmit={handleCreateProduct}>
              <div className="lt-field">
                <label>Category</label>
                <select
                  className="lt-select"
                  required
                  value={prodForm.categoryId}
                  onChange={(e) => setProdForm({ ...prodForm, categoryId: e.target.value })}
                >
                  <option value="">Select category...</option>
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>
              <div className="lt-field">
                <label>Name</label>
                <input
                  className="lt-input"
                  required
                  value={prodForm.name}
                  onChange={(e) => setProdForm({ ...prodForm, name: e.target.value })}
                />
              </div>
              <div className="lt-field">
                <label>Description</label>
                <textarea
                  className="lt-textarea"
                  rows="2"
                  value={prodForm.description}
                  onChange={(e) => setProdForm({ ...prodForm, description: e.target.value })}
                />
              </div>
              <div className="lt-form-row">
                <div className="lt-field">
                  <label>Brand</label>
                  <input
                    className="lt-input"
                    value={prodForm.brand}
                    onChange={(e) => setProdForm({ ...prodForm, brand: e.target.value })}
                  />
                </div>
                <div className="lt-field">
                  <label>Fabric</label>
                  <input
                    className="lt-input"
                    value={prodForm.fabric}
                    onChange={(e) => setProdForm({ ...prodForm, fabric: e.target.value })}
                  />
                </div>
              </div>
              <div className="lt-field">
                <label>Gender Group</label>
                <select
                  className="lt-select"
                  value={prodForm.genderGroup}
                  onChange={(e) => setProdForm({ ...prodForm, genderGroup: e.target.value })}
                >
                  <option value="BOYS">BOYS</option>
                  <option value="GIRLS">GIRLS</option>
                  <option value="UNISEX">UNISEX</option>
                </select>
              </div>
              <button type="submit" className="lt-btn full">
                Save Product
              </button>
            </form>
          )}

          {formTab === 'variant' && (
            <form className="lt-form-grid" onSubmit={handleCreateVariant}>
              <div className="lt-field">
                <label>Product</label>
                <select
                  className="lt-select"
                  required
                  value={varForm.productId}
                  onChange={(e) => setVarForm({ ...varForm, productId: e.target.value })}
                >
                  <option value="">Select product...</option>
                  {products.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name}
                    </option>
                  ))}
                </select>
              </div>
              <div className="lt-field">
                <label>SKU</label>
                <input
                  className="lt-input lt-mono"
                  required
                  value={varForm.sku}
                  onChange={(e) => setVarForm({ ...varForm, sku: e.target.value })}
                />
              </div>
              <div className="lt-form-row">
                <div className="lt-field">
                  <label>Size</label>
                  <input
                    className="lt-input"
                    required
                    value={varForm.size}
                    onChange={(e) => setVarForm({ ...varForm, size: e.target.value })}
                  />
                </div>
                <div className="lt-field">
                  <label>Color</label>
                  <input
                    className="lt-input"
                    required
                    value={varForm.color}
                    onChange={(e) => setVarForm({ ...varForm, color: e.target.value })}
                  />
                </div>
              </div>
              <div className="lt-form-row">
                <div className="lt-field">
                  <label>Retail Price (₹)</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    className="lt-input lt-num"
                    required
                    value={varForm.retailPrice}
                    onChange={(e) => setVarForm({ ...varForm, retailPrice: e.target.value })}
                  />
                </div>
                <div className="lt-field">
                  <label>B2B Bulk Price (₹)</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    className="lt-input lt-num"
                    value={varForm.b2bBulkPrice}
                    onChange={(e) => setVarForm({ ...varForm, b2bBulkPrice: e.target.value })}
                  />
                </div>
              </div>
              <div className="lt-form-row">
                <div className="lt-field">
                  <label>Min B2B Qty</label>
                  <input
                    type="number"
                    min="1"
                    className="lt-input lt-num"
                    value={varForm.minB2bQty}
                    onChange={(e) => setVarForm({ ...varForm, minB2bQty: e.target.value })}
                  />
                </div>
                <div className="lt-field">
                  <label>Image URL</label>
                  <input
                    className="lt-input"
                    value={varForm.imageUrl}
                    onChange={(e) => setVarForm({ ...varForm, imageUrl: e.target.value })}
                  />
                </div>
              </div>
              <button type="submit" className="lt-btn full">
                Save Variant
              </button>
            </form>
          )}
        </aside>
      </div>
    </>
  );
}
