import { NavLink } from 'react-router-dom';

export default function Navbar({ session, onUpdateSession }) {
  const handleChange = (field, value) => {
    onUpdateSession({ ...session, [field]: value });
  };

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <div className="brand">
          <span>Little-Threads</span>
          <span className="brand-tag">Orders &amp; RFQ</span>
        </div>

        <nav className="nav-links" aria-label="Main navigation">
          <NavLink to="/" end className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            Catalog &amp; Checkout
          </NavLink>
          <NavLink to="/orders" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            Orders
          </NavLink>
          <NavLink to="/rfqs" end className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            Custom RFQs
          </NavLink>
          <NavLink to="/rfqs/new" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            + New RFQ
          </NavLink>
        </nav>

        <div className="session-bar">
          <label htmlFor="header-user-id">User ID</label>
          <input
            id="header-user-id"
            type="text"
            value={session.userId}
            onChange={(e) => handleChange('userId', e.target.value)}
            placeholder="e.g. school-b2b-1"
            style={{ width: '125px' }}
          />
          <label htmlFor="header-user-role">Role</label>
          <select
            id="header-user-role"
            value={session.userRole}
            onChange={(e) => handleChange('userRole', e.target.value)}
          >
            <option value="B2C">B2C</option>
            <option value="B2B">B2B</option>
            <option value="ADMIN">ADMIN</option>
          </select>
          <button
            type="button"
            className="session-preset"
            onClick={() => onUpdateSession({ userId: 'cust-b2c-1', userRole: 'B2C' })}
          >
            B2C
          </button>
          <button
            type="button"
            className="session-preset"
            onClick={() => onUpdateSession({ userId: 'school-b2b-1', userRole: 'B2B' })}
          >
            B2B
          </button>
          <button
            type="button"
            className="session-preset"
            onClick={() => onUpdateSession({ userId: 'admin-1', userRole: 'ADMIN' })}
          >
            Admin
          </button>
        </div>
      </div>
    </header>
  );
}
