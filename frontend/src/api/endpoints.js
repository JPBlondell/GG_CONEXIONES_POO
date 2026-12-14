import { apiFetch, apiUpload, apiFetchPdfBlob } from './client';

// ------------------------------------------------------------------ Auth
export const authApi = {
  login: (payload) => apiFetch('/api/auth/login', { method: 'POST', body: payload, auth: false }),
  registro: (payload) => apiFetch('/api/auth/registro', { method: 'POST', body: payload, auth: false }),
  recuperarContrasena: (correo) =>
    apiFetch('/api/auth/recuperar-contrasena', { method: 'POST', body: { correo }, auth: false }),
  me: () => apiFetch('/api/auth/me'),
  cambiarContrasena: (payload) =>
    apiFetch('/api/auth/cambiar-contrasena', { method: 'PUT', body: payload }),
};

// ------------------------------------------------------------------ Dashboard
export const dashboardApi = {
  obtenerResumen: () => apiFetch('/api/dashboard'),
};

// ------------------------------------------------------------------ Propiedades
export const propiedadesApi = {
  listar: ({ q = '', tipo = '', operacion = '', estado = '' } = {}) => {
    const params = new URLSearchParams();
    if (q.trim()) params.set('q', q.trim());
    if (tipo) params.set('tipo', tipo);
    if (operacion) params.set('operacion', operacion);
    if (estado) params.set('estado', estado);
    const qs = params.toString();
    return apiFetch(`/api/propiedades${qs ? `?${qs}` : ''}`);
  },
  obtener: (id) => apiFetch(`/api/propiedades/${encodeURIComponent(id)}`),
  crear: (payload) => apiFetch('/api/propiedades', { method: 'POST', body: payload }),
  actualizar: (id, payload) =>
    apiFetch(`/api/propiedades/${encodeURIComponent(id)}`, { method: 'PUT', body: payload }),
  cambiarEstado: (id, estado) =>
    apiFetch(`/api/propiedades/${encodeURIComponent(id)}/estado`, {
      method: 'PATCH',
      body: { estado },
    }),
  eliminar: (id) => apiFetch(`/api/propiedades/${encodeURIComponent(id)}`, { method: 'DELETE' }),
};

// ------------------------------------------------------------------ Propietarios
export const propietariosApi = {
  listarMios: () => apiFetch('/api/propietarios'),
  buscarCatalogo: (q = '') => {
    const params = new URLSearchParams();
    params.set('q', q);
    return apiFetch(`/api/propietarios/catalogo?${params.toString()}`);
  },
  obtener: (id) => apiFetch(`/api/propietarios/${encodeURIComponent(id)}`),
  crear: (payload) => apiFetch('/api/propietarios', { method: 'POST', body: payload }),
  actualizar: (id, payload) =>
    apiFetch(`/api/propietarios/${encodeURIComponent(id)}`, { method: 'PUT', body: payload }),
  eliminar: (id) => apiFetch(`/api/propietarios/${encodeURIComponent(id)}`, { method: 'DELETE' }),
};

// ------------------------------------------------------------------ Asociaciones
export const asociacionesApi = {
  listarPorPropiedad: (idPropiedad) =>
    apiFetch(`/api/propiedades/${encodeURIComponent(idPropiedad)}/propietarios`),
  asociar: ({ idPersona, idPropiedad, porcentaje }) =>
    apiFetch('/api/asociaciones', {
      method: 'POST',
      body: { idPersona, idPropiedad, porcentaje },
    }),
  desasociar: ({ idPersona, idPropiedad }) => {
    const params = new URLSearchParams({ idPersona, idPropiedad });
    return apiFetch(`/api/asociaciones?${params.toString()}`, { method: 'DELETE' });
  },
};

// ------------------------------------------------------------------ Expedientes y Documentos
export const expedientesApi = {
  obtener: (idPropiedad) => apiFetch(`/api/expedientes/${encodeURIComponent(idPropiedad)}`),
  validar: (idPropiedad) =>
    apiFetch(`/api/expedientes/${encodeURIComponent(idPropiedad)}/validar`, { method: 'POST' }),
  cargarDocumentoPropiedad: (idPropiedad, categoria, archivo) => {
    const fd = new FormData();
    fd.append('categoria', categoria);
    fd.append('archivo', archivo);
    return apiUpload(`/api/expedientes/${encodeURIComponent(idPropiedad)}/documentos`, fd);
  },
  agregarDocumentoOpcional: (idPropiedad, nombreDoc, archivo) => {
    const fd = new FormData();
    fd.append('nombreDoc', nombreDoc);
    fd.append('archivo', archivo);
    return apiUpload(`/api/expedientes/${encodeURIComponent(idPropiedad)}/opcionales`, fd);
  },
  cargarActa: (idPersona, categoria, archivo, vencimiento = '') => {
    const fd = new FormData();
    fd.append('categoria', categoria);
    if (vencimiento && vencimiento.trim()) {
      fd.append('vencimiento', vencimiento.trim());
    }
    fd.append('archivo', archivo);
    return apiUpload(`/api/propietarios/${encodeURIComponent(idPersona)}/actas`, fd);
  },
  cambiarEstadoDocumento: (idPropiedad, clave, estado, motivo = '') =>
    apiFetch(
      `/api/expedientes/${encodeURIComponent(idPropiedad)}/documentos/${encodeURIComponent(clave)}/estado`,
      { method: 'PATCH', body: { estado, motivo } }
    ),
  cambiarEstadoActa: (idPersona, categoria, estado, motivo = '') =>
    apiFetch(
      `/api/propietarios/${encodeURIComponent(idPersona)}/actas/${encodeURIComponent(categoria)}/estado`,
      { method: 'PATCH', body: { estado, motivo } }
    ),
  descargarPdfBlob: (idDocumento, fallbackName) => apiFetchPdfBlob(idDocumento, fallbackName),
};
