import { useEffect, useState } from 'react';
import { ESTADOS_DOCUMENTO } from '../utils/format';
import { Modal } from './Modal';

/**
 * Controles de auditoria para cambiar estado de un documento PDF.
 * Si se selecciona RECHAZADO, abre un modal para solicitar el motivo obligatorio.
 */
export function AuditControls({
  currentEstado,
  disabled = false,
  busy = false,
  docLabel = 'Documento',
  onChangeEstado,
}) {
  const [selected, setSelected] = useState(currentEstado || 'POR_PROCESAR');
  const [rejectOpen, setRejectOpen] = useState(false);
  const [motivo, setMotivo] = useState('');

  useEffect(() => {
    setSelected(currentEstado || 'POR_PROCESAR');
  }, [currentEstado]);

  const handleApply = async () => {
    if (selected === 'RECHAZADO') {
      setMotivo('');
      setRejectOpen(true);
      return;
    }
    await onChangeEstado(selected, '');
  };

  const handleConfirmReject = async (e) => {
    e.preventDefault();
    if (!motivo.trim()) return;
    await onChangeEstado('RECHAZADO', motivo.trim());
    setRejectOpen(false);
  };

  return (
    <>
      <div className="audit-bar">
        <select
          className="audit-select"
          value={selected}
          onChange={(e) => setSelected(e.target.value)}
          disabled={disabled || busy}
          aria-label={`Estado de auditoría para ${docLabel}`}
        >
          {ESTADOS_DOCUMENTO.map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </select>
        <button
          type="button"
          className="btn btn-sm btn-primary"
          onClick={handleApply}
          disabled={disabled || busy}
        >
          {busy ? 'Guardando...' : 'Auditar'}
        </button>
      </div>

      <Modal
        open={rejectOpen}
        onClose={() => !busy && setRejectOpen(false)}
        title="Rechazar documento"
        subtitle={docLabel}
        size="sm"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setRejectOpen(false)}
              disabled={busy}
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="reject-doc-form"
              className="btn btn-danger"
              disabled={busy || !motivo.trim()}
            >
              {busy ? 'Guardando...' : 'Confirmar rechazo'}
            </button>
          </>
        }
      >
        <form id="reject-doc-form" onSubmit={handleConfirmReject}>
          <div className="form-field">
            <label className="form-label" htmlFor="motivo-rechazo-input">
              Motivo del rechazo <span className="req">*</span>
            </label>
            <textarea
              id="motivo-rechazo-input"
              className="textarea"
              placeholder="Ej. Documento ilegible, sello municipal faltante o fecha expirada..."
              value={motivo}
              onChange={(e) => setMotivo(e.target.value)}
              required
              autoFocus
            />
          </div>
        </form>
      </Modal>
    </>
  );
}
