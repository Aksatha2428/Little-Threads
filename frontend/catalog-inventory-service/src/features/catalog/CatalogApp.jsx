import { useCallback, useEffect, useState } from 'react';
import { getCart } from './api/catalogApi.js';
import AdminStockTab from './AdminStockTab.jsx';
import CartTab from './CartTab.jsx';
import StorefrontTab from './StorefrontTab.jsx';
import './catalog.css';

const TABS = [
  { id: 'storefront', label: 'Storefront' },
  { id: 'cart', label: 'Shopping Cart' },
  { id: 'admin', label: 'Admin Stock' },
];

export default function CatalogApp() {
  const [activeTab, setActiveTab] = useState('storefront');
  const [bearerToken, setBearerToken] = useState('');
  const [userId, setUserId] = useState('1');
  const [pricingMode, setPricingMode] = useState('B2C');
  const [cart, setCart] = useState(null);
  const [connected, setConnected] = useState(false);

  const auth = { bearerToken, userId };

  const refreshCart = useCallback(async () => {
    try {
      const data = await getCart({ bearerToken, userId });
      setCart(data);
      setConnected(true);
    } catch {
      setConnected(false);
    }
  }, [bearerToken, userId]);

  useEffect(() => {
    refreshCart();
  }, [refreshCart]);

  const itemCount = (cart?.items || []).reduce((sum, item) => sum + (item.quantity || 0), 0);

  return (
    <div className="lt-shell">
      <header className="lt-header">
        <div className="lt-brand">
          <h1>Little Threads</h1>
          <p>Catalog, Storefront &amp; Inventory</p>
        </div>

        <nav className="lt-tabs" aria-label="Catalog sections">
          {TABS.map((tab) => (
            <button
              key={tab.id}
              type="button"
              className={`lt-tab ${activeTab === tab.id ? 'active' : ''}`}
              onClick={() => setActiveTab(tab.id)}
            >
              {tab.id === 'cart' && itemCount > 0 ? `${tab.label} (${itemCount})` : tab.label}
            </button>
          ))}
        </nav>
      </header>

      <section className="lt-card">
        <div className="lt-auth-bar">
          <div className="lt-field">
            <label htmlFor="lt-bearer-token">Bearer Token</label>
            <input
              id="lt-bearer-token"
              type="text"
              className="lt-input lt-mono"
              placeholder="Optional JWT token..."
              value={bearerToken}
              onChange={(e) => setBearerToken(e.target.value)}
            />
          </div>
          <div className="lt-field">
            <label htmlFor="lt-user-id">User ID</label>
            <input
              id="lt-user-id"
              type="text"
              className="lt-input lt-mono"
              placeholder="1"
              value={userId}
              onChange={(e) => setUserId(e.target.value)}
            />
          </div>
          <div className={`lt-status-text ${connected ? 'online' : 'offline'}`}>
            {connected ? 'API Connected' : 'API Offline'}
          </div>
        </div>
      </section>

      {activeTab === 'storefront' && (
        <StorefrontTab
          auth={auth}
          pricingMode={pricingMode}
          setPricingMode={setPricingMode}
          cart={cart}
          setCart={setCart}
          setConnected={setConnected}
          onOpenCart={() => setActiveTab('cart')}
        />
      )}

      {activeTab === 'cart' && (
        <CartTab
          auth={auth}
          pricingMode={pricingMode}
          cart={cart}
          setCart={setCart}
          refreshCart={refreshCart}
        />
      )}

      {activeTab === 'admin' && (
        <AdminStockTab
          auth={auth}
          onDataChanged={refreshCart}
        />
      )}
    </div>
  );
}
