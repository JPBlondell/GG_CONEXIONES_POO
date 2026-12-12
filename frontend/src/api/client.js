const RAW_BASE = import.meta.env.VITE_API_BASE_URL ?? '';
export const BASE_URL = RAW_BASE.replace(/\/+$/, '');

const TOKEN_KEY = 'gg_conexiones_token';
const ASESOR_KEY = 'gg_conexiones_asesor';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function setSession(token, asesor) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  }
  if (asesor) {
    localStorage.setItem(ASESOR_KEY, JSON.stringify(asesor));
  }
}

export function getStoredAsesor() {
  try {
    const raw = localStorage.getItem(ASESOR_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(ASESOR_KEY);
}

let unauthorizedHandler = null;

export function registerUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

function handleUnauthorized(skipRedirect) {
  clearSession();
  if (unauthorizedHandler) {
    unauthorizedHandler();
  }
  if (!skipRedirect && window.location.pathname !== '/login') {
    window.location.assign('/login');
  }
}

function buildUrl(path) {
  if (path.startsWith('http://') || path.startsWith('https://')) {
    return path;
  }
  const normalized = path.startsWith('/') ? path : `/${path}`;
  return `${BASE_URL}${normalized}`;
}

async function parseErrorMessage(response) {
  const fallback = `Error HTTP ${response.status}`;
  try {
    const contentType = response.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
      const data = await response.json();
      if (data?.error) {
        return data.detalle ? `${data.error} (${data.detalle})` : data.error;
      }
      if (data?.mensaje) {
        return data.mensaje;
      }
      if (data?.message) {
        return data.message;
      }
    } else {
      const text = await response.text();
      if (text && text.length < 300) {
        return text;
      }
    }
  } catch {
    // Usar mensaje generico si el cuerpo no es legible
  }
  return fallback;
}

export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

/**
 * Realiza una peticion JSON autenticada contra la API REST.
 */
export async function apiFetch(path, options = {}) {
  const { body, headers = {}, auth = true, ...rest } = options;
  const reqHeaders = { Accept: 'application/json', ...headers };

  if (body !== undefined && !(body instanceof FormData)) {
    reqHeaders['Content-Type'] = 'application/json';
  }

  if (auth) {
    const token = getToken();
    if (token) {
      reqHeaders.Authorization = `Bearer ${token}`;
    }
  }

  const response = await fetch(buildUrl(path), {
    ...rest,
    headers: reqHeaders,
    body: body !== undefined && !(body instanceof FormData) ? JSON.stringify(body) : body,
  });

  if (response.status === 401) {
    const msg = await parseErrorMessage(response);
    handleUnauthorized(!auth);
    throw new ApiError(msg || 'Su sesion ha expirado. Inicie sesion nuevamente.', 401);
  }

  if (!response.ok) {
    const msg = await parseErrorMessage(response);
    throw new ApiError(msg, response.status);
  }

  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    return response.json();
  }
  return response.text();
}

/**
 * Sube un formulario multipart/form-data autenticado (PDFs y metadatos).
 */
export async function apiUpload(path, formData, method = 'POST') {
  const token = getToken();
  const headers = { Accept: 'application/json' };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(buildUrl(path), {
    method,
    headers,
    body: formData,
  });

  if (response.status === 401) {
    const msg = await parseErrorMessage(response);
    handleUnauthorized(false);
    throw new ApiError(msg || 'Su sesion ha expirado. Inicie sesion nuevamente.', 401);
  }

  if (!response.ok) {
    const msg = await parseErrorMessage(response);
    throw new ApiError(msg, response.status);
  }

  return response.json();
}

function extractFilename(contentDisposition, fallbackName) {
  if (!contentDisposition) return fallbackName;

  const utf8Match = contentDisposition.match(/filename\*\s*=\s*UTF-8''([^;]+)/i);
  if (utf8Match?.[1]) {
    try {
      return decodeURIComponent(utf8Match[1].trim().replace(/^"|"$/g, ''));
    } catch {
      return utf8Match[1].trim();
    }
  }

  const plainMatch = contentDisposition.match(/filename\s*=\s*"?([^";]+)"?/i);
  if (plainMatch?.[1]) {
    return plainMatch[1].trim();
  }

  return fallbackName;
}

/**
 * Descarga un PDF autenticado desde /api/documentos/{idDocumento}/archivo como Blob URL.
 * El consumidor debe llamar a URL.revokeObjectURL(url) al cerrar el visor.
 */
export async function apiFetchPdfBlob(idDocumento, fallbackName = 'documento.pdf') {
  const token = getToken();
  const headers = { Accept: 'application/pdf' };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(buildUrl(`/api/documentos/${encodeURIComponent(idDocumento)}/archivo`), {
    method: 'GET',
    headers,
  });

  if (response.status === 401) {
    const msg = await parseErrorMessage(response);
    handleUnauthorized(false);
    throw new ApiError(msg || 'Su sesion ha expirado.', 401);
  }

  if (!response.ok) {
    const msg = await parseErrorMessage(response);
    throw new ApiError(msg, response.status);
  }

  const blob = await response.blob();
  const pdfBlob = blob.type === 'application/pdf' ? blob : new Blob([blob], { type: 'application/pdf' });
  const filename = extractFilename(response.headers.get('content-disposition'), fallbackName);
  const url = URL.createObjectURL(pdfBlob);

  return { url, filename };
}
