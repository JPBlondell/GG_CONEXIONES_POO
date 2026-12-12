import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from './components/AppLayout';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { AsociacionesPage } from './pages/AsociacionesPage';
import { DashboardPage } from './pages/DashboardPage';
import { ExpedientesPage } from './pages/ExpedientesPage';
import { LoginPage } from './pages/LoginPage';
import { PropiedadesPage } from './pages/PropiedadesPage';
import { PropietariosPage } from './pages/PropietariosPage';

function ProtectedRoute({ children }) {
  const { isAuthenticated, loading } = useAuth();

  if (loading) {
    return (
      <div className="loading-box" style={{ minHeight: '100vh' }}>
        <span className="spinner" />
        <span>Verificando sesión de GG Conexiones...</span>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return children;
}

export default function App() {
  return (
    <ToastProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<LoginPage />} />

            <Route
              element={
                <ProtectedRoute>
                  <AppLayout />
                </ProtectedRoute>
              }
            >
              <Route path="/" element={<Navigate to="/dashboard" replace />} />
              <Route path="/dashboard" element={<DashboardPage />} />
              <Route path="/propiedades" element={<PropiedadesPage />} />
              <Route path="/propietarios" element={<PropietariosPage />} />
              <Route path="/asociaciones" element={<AsociacionesPage />} />
              <Route path="/expedientes" element={<ExpedientesPage />} />
              <Route path="/expedientes/:idPropiedad" element={<ExpedientesPage />} />
            </Route>

            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
  );
}
