/**
 * Validadores en tiempo real alineados con las reglas del backend
 * (Validaciones.java, PropiedadService, PropietarioService, AsociacionService, ExpedienteService).
 * Cada funcion devuelve '' (cadena vacia) si es valido, o el mensaje de error legible en espanol.
 */

const RE_CORREO = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const RE_TELEFONO_CHARS = /^[0-9+()\-\s]+$/;
const RE_CEDULA_RIF = /^[VEJ]-\d+$/;
const RE_SOLO_LETRAS_NOMBRE = /^[\p{L}\s.'\-]+$/u;
const RE_DECIMAL = /^\d+([.,]\d{1,2})?$/;
const RE_ENTERO = /^\d+$/;
const RE_FECHA_ISO = /^\d{4}-\d{2}-\d{2}$/;

export function validarRequerido(valor, etiqueta, max = 150) {
  const v = String(valor ?? '').trim();
  if (!v) {
    return `El campo ${etiqueta} es obligatorio.`;
  }
  if (v.length > max) {
    return `No puede superar ${max} caracteres (${v.length}/${max}).`;
  }
  return '';
}

export function validarNombrePersona(valor, etiqueta, max = 100) {
  const errBase = validarRequerido(valor, etiqueta, max);
  if (errBase) {
    return errBase;
  }
  const v = String(valor ?? '').trim();
  if (/\d/.test(v)) {
    return `El campo ${etiqueta} no puede contener números.`;
  }
  if (!RE_SOLO_LETRAS_NOMBRE.test(v)) {
    return `El campo ${etiqueta} solo debe contener letras y espacios.`;
  }
  return '';
}

export function validarOpcional(valor, max = 5000) {
  const v = String(valor ?? '').trim();
  if (v.length > max) {
    return `No puede superar ${max} caracteres (${v.length}/${max}).`;
  }
  return '';
}

export function validarCorreo(valor) {
  const v = String(valor ?? '').trim();
  if (!v) {
    return 'El correo electrónico es obligatorio.';
  }
  if (v.length > 150) {
    return 'El correo no puede superar 150 caracteres.';
  }
  if (!RE_CORREO.test(v)) {
    return 'Formato de correo inválido (ej. asesor@gmail.com).';
  }
  return '';
}

export function validarTelefono(valor) {
  const v = String(valor ?? '').trim();
  if (!v) {
    return 'El teléfono es obligatorio.';
  }
  if (!RE_TELEFONO_CHARS.test(v)) {
    return 'Solo se permiten dígitos, espacios, +, - y paréntesis (sin letras).';
  }
  if (v.length > 20) {
    return 'El teléfono no puede superar 20 caracteres.';
  }
  const digitos = (v.match(/\d/g) || []).length;
  if (v.length < 7 || digitos < 7) {
    return `Debe tener al menos 7 dígitos (llevas ${digitos}). Ej: +58 412-5550199.`;
  }
  return '';
}

export function validarContrasena(valor) {
  const v = String(valor ?? '');
  if (!v) {
    return 'La contraseña es obligatoria.';
  }
  if (v.length < 8) {
    const faltan = 8 - v.length;
    return `Mínimo 8 caracteres (te ${faltan === 1 ? 'falta 1 carácter' : `faltan ${faltan} caracteres`}).`;
  }
  return '';
}

export function validarConfirmacionContrasena(nueva, confirmacion) {
  const c = String(confirmacion ?? '');
  if (!c) {
    return 'Confirma la nueva contraseña.';
  }
  if (c !== String(nueva ?? '')) {
    return 'La confirmación no coincide con la nueva contraseña.';
  }
  return '';
}

function validarFormatoCedulaORif(valor, etiqueta, max, ejemplo) {
  const v = String(valor ?? '').trim().toUpperCase();
  if (!v) {
    return `${etiqueta} es obligatorio.`;
  }
  if (v.length > max) {
    return `No puede superar ${max} caracteres.`;
  }
  if (!/^[VEJ]/.test(v)) {
    return `Debe comenzar con V, E o J seguido de un guion "-" y solo dígitos (ej. ${ejemplo}).`;
  }
  if (v.length < 2 || v[1] !== '-') {
    return `Debe colocar únicamente un guion "-" después de la letra (ej. ${ejemplo}).`;
  }
  if (!RE_CEDULA_RIF.test(v)) {
    return `Después del guion "-" solo se permiten dígitos, sin más guiones ni letras (ej. ${ejemplo}).`;
  }
  return '';
}

export function validarDocIdentidad(valor, tipoPersona = 'NATURAL') {
  const ejemplo = tipoPersona === 'JURIDICA' ? 'J-301234567' : 'V-18456789';
  return validarFormatoCedulaORif(valor, 'El documento de identidad', 30, ejemplo);
}

export function validarRif(valor) {
  return validarFormatoCedulaORif(valor, 'El RIF', 20, 'V-184567890');
}

export function validarDecimal(valor, etiqueta, { enteros = 10, permitirCero = false } = {}) {
  const v = String(valor ?? '').trim();
  if (!v) {
    return `El campo ${etiqueta} es obligatorio.`;
  }
  if (!RE_DECIMAL.test(v)) {
    return `Formato numérico inválido: use solo números positivos y hasta 2 decimales (ej. 145.50).`;
  }
  const normalizado = v.replace(',', '.');
  const [parteEntera] = normalizado.split('.');
  const sinCeros = parteEntera.replace(/^0+/, '') || '0';
  if (sinCeros.length > enteros) {
    return `El valor de ${etiqueta} es demasiado grande (máx. ${enteros} dígitos enteros).`;
  }
  const num = Number(normalizado);
  if (Number.isNaN(num) || (!permitirCero && num <= 0) || (permitirCero && num < 0)) {
    return permitirCero
      ? `Debe ser mayor o igual a cero.`
      : `Debe ser mayor que cero.`;
  }
  return '';
}

export function validarEnteroNoNegativo(valor, etiqueta, max = 999) {
  const v = String(valor ?? '').trim();
  if (!v) {
    return ''; // opcional, se interpreta como 0
  }
  if (!RE_ENTERO.test(v)) {
    return `Ingrese solo un número entero positivo (sin letras ni decimales).`;
  }
  const n = Number.parseInt(v, 10);
  if (n < 0 || n > max) {
    return `${etiqueta} debe estar entre 0 y ${max}.`;
  }
  return '';
}

export function validarPorcentaje(valor, disponible = 100) {
  const v = String(valor ?? '').trim();
  if (!v) {
    return 'Indique el porcentaje de participación.';
  }
  if (!RE_DECIMAL.test(v)) {
    return 'Formato inválido: ingrese un número entre 0.01 y 100 (ej. 50.00).';
  }
  const num = Number(v.replace(',', '.'));
  if (Number.isNaN(num) || num <= 0 || num > 100) {
    return 'El porcentaje debe estar entre 0.01% y 100.00%.';
  }
  if (num > Number(disponible) + 0.0001) {
    return `Supera el porcentaje disponible (${Number(disponible).toFixed(2)}%).`;
  }
  return '';
}

export function validarFechaVencimiento(valor) {
  const v = String(valor ?? '').trim();
  if (!v) {
    return ''; // opcional
  }
  if (!RE_FECHA_ISO.test(v)) {
    return 'La fecha debe tener formato yyyy-MM-dd (ej. 2027-12-31).';
  }
  const hoy = new Date();
  const hoyIso = `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-${String(
    hoy.getDate()
  ).padStart(2, '0')}`;
  if (v < hoyIso) {
    return 'La fecha de vencimiento ya pasó: el acta quedaría vencida.';
  }
  return '';
}

/**
 * Helper UX: muestra error en tiempo real apenas el usuario escribe algo o tras salir/enviar el campo.
 * Devuelve { showError, showValid, message, inputClass }.
 */
export function fieldValidationState(value, errorMsg, isTouched, baseClass = 'input') {
  const hasValue = String(value ?? '').length > 0;
  const shouldEvaluate = Boolean(isTouched) || hasValue;
  const showError = shouldEvaluate && Boolean(errorMsg);
  const showValid = shouldEvaluate && !errorMsg && hasValue;

  let inputClass = baseClass;
  if (showError) {
    inputClass = `${baseClass} input-error`;
  } else if (showValid) {
    inputClass = `${baseClass} input-valid`;
  }

  return {
    showError,
    showValid,
    message: showError ? errorMsg : '',
    inputClass,
  };
}
