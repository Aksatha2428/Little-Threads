import { useState } from 'react';
import { BillingCheckoutPage, InvoiceTrackingPage } from './features/billing';

type BillingTab = 'checkout' | 'tracking';

export function App() {
  const [activeTab, setActiveTab] = useState<BillingTab>('checkout');
  const [token, setToken] = useState('');

  return (
    <div className="lt-shell">
      <header className="lt-header">
        <div>
          <h1 className="lt-brand">Little Threads</h1>
          <p className="lt-brand-sub">Parent Billing, GST Invoices &amp; Order Payments</p>
        </div>

        <nav className="lt-nav" aria-label="Billing views">
          <button
            type="button"
            className={`lt-tab ${activeTab === 'checkout' ? 'lt-tab-active' : ''}`}
            onClick={() => setActiveTab('checkout')}
          >
            Billing Checkout
          </button>
          <button
            type="button"
            className={`lt-tab ${activeTab === 'tracking' ? 'lt-tab-active' : ''}`}
            onClick={() => setActiveTab('tracking')}
          >
            Invoice &amp; Payment Tracking
          </button>
        </nav>
      </header>

      <div className="lt-auth-bar">
        <label htmlFor="lt-jwt-token" className="lt-field-label">
          Bearer Token
        </label>
        <input
          id="lt-jwt-token"
          type="password"
          className="lt-input"
          placeholder="Paste OAuth2 JWT for /api/v1/billing requests"
          value={token}
          onChange={(e) => setToken(e.target.value)}
        />
      </div>

      <main>
        {activeTab === 'checkout' ? (
          <BillingCheckoutPage token={token} />
        ) : (
          <InvoiceTrackingPage token={token} />
        )}
      </main>
    </div>
  );
}

export default App;
