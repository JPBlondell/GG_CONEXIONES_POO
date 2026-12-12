import { labelEstadoDocumento, labelEstadoPropiedad, labelOperacion } from '../utils/format';

export function EstadoPropiedadBadge({ estado }) {
  const variantMap = {
    DISPONIBLE: 'badge-success',
    EN_REVISION: 'badge-warning',
    RESERVADA: 'badge-primary',
    CERRADA: 'badge-neutral',
    INACTIVA: 'badge-danger',
  };
  const cls = variantMap[estado] || 'badge-neutral';
  return (
    <span className={`badge ${cls}`}>
      <span className="badge-dot" />
      {labelEstadoPropiedad(estado)}
    </span>
  );
}

export function EstadoExpedienteBadge({ estado }) {
  const isCompleto = estado === 'COMPLETO';
  return (
    <span className={`badge ${isCompleto ? 'badge-success' : 'badge-warning'}`}>
      <span className="badge-dot" />
      {isCompleto ? 'COMPLETO' : 'PENDIENTE'}
    </span>
  );
}

export function EstadoDocumentoBadge({ estado, cargado = true, vencido = false }) {
  if (!cargado) {
    return (
      <span className="badge badge-neutral">
        <span className="badge-dot" />
        Sin archivo
      </span>
    );
  }
  if (vencido) {
    return (
      <span className="badge badge-danger">
        <span className="badge-dot" />
        Vencido
      </span>
    );
  }
  const variantMap = {
    PROCESADO: 'badge-success',
    EN_PROCESO: 'badge-primary',
    POR_PROCESAR: 'badge-warning',
    RECHAZADO: 'badge-danger',
    VENCIDO: 'badge-danger',
  };
  const cls = variantMap[estado] || 'badge-neutral';
  return (
    <span className={`badge ${cls}`}>
      <span className="badge-dot" />
      {labelEstadoDocumento(estado)}
    </span>
  );
}

export function OperacionBadge({ operacion }) {
  const isVenta = operacion === 'VENTA';
  return (
    <span className={`badge ${isVenta ? 'badge-primary' : 'badge-amber'}`}>
      {labelOperacion(operacion)}
    </span>
  );
}

export function TipoPersonaBadge({ tipo }) {
  const isJuridica = tipo === 'JURIDICA';
  return (
    <span className={`badge ${isJuridica ? 'badge-primary' : 'badge-neutral'}`}>
      {isJuridica ? 'Persona Jurídica' : 'Persona Natural'}
    </span>
  );
}
