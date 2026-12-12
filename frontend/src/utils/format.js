export const TIPOS_PROPIEDAD = [
  { value: 'CASA', label: 'Casa' },
  { value: 'APARTAMENTO', label: 'Apartamento' },
  { value: 'OFICINA', label: 'Oficina' },
  { value: 'TERRENO', label: 'Terreno' },
  { value: 'LOCAL_COMERCIAL', label: 'Local Comercial' },
];

export const TIPOS_OPERACION = [
  { value: 'VENTA', label: 'Venta' },
  { value: 'ALQUILER', label: 'Alquiler' },
];

export const ESTADOS_PROPIEDAD = [
  { value: 'EN_REVISION', label: 'En Revisión' },
  { value: 'DISPONIBLE', label: 'Disponible' },
  { value: 'RESERVADA', label: 'Reservada' },
  { value: 'CERRADA', label: 'Cerrada' },
  { value: 'INACTIVA', label: 'Inactiva' },
];

export const ESTADOS_DOCUMENTO = [
  { value: 'POR_PROCESAR', label: 'Por Procesar' },
  { value: 'EN_PROCESO', label: 'En Proceso' },
  { value: 'PROCESADO', label: 'Procesado' },
  { value: 'RECHAZADO', label: 'Rechazado' },
  { value: 'VENCIDO', label: 'Vencido' },
];

export const CATEGORIAS_OBLIGATORIAS = [
  {
    clave: 'DOC_PROPIEDAD',
    titulo: 'Documento de Propiedad',
    descripcion: 'Título protocolizado o documento registrado del inmueble.',
  },
  {
    clave: 'FICHA_CATASTRAL',
    titulo: 'Ficha Catastral',
    descripcion: 'Certificación catastral actualizada del municipio.',
  },
  {
    clave: 'IMPUESTO_MUNICIPAL',
    titulo: 'Impuesto Municipal',
    descripcion: 'Solvencia de impuesto sobre inmuebles urbanos.',
  },
];

export const CATEGORIAS_ACTA = [
  {
    clave: 'ACTA_CONJUNTIVA',
    titulo: 'Acta Conjuntiva',
    descripcion: 'Acta constitutiva / estatutos vigentes de la persona jurídica.',
  },
  {
    clave: 'ACTA_ASAMBLEAS',
    titulo: 'Acta de Asambleas',
    descripcion: 'Acta de asamblea con facultades vigentes del representante legal.',
  },
];

export function formatCurrency(value) {
  const num = Number(value ?? 0);
  if (Number.isNaN(num)) return '$0.00';
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num);
}

export function formatBytes(bytes) {
  const n = Number(bytes ?? 0);
  if (!n || n <= 0) return '0 B';
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`;
  return `${(n / (1024 * 1024)).toFixed(2)} MB`;
}

export function formatDateTime(value) {
  if (!value) return '—';
  const clean = String(value).replace('T', ' ');
  return clean.length > 16 ? clean.slice(0, 16) : clean;
}

export function labelTipoPropiedad(tipo) {
  const found = TIPOS_PROPIEDAD.find((t) => t.value === tipo);
  return found ? found.label : tipo || '—';
}

export function labelEstadoPropiedad(estado) {
  const found = ESTADOS_PROPIEDAD.find((e) => e.value === estado);
  return found ? found.label : estado || '—';
}

export function labelEstadoDocumento(estado) {
  const found = ESTADOS_DOCUMENTO.find((e) => e.value === estado);
  return found ? found.label : estado || 'Por Procesar';
}

export function labelOperacion(op) {
  const found = TIPOS_OPERACION.find((o) => o.value === op);
  return found ? found.label : op || '—';
}

export function getInitials(nombres = '', apellidos = '') {
  const a = (nombres || '').trim().charAt(0);
  const b = (apellidos || '').trim().charAt(0);
  return (a + b).toUpperCase() || 'GG';
}
