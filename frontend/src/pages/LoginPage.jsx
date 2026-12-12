import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { authApi } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

function ArchitecturalSilhouette() {
  return (
    <svg
      className="login-arch-art"
      viewBox="0 0 560 190"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="ggAmberLine" x1="0" y1="0" x2="560" y2="0" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#F59600" stopOpacity="0.15" />
          <stop offset="45%" stopColor="#F59600" stopOpacity="0.95" />
          <stop offset="100%" stopColor="#F59600" stopOpacity="0.2" />
        </linearGradient>
        <linearGradient id="towerFill" x1="0" y1="0" x2="0" y2="180" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.16" />
          <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.03" />
        </linearGradient>
      </defs>

      {/* Grid horizontal architectural baseline */}
      <line x1="0" y1="176" x2="560" y2="176" stroke="url(#ggAmberLine)" strokeWidth="2" />

      {/* Left residential block */}
      <rect x="24" y="102" width="66" height="74" rx="2" fill="url(#towerFill)" stroke="rgba(255,255,255,0.22)" />
      <path d="M36 116h12M58 116h20M36 132h12M58 132h20M36 148h12M58 148h20" stroke="rgba(255,255,255,0.35)" strokeWidth="2" />

      {/* Mid-left commercial tower */}
      <path d="M104 176V58l36-18v136H104Z" fill="url(#towerFill)" stroke="rgba(255,255,255,0.28)" />
      <path d="M140 40l32 14v122h-32V40Z" fill="rgba(255,255,255,0.06)" stroke="rgba(255,255,255,0.22)" />
      <path d="M116 74v86M128 68v92M152 64v96M162 70v90" stroke="rgba(255,255,255,0.2)" strokeWidth="1.5" />

      {/* Center flagship corporate tower */}
      <path d="M196 176V26l54-16 42 22v144H196Z" fill="url(#towerFill)" stroke="rgba(255,255,255,0.45)" strokeWidth="1.4" />
      <line x1="250" y1="10" x2="250" y2="176" stroke="#F59600" strokeOpacity="0.8" strokeWidth="1.5" />
      <path d="M210 44h28M210 60h28M210 76h28M210 92h28M210 108h28M210 124h28M210 140h28" stroke="rgba(255,255,255,0.42)" strokeWidth="2" />
      <path d="M260 50h22M260 66h22M260 82h22M260 98h22M260 114h22M260 130h22" stroke="#FFC366" strokeOpacity="0.55" strokeWidth="2" />

      {/* Modern cantilevered villa */}
      <path d="M312 176v-64h88v64h-88Z" fill="url(#towerFill)" stroke="rgba(255,255,255,0.28)" />
      <path d="M304 112h104v-16H326l-22 16Z" fill="rgba(245,150,0,0.22)" stroke="#F59600" strokeOpacity="0.65" />
      <rect x="330" y="130" width="26" height="46" fill="rgba(255,255,255,0.12)" stroke="rgba(255,255,255,0.3)" />
      <rect x="366" y="128" width="22" height="22" fill="rgba(255,255,255,0.12)" />

      {/* Right high-rise silhouette */}
      <rect x="424" y="54" width="58" height="122" rx="2" fill="url(#towerFill)" stroke="rgba(255,255,255,0.28)" />
      <path d="M434 72h38M434 88h38M434 104h38M434 120h38M434 136h38M434 152h38" stroke="rgba(255,255,255,0.28)" strokeWidth="2" />
      <rect x="492" y="92" width="44" height="84" rx="2" fill="rgba(255,255,255,0.06)" stroke="rgba(255,255,255,0.2)" />
    </svg>
  );
}

export function LoginPage() {
  const { isAuthenticated, login, registrar } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [tab, setTab] = useState('login'); // login | registro | recuperar
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [infoMessage, setInfoMessage] = useState('');

  const [loginForm, setLoginForm] = useState({ correo: '', contrasena: '' });
  const [regForm, setRegForm] = useState({
    nombres: '',
    apellidos: '',
    correo: '',
    telefono: '',
    contrasena: '',
  });
  const [recCorreo, setRecCorreo] = useState('');

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  const switchTab = (next) => {
    setTab(next);
    setError('');
    setInfoMessage('');
  };

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await login(loginForm.correo.trim(), loginForm.contrasena);
      toast.success(`Bienvenido, ${res.asesor?.nombres || 'Asesor'}.`);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err.message || 'Credenciales inválidas.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegistro = async (e) => {
    e.preventDefault();
    setError('');
    if (regForm.contrasena.length < 8) {
      setError('La contraseña debe tener al menos 8 caracteres.');
      return;
    }
    setSubmitting(true);
    try {
      const res = await registrar({
        nombres: regForm.nombres.trim(),
        apellidos: regForm.apellidos.trim(),
        correo: regForm.correo.trim(),
        telefono: regForm.telefono.trim(),
        contrasena: regForm.contrasena,
      });
      toast.success(`Cuenta creada para ${res.asesor?.nombres || 'Asesor'}.`);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err.message || 'No se pudo completar el registro.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRecuperar = async (e) => {
    e.preventDefault();
    setError('');
    setInfoMessage('');
    setSubmitting(true);
    try {
      const res = await authApi.recuperarContrasena(recCorreo.trim());
      const msg =
        res?.mensaje ||
        'Si el correo está registrado, recibirá instrucciones para restablecer su contraseña.';
      setInfoMessage(msg);
      toast.info(msg);
    } catch (err) {
      setError(err.message || 'No se pudo procesar la solicitud.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-shell">
      <section className="login-brand-panel">
        <div className="login-brand-top">
          <img src="/logo_gg.png" alt="Logo GG Conexiones" className="login-logo" />
          <div>
            <div
              style={{
                fontFamily: 'var(--font-heading)',
                fontWeight: 800,
                fontSize: 20,
                letterSpacing: '-0.02em',
              }}
            >
              GG Conexiones
            </div>
            <div
              style={{
                fontSize: 12,
                color: '#FFC366',
                fontWeight: 600,
                letterSpacing: '0.06em',
                textTransform: 'uppercase',
              }}
            >
              Inmobiliaria &amp; Control Documental
            </div>
          </div>
        </div>

        <div className="login-hero">
          <div className="login-hero-badge">Plataforma Corporativa Web</div>
          <h1>Gestión inmobiliaria y auditoría de expedientes en un solo lugar.</h1>
          <p>
            Administra tu cartera de propiedades, copropietarios naturales y jurídicos, porcentajes
            de participación y validación documental PDF con trazabilidad completa.
          </p>

          <div className="login-features">
            <div className="login-feature">
              <div className="login-feature-title">Expedientes PDF</div>
              <div className="login-feature-sub">Carga segura, auditoría y visor embebido</div>
            </div>
            <div className="login-feature">
              <div className="login-feature-title">Copropiedad 100%</div>
              <div className="login-feature-sub">Control exacto de participaciones</div>
            </div>
            <div className="login-feature">
              <div className="login-feature-title">Multiusuario</div>
              <div className="login-feature-sub">Cartera aislada por asesor JWT</div>
            </div>
          </div>
        </div>

        <ArchitecturalSilhouette />
      </section>

      <section className="login-form-panel">
        <div className="login-card">
          <div style={{ marginBottom: 20 }}>
            <h2 style={{ fontSize: 22, fontWeight: 800, color: 'var(--navy)' }}>
              {tab === 'login' && 'Acceso de Asesores'}
              {tab === 'registro' && 'Registrar Nuevo Asesor'}
              {tab === 'recuperar' && 'Recuperar Contraseña'}
            </h2>
            <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', marginTop: 4 }}>
              {tab === 'login' && 'Ingresa con tu correo corporativo y contraseña.'}
              {tab === 'registro' && 'Crea tu perfil de asesor para gestionar propiedades y expedientes.'}
              {tab === 'recuperar' && 'Enviaremos una clave temporal a tu correo registrado.'}
            </p>
          </div>

          <div className="login-tabs" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={tab === 'login'}
              className={`login-tab ${tab === 'login' ? 'active' : ''}`}
              onClick={() => switchTab('login')}
            >
              Iniciar Sesión
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={tab === 'registro'}
              className={`login-tab ${tab === 'registro' ? 'active' : ''}`}
              onClick={() => switchTab('registro')}
            >
              Registrar Asesor
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={tab === 'recuperar'}
              className={`login-tab ${tab === 'recuperar' ? 'active' : ''}`}
              onClick={() => switchTab('recuperar')}
            >
              Recuperar
            </button>
          </div>

          {error && (
            <div className="alert alert-danger" style={{ marginBottom: 16 }}>
              {error}
            </div>
          )}

          {infoMessage && (
            <div className="alert alert-success" style={{ marginBottom: 16 }}>
              {infoMessage}
            </div>
          )}

          {tab === 'login' && (
            <form onSubmit={handleLogin} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div className="form-field">
                <label className="form-label" htmlFor="login-correo">
                  Correo electrónico <span className="req">*</span>
                </label>
                <input
                  id="login-correo"
                  type="email"
                  className="input"
                  placeholder="asesor@ggconexiones.com"
                  value={loginForm.correo}
                  onChange={(e) => setLoginForm((f) => ({ ...f, correo: e.target.value }))}
                  required
                  autoComplete="email"
                />
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="login-pass">
                  Contraseña <span className="req">*</span>
                </label>
                <input
                  id="login-pass"
                  type="password"
                  className="input"
                  placeholder="••••••••"
                  value={loginForm.contrasena}
                  onChange={(e) => setLoginForm((f) => ({ ...f, contrasena: e.target.value }))}
                  required
                  autoComplete="current-password"
                />
              </div>

              <button
                type="submit"
                className="btn btn-primary btn-lg"
                style={{ width: '100%', marginTop: 6 }}
                disabled={submitting}
              >
                {submitting ? 'Ingresando...' : 'Iniciar Sesión'}
              </button>
            </form>
          )}

          {tab === 'registro' && (
            <form onSubmit={handleRegistro} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div className="form-grid">
                <div className="form-field">
                  <label className="form-label" htmlFor="reg-nombres">
                    Nombres <span className="req">*</span>
                  </label>
                  <input
                    id="reg-nombres"
                    type="text"
                    className="input"
                    placeholder="María Fernanda"
                    value={regForm.nombres}
                    onChange={(e) => setRegForm((f) => ({ ...f, nombres: e.target.value }))}
                    required
                  />
                </div>
                <div className="form-field">
                  <label className="form-label" htmlFor="reg-apellidos">
                    Apellidos <span className="req">*</span>
                  </label>
                  <input
                    id="reg-apellidos"
                    type="text"
                    className="input"
                    placeholder="Pérez Gómez"
                    value={regForm.apellidos}
                    onChange={(e) => setRegForm((f) => ({ ...f, apellidos: e.target.value }))}
                    required
                  />
                </div>
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="reg-correo">
                  Correo electrónico <span className="req">*</span>
                </label>
                <input
                  id="reg-correo"
                  type="email"
                  className="input"
                  placeholder="asesor@ggconexiones.com"
                  value={regForm.correo}
                  onChange={(e) => setRegForm((f) => ({ ...f, correo: e.target.value }))}
                  required
                  autoComplete="email"
                />
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="reg-telefono">
                  Teléfono <span className="req">*</span>
                </label>
                <input
                  id="reg-telefono"
                  type="tel"
                  className="input"
                  placeholder="+58 412-5550199"
                  value={regForm.telefono}
                  onChange={(e) => setRegForm((f) => ({ ...f, telefono: e.target.value }))}
                  required
                />
                <span className="form-hint">7 a 20 caracteres (dígitos, +, -, paréntesis).</span>
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="reg-pass">
                  Contraseña <span className="req">*</span>
                </label>
                <input
                  id="reg-pass"
                  type="password"
                  className="input"
                  placeholder="Mínimo 8 caracteres"
                  value={regForm.contrasena}
                  onChange={(e) => setRegForm((f) => ({ ...f, contrasena: e.target.value }))}
                  required
                  minLength={8}
                  autoComplete="new-password"
                />
              </div>

              <button
                type="submit"
                className="btn btn-amber btn-lg"
                style={{ width: '100%', marginTop: 6 }}
                disabled={submitting}
              >
                {submitting ? 'Registrando...' : 'Crear cuenta de Asesor'}
              </button>
            </form>
          )}

          {tab === 'recuperar' && (
            <form onSubmit={handleRecuperar} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div className="form-field">
                <label className="form-label" htmlFor="rec-correo">
                  Correo registrado <span className="req">*</span>
                </label>
                <input
                  id="rec-correo"
                  type="email"
                  className="input"
                  placeholder="asesor@ggconexiones.com"
                  value={recCorreo}
                  onChange={(e) => setRecCorreo(e.target.value)}
                  required
                  autoComplete="email"
                />
                <span className="form-hint">
                  Por seguridad, las instrucciones se envían únicamente por correo electrónico.
                </span>
              </div>

              <button
                type="submit"
                className="btn btn-primary btn-lg"
                style={{ width: '100%', marginTop: 4 }}
                disabled={submitting}
              >
                {submitting ? 'Enviando solicitud...' : 'Enviar instrucciones'}
              </button>
            </form>
          )}
        </div>
      </section>
    </div>
  );
}
