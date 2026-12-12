import { useState } from 'react';
import { authApi } from '../api/endpoints';
import { useToast } from '../context/ToastContext';
import { Modal } from './Modal';

export function ChangePasswordModal({ open, onClose }) {
  const toast = useToast();
  const [contrasenaActual, setContrasenaActual] = useState('');
  const [contrasenaNueva, setContrasenaNueva] = useState('');
  const [confirmacion, setConfirmacion] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const reset = () => {
    setContrasenaActual('');
    setContrasenaNueva('');
    setConfirmacion('');
    setError('');
  };

  const handleClose = () => {
    if (submitting) return;
    reset();
    onClose();
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (contrasenaNueva.length < 8) {
      setError('La nueva contraseña debe tener al menos 8 caracteres.');
      return;
    }
    if (contrasenaNueva !== confirmacion) {
      setError('La confirmación no coincide con la nueva contraseña.');
      return;
    }

    setSubmitting(true);
    try {
      const res = await authApi.cambiarContrasena({
        contrasenaActual,
        contrasenaNueva,
      });
      toast.success(res?.mensaje || 'Contraseña actualizada correctamente.');
      reset();
      onClose();
    } catch (err) {
      setError(err.message || 'No se pudo cambiar la contraseña.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={handleClose}
      title="Cambiar contraseña"
      subtitle="Actualice la clave de acceso de su cuenta de asesor"
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-secondary" onClick={handleClose} disabled={submitting}>
            Cancelar
          </button>
          <button
            type="submit"
            form="change-password-form"
            className="btn btn-primary"
            disabled={submitting}
          >
            {submitting ? 'Actualizando...' : 'Guardar nueva contraseña'}
          </button>
        </>
      }
    >
      <form id="change-password-form" onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {error && <div className="alert alert-danger">{error}</div>}

        <div className="form-field">
          <label className="form-label" htmlFor="cp-actual">
            Contraseña actual <span className="req">*</span>
          </label>
          <input
            id="cp-actual"
            type="password"
            className="input"
            value={contrasenaActual}
            onChange={(e) => setContrasenaActual(e.target.value)}
            required
            autoComplete="current-password"
          />
        </div>

        <div className="form-field">
          <label className="form-label" htmlFor="cp-nueva">
            Nueva contraseña <span className="req">*</span>
          </label>
          <input
            id="cp-nueva"
            type="password"
            className="input"
            value={contrasenaNueva}
            onChange={(e) => setContrasenaNueva(e.target.value)}
            required
            minLength={8}
            autoComplete="new-password"
          />
          <span className="form-hint">Mínimo 8 caracteres.</span>
        </div>

        <div className="form-field">
          <label className="form-label" htmlFor="cp-confirm">
            Confirmar nueva contraseña <span className="req">*</span>
          </label>
          <input
            id="cp-confirm"
            type="password"
            className="input"
            value={confirmacion}
            onChange={(e) => setConfirmacion(e.target.value)}
            required
            minLength={8}
            autoComplete="new-password"
          />
        </div>
      </form>
    </Modal>
  );
}
