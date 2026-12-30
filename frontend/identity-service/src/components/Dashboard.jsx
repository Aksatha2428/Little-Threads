import { useState } from 'react';
import {
  CheckCircle2,
  KeyRound,
  LogOut,
  ShieldAlert,
  ShieldCheck,
  UserCheck,
  UserPlus,
  Users,
  XCircle,
} from 'lucide-react';
import { authApi } from '../api/authApi';
import { useAuth } from '../context/AuthContext';

const ROLE_BADGE_STYLES = {
  B2C: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  B2B: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  ADMIN: 'bg-amber-50 text-amber-800 border-amber-200',
};

export default function Dashboard() {
  const { user, token, logout } = useAuth();

  const [validateStatus, setValidateStatus] = useState(null);
  const [rbacResults, setRbacResults] = useState({});
  const [usersList, setUsersList] = useState(null);
  const [usersError, setUsersError] = useState('');

  // Admin create-admin form
  const [adminEmail, setAdminEmail] = useState('');
  const [adminPassword, setAdminPassword] = useState('');
  const [adminCreateMsg, setAdminCreateMsg] = useState(null);

  const handleValidateToken = async () => {
    setValidateStatus({ loading: true });
    try {
      await authApi.validateToken(token);
      setValidateStatus({ ok: true, message: '200 OK — JWT signature is valid and active.' });
    } catch (err) {
      setValidateStatus({ ok: false, message: `${err.status || 'Error'} — ${err.message}` });
    }
  };

  const testEndpoint = async (key, fn) => {
    setRbacResults((prev) => ({ ...prev, [key]: { loading: true } }));
    try {
      const { status, data } = await fn(token);
      setRbacResults((prev) => ({
        ...prev,
        [key]: { ok: true, status, payload: data },
      }));
    } catch (err) {
      setRbacResults((prev) => ({
        ...prev,
        [key]: { ok: false, status: err.status || 500, message: err.message },
      }));
    }
  };

  const handleFetchUsers = async () => {
    setUsersError('');
    try {
      const { data } = await authApi.getAdminUsers(token);
      setUsersList(data);
    } catch (err) {
      setUsersList(null);
      setUsersError(`${err.status || 'Error'}: ${err.message}`);
    }
  };

  const handleCreateAdmin = async (e) => {
    e.preventDefault();
    setAdminCreateMsg(null);
    try {
      await authApi.registerAdmin(adminEmail.trim(), adminPassword, token);
      setAdminCreateMsg({ ok: true, text: `Admin account ${adminEmail.trim()} created (201 Created).` });
      setAdminEmail('');
      setAdminPassword('');
      handleFetchUsers();
    } catch (err) {
      setAdminCreateMsg({ ok: false, text: `${err.status || 'Error'}: ${err.message}` });
    }
  };

  return (
    <div className="mx-auto w-full max-w-5xl space-y-6">
      {/* Top Identity Header */}
      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:flex-row sm:items-center">
        <div className="flex items-start gap-4">
          <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-brand-600 text-white">
            <UserCheck className="h-6 w-6" />
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-lg font-bold text-slate-900">{user.email}</h1>
              <span
                className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                  ROLE_BADGE_STYLES[user.role] || 'border-slate-200 bg-slate-100 text-slate-700'
                }`}
              >
                ROLE_{user.role}
              </span>
            </div>
            <p className="mt-1 font-mono text-xs text-slate-500">User ID: {user.id}</p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={handleValidateToken}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 transition hover:bg-slate-50"
          >
            <KeyRound className="h-4 w-4 text-slate-500" />
            Validate JWT
          </button>
          <button
            type="button"
            onClick={logout}
            className="inline-flex items-center gap-2 rounded-xl bg-slate-900 px-4 py-2 text-xs font-semibold text-white transition hover:bg-slate-800"
          >
            <LogOut className="h-4 w-4" />
            Logout (Revoke JWT)
          </button>
        </div>
      </div>

      {/* Token Validation Feedback */}
      {validateStatus && !validateStatus.loading && (
        <div
          className={`flex items-center gap-2.5 rounded-xl border px-4 py-3 text-sm ${
            validateStatus.ok
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-red-200 bg-red-50 text-red-700'
          }`}
        >
          {validateStatus.ok ? (
            <CheckCircle2 className="h-4 w-4 shrink-0" />
          ) : (
            <XCircle className="h-4 w-4 shrink-0" />
          )}
          <span>{validateStatus.message}</span>
        </div>
      )}

      {/* Role-Based Access Control (RBAC) Endpoint Tester */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="mb-4 flex items-center gap-2">
          <ShieldCheck className="h-5 w-5 text-brand-600" />
          <h2 className="text-base font-bold text-slate-900">
            Role-Based Access Control (RBAC) Verification
          </h2>
        </div>
        <p className="mb-5 text-sm text-slate-500">
          Test live authorization against <code className="rounded bg-slate-100 px-1.5 py-0.5 text-xs">identity-service</code>.
          Only endpoints matching <span className="font-semibold text-slate-700">ROLE_{user.role}</span> return 200 OK; others return 403 Forbidden.
        </p>

        <div className="grid gap-4 md:grid-cols-3">
          <RbacTestCard
            title="B2C Profile"
            endpoint="GET /b2c/profile"
            requiredRole="B2C"
            result={rbacResults.b2c}
            onTest={() => testEndpoint('b2c', authApi.getB2CProfile)}
          />
          <RbacTestCard
            title="B2B Dashboard"
            endpoint="GET /b2b/dashboard"
            requiredRole="B2B"
            result={rbacResults.b2b}
            onTest={() => testEndpoint('b2b', authApi.getB2BDashboard)}
          />
          <RbacTestCard
            title="Admin Users"
            endpoint="GET /admin/users"
            requiredRole="ADMIN"
            result={rbacResults.admin}
            onTest={() => testEndpoint('admin', authApi.getAdminUsers)}
          />
        </div>
      </div>

      {/* Admin Management Section */}
      {user.role === 'ADMIN' && (
        <div className="grid gap-6 lg:grid-cols-2">
          {/* Users Table */}
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <div className="mb-4 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Users className="h-5 w-5 text-brand-600" />
                <h3 className="text-base font-bold text-slate-900">Registered Users</h3>
              </div>
              <button
                type="button"
                onClick={handleFetchUsers}
                className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
              >
                Load Users
              </button>
            </div>

            {usersError && (
              <p className="mb-3 rounded-lg bg-red-50 px-3 py-2 text-xs text-red-700">{usersError}</p>
            )}

            {usersList ? (
              <div className="max-h-64 overflow-y-auto rounded-xl border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-50 text-slate-500">
                    <tr>
                      <th className="px-3 py-2 font-semibold">Email</th>
                      <th className="px-3 py-2 font-semibold">Role</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {usersList.map((u) => (
                      <tr key={u.id}>
                        <td className="px-3 py-2 font-medium text-slate-800">{u.email}</td>
                        <td className="px-3 py-2">
                          <span
                            className={`inline-flex rounded-full border px-2 py-0.5 text-[11px] font-semibold ${
                              ROLE_BADGE_STYLES[u.role] || 'border-slate-200 bg-slate-100 text-slate-700'
                            }`}
                          >
                            {u.role}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <p className="text-xs text-slate-500">Click &ldquo;Load Users&rdquo; to query GET /admin/users.</p>
            )}
          </div>

          {/* Create Admin Form */}
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <div className="mb-4 flex items-center gap-2">
              <UserPlus className="h-5 w-5 text-brand-600" />
              <h3 className="text-base font-bold text-slate-900">Create Admin Account</h3>
            </div>
            <form onSubmit={handleCreateAdmin} className="space-y-3">
              <input
                type="email"
                required
                value={adminEmail}
                onChange={(e) => setAdminEmail(e.target.value)}
                placeholder="new-admin@littlethreads.com"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
              />
              <input
                type="password"
                required
                minLength={8}
                value={adminPassword}
                onChange={(e) => setAdminPassword(e.target.value)}
                placeholder="Password (min 8 chars)"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
              />
              <button
                type="submit"
                className="w-full rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
              >
                Register Admin
              </button>
            </form>
            {adminCreateMsg && (
              <p
                className={`mt-3 rounded-lg px-3 py-2 text-xs ${
                  adminCreateMsg.ok ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
                }`}
              >
                {adminCreateMsg.text}
              </p>
            )}
          </div>
        </div>
      )}

      {/* Active JWT Preview */}
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <p className="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-500">
          Active Bearer JWT
        </p>
        <p className="break-all rounded-xl bg-slate-900 p-3 font-mono text-xs text-emerald-300">
          {token}
        </p>
      </div>
    </div>
  );
}

function RbacTestCard({ title, endpoint, requiredRole, result, onTest }) {
  return (
    <div className="flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-4">
      <div>
        <div className="flex items-center justify-between gap-2">
          <h3 className="text-sm font-bold text-slate-900">{title}</h3>
          <span className="rounded bg-slate-200 px-2 py-0.5 text-[11px] font-semibold text-slate-700">
            {requiredRole}
          </span>
        </div>
        <p className="mt-1 font-mono text-xs text-slate-500">{endpoint}</p>
      </div>

      <div className="mt-4 space-y-2.5">
        <button
          type="button"
          onClick={onTest}
          className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
        >
          {result?.loading ? 'Testing...' : 'Test Access'}
        </button>

        {result && !result.loading && (
          <div
            className={`rounded-lg border p-2.5 text-xs ${
              result.ok
                ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                : 'border-amber-200 bg-amber-50 text-amber-800'
            }`}
          >
            <div className="mb-1 flex items-center gap-1.5 font-semibold">
              {result.ok ? (
                <CheckCircle2 className="h-3.5 w-3.5" />
              ) : (
                <ShieldAlert className="h-3.5 w-3.5" />
              )}
              <span>HTTP {result.status}</span>
            </div>
            <pre className="max-h-24 overflow-auto whitespace-pre-wrap break-all font-mono text-[11px]">
              {result.ok ? JSON.stringify(result.payload, null, 2) : result.message}
            </pre>
          </div>
        )}
      </div>
    </div>
  );
}
