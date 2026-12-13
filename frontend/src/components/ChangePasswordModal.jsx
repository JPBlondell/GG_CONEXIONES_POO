import { useState } from 'react';
import { authApi } from '../api/endpoints';
import { useToast } from '../context/ToastContext';
import {
  fieldValidationState,
  validarConfirmacionContrasena,
  validarContrasena,
  validarRequerido,
} from '../utils/validators';
import { Modal } from './Modal';

export function ChangePasswordModal({ open, onClose }) {
  const toast = useToast();
  const [contrasenaActual, setContrasenaActual] = useState('');
  const [contrasenaNueva, setContrasenaNueva] = useState('');
  const [confirmacion, setConfirmacion] = useState('');
  const [touched, setTouched] = useState({});
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const errors = {
    contrasenaActual: validarRequerido(contrasenaActual, 'contraseña actual', 200),
    contrasenaNueva: validarContrasena(contrasenaNueva),
    confirmacion: validarConfirmacionContrasena(contrasenaNueva, confirmacion),
  };

  const actualState = fieldValidationState(contrasenaActual, errors.contrasenaActual, touched.contrasenaActual);
  const nuevaState = fieldValidationState(contrasenaNueva, errors.contrasenaNueva, touched.contrasenaNueva);
  const confirmState = fieldValidationState(confirmacion, errors.confirmacion, touched.confirmacion);

  const reset = () => {
    setContrasenaActual('');
    setContrasenaNueva('');
    setConfirmacion('');
    setTouched({});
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
    setTouched({ contrasenaActual: true, contrasenaNueva: true, confirmacion: true });

    const firstErr = errors.contrasenaActual || errors.contrasenaNueva || errors.confirmacion;
    if (firstErr) {
      setError(firstErr);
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
      <form
        id="change-password-form"
        onSubmit={handleSubmit}
        noValidate
        style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
      >
        {error && <div className="alert alert-danger">{error}</div>}

        <div className="form-field">
          <label className="form-label" htmlFor="cp-actual">
            Contraseña actual <span className="req">*</span>
          </label>
          <input
            id="cp-actual"
            type="password"
            className={actualState.inputClass}
            value={contrasenaActual}
            onChange={(e) => setContrasenaActual(e.target.value)}
            onBlur={() => setTouched((t) => ({ ...t, contrasenaActual: true }))}
            aria-invalid={actualState.showError}
            required
            autoComplete="current-password"
          />
          {actualState.showError && (
            <span className="form-error-msg" role="alert">
              {actualState.message}
            </span>
          )}
        </div>

        <div className="form-field">
          <label className="form-label" htmlFor="cp-nueva">
            Nueva contraseña <span className="req">*</span>
          </label>
          <input
            id="cp-nueva"
            type="password"
            className={nuevaState.inputClass}
            value={contrasenaNueva}
            onChange={(e) => setContrasenaNueva(e.target.value)}
            onBlur={() => setTouched((t) => ({ ...t, contrasenaNueva: true }))}
            aria-invalid={nuevaState.showError}
            required
            minLength={8}
            autoComplete="new-password"
          />
          {nuevaState.showError && (
            <span className="form-error-msg" role="alert">
              {nuevaState.message}
            </span>
          )}
          <span className="form-hint">Mínimo 8 caracteres.</span>
        </div>

        <div className="form-field">
          <label className="form-label" htmlFor="cp-confirm">
            Confirmar nueva contraseña <span className="req">*</span>
          </label>
          <input
            id="cp-confirm"
            type="password"
            className={confirmState.inputClass}
            value={confirmacion}
            onChange={(e) => setConfirmacion(e.target.value)}
            onBlur={() => setTouched((t) => ({ ...t, confirmacion: true }))}
            aria-invalid={confirmState.showError}
            required
            minLength={8}
            autoComplete="new-password"
          />
          {confirmState.showError && (
            <span className="form-error-msg" role="alert">
              {confirmState.message}
            </span>
          )}
        </div>
      </form>
    </Modal>
  );
}
