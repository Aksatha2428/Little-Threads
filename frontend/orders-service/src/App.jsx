import { useState } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { getUserSession, setUserSession } from './api/apiClient';
import Navbar from './components/Navbar';
import CatalogCheckoutPage from './pages/CatalogCheckoutPage';
import OrderDetailPage from './pages/OrderDetailPage';
import OrdersListPage from './pages/OrdersListPage';
import RfqCreatePage from './pages/RfqCreatePage';
import RfqDetailPage from './pages/RfqDetailPage';
import RfqListPage from './pages/RfqListPage';

export default function App() {
  const [session, setSessionState] = useState(() => getUserSession());

  const handleUpdateSession = (nextSession) => {
    setUserSession(nextSession);
    setSessionState(getUserSession());
  };

  return (
    <BrowserRouter>
      <div className="app-shell">
        <Navbar session={session} onUpdateSession={handleUpdateSession} />
        <main className="main-container">
          <Routes>
            <Route path="/" element={<CatalogCheckoutPage session={session} />} />
            <Route path="/orders" element={<OrdersListPage session={session} />} />
            <Route path="/orders/:orderId" element={<OrderDetailPage session={session} />} />
            <Route path="/rfqs" element={<RfqListPage session={session} />} />
            <Route path="/rfqs/new" element={<RfqCreatePage session={session} />} />
            <Route path="/rfqs/:rfqId" element={<RfqDetailPage session={session} />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  );
}
