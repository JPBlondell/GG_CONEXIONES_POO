import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { getInitials } from '../utils/format';
import { ChangePasswordModal } from './ChangePasswordModal';
import {
  IconBuilding,
  IconClose,
  IconDashboard,
  IconFolderDoc,
  IconKey,
  IconLink,
  IconLogout,
  IconMenu,
  IconUsers,
} from './Icons';

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Resumen', icon: IconDashboard },
  { to: '/propiedades', label: 'Propiedades', icon: IconBuilding },
  { to: '/propietarios', label: 'Propietarios', icon: IconUsers },
  { to: '/asociaciones', label: 'Asociaciones', icon: IconLink },
  { to: '/expedientes', label: 'Expedientes', icon: IconFolderDoc },
];

export function AppLayout() {
  const { asesor, logout } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [pwdModalOpen, setPwdModalOpen] = useState(false);

  const handleLogout = () => {
    logout();
    toast.info('Sesión cerrada correctamente.');
    navigate('/login', { replace: true });
  };

  const fullName = asesor
    ? `${asesor.nombres || ''} ${asesor.apellidos || ''}`.trim() || 'Asesor'
    : 'Asesor';

  return (
    <div className="app-shell">
      {drawerOpen && (
        <div
          className="sidebar-backdrop"
          onClick={() => setDrawerOpen(false)}
          aria-hidden="true"
        />
      )}

      <aside className={`sidebar ${drawerOpen ? 'open' : ''}`} aria-label="Navegación principal">
        <div className="sidebar-brand">
          <img src="/logo_gg.png" alt="GG Conexiones" className="sidebar-logo" />
          <div className="sidebar-brand-text">
            <div className="sidebar-brand-title">GG Conexiones</div>
            <div className="sidebar-brand-sub">Gestión Inmobiliaria</div>
          </div>
        </div>

        <nav className="sidebar-nav">
          <div className="sidebar-section-label">Módulos</div>
          {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
              onClick={() => setDrawerOpen(false)}
            >
              <Icon />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="advisor-card">
            <div className="advisor-avatar">
              {getInitials(asesor?.nombres, asesor?.apellidos)}
            </div>
            <div className="advisor-info">
              <div className="advisor-name" title={fullName}>
                {fullName}
              </div>
              <div className="advisor-email" title={asesor?.correo || ''}>
                {asesor?.correo || 'Asesor conectado'}
              </div>
            </div>
          </div>

          <div className="sidebar-actions">
            <button
              type="button"
              className="sidebar-action-btn"
              onClick={() => {
                setDrawerOpen(false);
                setPwdModalOpen(true);
              }}
            >
              <IconKey />
              <span>Cambiar contraseña</span>
            </button>
            <button
              type="button"
              className="sidebar-action-btn logout"
              onClick={handleLogout}
            >
              <IconLogout />
              <span>Cerrar sesión</span>
            </button>
          </div>
        </div>
      </aside>

      <div className="main-area">
        <header className="mobile-topbar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <img
              src="/logo_gg.png"
              alt="GG Conexiones"
              style={{
                width: 34,
                height: 34,
                borderRadius: 8,
                background: '#FFFFFF',
                padding: 3,
                objectFit: 'contain',
              }}
            />
            <div>
              <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 14 }}>
                GG Conexiones
              </div>
              <div style={{ fontSize: 11, color: '#FFC366' }}>{fullName}</div>
            </div>
          </div>

          <button
            type="button"
            className="mobile-menu-btn"
            onClick={() => setDrawerOpen((v) => !v)}
            aria-label={drawerOpen ? 'Cerrar menú' : 'Abrir menú'}
          >
            {drawerOpen ? <IconClose width="20" height="20" /> : <IconMenu width="20" height="20" />}
          </button>
        </header>

        <main className="page-container">
          <Outlet />
        </main>
      </div>

      <ChangePasswordModal open={pwdModalOpen} onClose={() => setPwdModalOpen(false)} />
    </div>
  );
}
