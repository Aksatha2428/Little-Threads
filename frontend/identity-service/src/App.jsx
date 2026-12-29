import { AuthProvider, useAuth } from './context/AuthContext';
import AuthCard from './components/AuthCard';
import Dashboard from './components/Dashboard';

function IdentityAppShell() {
  const { isAuthenticated, loading } = useAuth();

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <div className="rounded-xl border border-slate-200 bg-white px-6 py-4 text-sm font-medium text-slate-600 shadow-sm">
          Validating session...
        </div>
      </div>
    );
  }

  return (
    <main className="flex min-h-screen flex-col items-center justify-center px-4 py-10">
      {isAuthenticated ? <Dashboard /> : <AuthCard />}
    </main>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <IdentityAppShell />
    </AuthProvider>
  );
}
