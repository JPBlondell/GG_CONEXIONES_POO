import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { propiedadesApi } from '../api/endpoints';
import {
  EstadoDocumentoBadge,
  EstadoExpedienteBadge,
  EstadoPropiedadBadge,
  OperacionBadge,
} from '../components/Badges';
import { ConfirmModal } from '../components/ConfirmModal';
import {
  IconBuilding,
  IconEdit,
  IconEye,
  IconFolderDoc,
  IconPlus,
  IconRefresh,
  IconSearch,
  IconTrash,
} from '../components/Icons';
import { Modal } from '../components/Modal';
import { useToast } from '../context/ToastContext';
import {
  ESTADOS_PROPIEDAD,
  TIPOS_OPERACION,
  TIPOS_PROPIEDAD,
  formatCurrency,
  labelTipoPropiedad,
} from '../utils/format';
import {
  fieldValidationState,
  validarDecimal,
  validarEnteroNoNegativo,
  validarOpcional,
  validarRequerido,
} from '../utils/validators';

const EMPTY_FORM = {
  tipoPropiedad: 'CASA',
  tipoOperacion: 'VENTA',
  mts2: '',
  precio: '',
  direccion: '',
  descripcion: '',
  estado: 'EN_REVISION',
  // CASA
  urbanizacionCerrada: false,
  tipoDeCasa: '',
  // APARTAMENTO
  tipoApto: '',
  piso: '',
  nroApto: '',
  puestosEstacionamiento: '0',
  tieneMaletero: false,
  // OFICINA
  tipoEdificacion: '',
  controlDeAcceso: false,
  // TERRENO
  varUrbanaTerreno: '',
  topografia: '',
  // LOCAL_COMERCIAL
  ubicacionLocal: '',
};

const formatEditableNumber = (val) => {
  if (val === null || val === undefined || val === '') return '';
  const num = Number(val);
  if (Number.isNaN(num)) return String(val);
  return Number.isInteger(num) ? String(num) : num.toFixed(2).replace(/0$/, '');
};

const propToForm = (det) => ({
  tipoPropiedad: det.tipoPropiedad || 'CASA',
  tipoOperacion: det.tipoOperacion || 'VENTA',
  mts2: det.mts2 !== null && det.mts2 !== undefined ? String(det.mts2) : '',
  precio: formatEditableNumber(det.precio),
  direccion: det.direccion || '',
  descripcion: det.descripcion || '',
  estado: det.estado || 'EN_REVISION',
  // CASA
  urbanizacionCerrada: Boolean(det.urbanizacionCerrada),
  tipoDeCasa: det.tipoDeCasa || '',
  // APARTAMENTO
  tipoApto: det.tipoApto || '',
  piso: det.piso || '',
  nroApto: det.nroApto || '',
  puestosEstacionamiento:
    det.puestosEstacionamiento !== null && det.puestosEstacionamiento !== undefined
      ? String(det.puestosEstacionamiento)
      : '0',
  tieneMaletero: Boolean(det.tieneMaletero),
  // OFICINA
  tipoEdificacion: det.tipoEdificacion || '',
  controlDeAcceso: Boolean(det.controlDeAcceso),
  // TERRENO
  varUrbanaTerreno: det.varUrbanaTerreno || '',
  topografia: det.topografia || '',
  // LOCAL_COMERCIAL
  ubicacionLocal: det.ubicacionLocal || '',
});

const SUBTYPE_FIELDS = {
  CASA: ['tipoDeCasa'],
  APARTAMENTO: ['tipoApto', 'piso', 'nroApto', 'puestosEstacionamiento'],
  OFICINA: ['tipoEdificacion', 'puestosEstacionamiento'],
  TERRENO: ['varUrbanaTerreno', 'topografia'],
  LOCAL_COMERCIAL: ['ubicacionLocal'],
};

const ALL_SUBTYPE_FIELDS = [
  'tipoDeCasa',
  'tipoApto',
  'piso',
  'nroApto',
  'puestosEstacionamiento',
  'tipoEdificacion',
  'varUrbanaTerreno',
  'topografia',
  'ubicacionLocal',
];

export function PropiedadesPage() {
  const toast = useToast();
  const location = useLocation();

  const [propiedades, setPropiedades] = useState([]);
  const [loading, setLoading] = useState(true);

  const [filters, setFilters] = useState({
    q: '',
    tipo: '',
    operacion: '',
    estado: '',
  });

  const [formOpen, setFormOpen] = useState(false);
  const [editingProp, setEditingProp] = useState(null);
  const [editLoading, setEditLoading] = useState(false);
  const [form, setForm] = useState(EMPTY_FORM);
  const [touched, setTouched] = useState({});
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const [detailOpen, setDetailOpen] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [selectedDetail, setSelectedDetail] = useState(null);
  const [nextEstado, setNextEstado] = useState('EN_REVISION');
  const [updatingEstado, setUpdatingEstado] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    if (location.state?.openNew) {
      setEditingProp(null);
      setEditLoading(false);
      setFormError('');
      setForm(EMPTY_FORM);
      setTouched({});
      setFormOpen(true);
    }
  }, [location.state]);

  const cargar = useCallback(
    async (activeFilters) => {
      setLoading(true);
      try {
        const res = await propiedadesApi.listar(activeFilters);
        setPropiedades(res || []);
      } catch (err) {
        toast.error(err.message || 'No se pudieron cargar las propiedades.');
      } finally {
        setLoading(false);
      }
    },
    [toast]
  );

  useEffect(() => {
    const timer = window.setTimeout(() => {
      cargar(filters);
    }, 220);
    return () => window.clearTimeout(timer);
  }, [filters, cargar]);

  const openDetail = async (idPropiedad) => {
    setDetailOpen(true);
    setDetailLoading(true);
    setSelectedDetail(null);
    try {
      const det = await propiedadesApi.obtener(idPropiedad);
      setSelectedDetail(det);
      setNextEstado(det.estado || 'EN_REVISION');
    } catch (err) {
      toast.error(err.message || 'No se pudo cargar la ficha técnica.');
      setDetailOpen(false);
    } finally {
      setDetailLoading(false);
    }
  };

  const formErrors = {
    mts2: validarDecimal(form.mts2, 'superficie (m²)', { enteros: 10, permitirCero: false }),
    precio: validarDecimal(form.precio, 'precio', { enteros: 13, permitirCero: false }),
    direccion: validarRequerido(form.direccion, 'dirección', 255),
    descripcion: validarOpcional(form.descripcion, 5000),
    tipoDeCasa:
      form.tipoPropiedad === 'CASA' ? validarRequerido(form.tipoDeCasa, 'tipo de casa', 50) : '',
    tipoApto:
      form.tipoPropiedad === 'APARTAMENTO'
        ? validarRequerido(form.tipoApto, 'tipo de apartamento', 50)
        : '',
    piso:
      form.tipoPropiedad === 'APARTAMENTO' ? validarRequerido(form.piso, 'piso', 10) : '',
    nroApto:
      form.tipoPropiedad === 'APARTAMENTO'
        ? validarRequerido(form.nroApto, 'nro. de apartamento', 10)
        : '',
    puestosEstacionamiento:
      form.tipoPropiedad === 'APARTAMENTO' || form.tipoPropiedad === 'OFICINA'
        ? validarEnteroNoNegativo(form.puestosEstacionamiento, 'Puestos de estacionamiento', 999)
        : '',
    tipoEdificacion:
      form.tipoPropiedad === 'OFICINA'
        ? validarRequerido(form.tipoEdificacion, 'tipo de edificación', 50)
        : '',
    varUrbanaTerreno:
      form.tipoPropiedad === 'TERRENO'
        ? validarRequerido(form.varUrbanaTerreno, 'variable urbana', 100)
        : '',
    topografia:
      form.tipoPropiedad === 'TERRENO' ? validarRequerido(form.topografia, 'topografía', 50) : '',
    ubicacionLocal:
      form.tipoPropiedad === 'LOCAL_COMERCIAL'
        ? validarRequerido(form.ubicacionLocal, 'ubicación del local', 150)
        : '',
  };

  const fieldState = (name, baseClass = 'input') =>
    fieldValidationState(form[name], formErrors[name], touched[name], baseClass);

  const markTouched = (name) => setTouched((prev) => ({ ...prev, [name]: true }));

  const openCreate = () => {
    setEditingProp(null);
    setEditLoading(false);
    setFormError('');
    setForm(EMPTY_FORM);
    setTouched({});
    setFormOpen(true);
  };

  const openEditFromDetail = (det) => {
    setDetailOpen(false);
    setEditingProp(det);
    setEditLoading(false);
    setForm(propToForm(det));
    setTouched({});
    setFormError('');
    setFormOpen(true);
  };

  const openEditById = async (idPropiedad) => {
    setEditingProp({ idPropiedad });
    setEditLoading(true);
    setForm(EMPTY_FORM);
    setTouched({});
    setFormError('');
    setFormOpen(true);
    try {
      const det = await propiedadesApi.obtener(idPropiedad);
      setEditingProp(det);
      setForm(propToForm(det));
    } catch (err) {
      toast.error(err.message || 'No se pudieron cargar los datos de la propiedad.');
      setFormOpen(false);
      setEditingProp(null);
    } finally {
      setEditLoading(false);
    }
  };

  const closeFormModal = () => {
    if (saving) return;
    setFormOpen(false);
    setEditingProp(null);
    setEditLoading(false);
    setTouched({});
    setFormError('');
  };

  const handleTipoChange = (nextTipo) => {
    setForm((f) => ({ ...f, tipoPropiedad: nextTipo }));
    setTouched((prev) => {
      const next = { ...prev };
      for (const k of ALL_SUBTYPE_FIELDS) {
        delete next[k];
      }
      return next;
    });
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (editLoading) return;
    setFormError('');

    const activeFields = [
      'mts2',
      'precio',
      'direccion',
      'descripcion',
      ...(SUBTYPE_FIELDS[form.tipoPropiedad] || []),
    ];
    setTouched((prev) => {
      const next = { ...prev };
      for (const k of activeFields) {
        next[k] = true;
      }
      return next;
    });

    const firstErr = activeFields.map((k) => formErrors[k]).find(Boolean);
    if (firstErr) {
      setFormError(firstErr);
      return;
    }

    const precioNum = Number(String(form.precio).trim().replace(',', '.'));
    const puestosRaw = String(form.puestosEstacionamiento ?? '').trim();
    const puestosInt = puestosRaw ? Number.parseInt(puestosRaw, 10) : 0;

    const payload = {
      tipoPropiedad: form.tipoPropiedad,
      tipoOperacion: form.tipoOperacion,
      mts2: form.mts2.trim().replace(',', '.'),
      precio: precioNum,
      direccion: form.direccion.trim(),
      descripcion: form.descripcion.trim(),
      estado: form.estado,
      urbanizacionCerrada: form.tipoPropiedad === 'CASA' ? Boolean(form.urbanizacionCerrada) : null,
      tipoDeCasa: form.tipoPropiedad === 'CASA' ? form.tipoDeCasa.trim() : null,
      tipoApto: form.tipoPropiedad === 'APARTAMENTO' ? form.tipoApto.trim() : null,
      piso: form.tipoPropiedad === 'APARTAMENTO' ? form.piso.trim() : null,
      nroApto: form.tipoPropiedad === 'APARTAMENTO' ? form.nroApto.trim() : null,
      puestosEstacionamiento:
        form.tipoPropiedad === 'APARTAMENTO' || form.tipoPropiedad === 'OFICINA'
          ? Number.isNaN(puestosInt)
            ? 0
            : puestosInt
          : null,
      tieneMaletero: form.tipoPropiedad === 'APARTAMENTO' ? Boolean(form.tieneMaletero) : null,
      tipoEdificacion: form.tipoPropiedad === 'OFICINA' ? form.tipoEdificacion.trim() : null,
      controlDeAcceso: form.tipoPropiedad === 'OFICINA' ? Boolean(form.controlDeAcceso) : null,
      varUrbanaTerreno: form.tipoPropiedad === 'TERRENO' ? form.varUrbanaTerreno.trim() : null,
      topografia: form.tipoPropiedad === 'TERRENO' ? form.topografia.trim() : null,
      ubicacionLocal: form.tipoPropiedad === 'LOCAL_COMERCIAL' ? form.ubicacionLocal.trim() : null,
    };

    setSaving(true);
    try {
      if (editingProp) {
        const actualizada = await propiedadesApi.actualizar(editingProp.idPropiedad, payload);
        toast.success(`Propiedad #${actualizada.idPropiedad} actualizada correctamente.`);
        if (selectedDetail?.idPropiedad === actualizada.idPropiedad) {
          setSelectedDetail(actualizada);
          setNextEstado(actualizada.estado || 'EN_REVISION');
        }
      } else {
        const creada = await propiedadesApi.crear(payload);
        toast.success(`Propiedad #${creada.idPropiedad} registrada correctamente.`);
      }
      setFormOpen(false);
      setEditingProp(null);
      setForm(EMPTY_FORM);
      setTouched({});
      cargar(filters);
    } catch (err) {
      setFormError(
        err.message ||
          (editingProp
            ? 'No se pudo actualizar la propiedad.'
            : 'No se pudo registrar la propiedad.')
      );
    } finally {
      setSaving(false);
    }
  };

  const handleEstadoChange = async () => {
    if (!selectedDetail) return;
    setUpdatingEstado(true);
    try {
      const updated = await propiedadesApi.cambiarEstado(selectedDetail.idPropiedad, nextEstado);
      setSelectedDetail(updated);
      toast.success(`Estado actualizado a ${nextEstado}.`);
      cargar(filters);
    } catch (err) {
      toast.error(err.message || 'No se pudo actualizar el estado.');
    } finally {
      setUpdatingEstado(false);
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      const res = await propiedadesApi.eliminar(deleteTarget.idPropiedad);
      toast.success(res?.mensaje || 'Propiedad eliminada correctamente.');
      if (selectedDetail?.idPropiedad === deleteTarget.idPropiedad) {
        setDetailOpen(false);
        setSelectedDetail(null);
      }
      setDeleteTarget(null);
      cargar(filters);
    } catch (err) {
      toast.error(err.message || 'No se pudo eliminar la propiedad.');
    } finally {
      setDeleting(false);
    }
  };

  const resetFilters = () => {
    setFilters({ q: '', tipo: '', operacion: '', estado: '' });
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Gestión de Propiedades</h1>
          <p className="page-subtitle">
            Administra tu portafolio de inmuebles, estados comerciales y acceso a expedientes.
          </p>
        </div>
        <div className="page-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => cargar(filters)}
            disabled={loading}
          >
            <IconRefresh />
            Refrescar
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            <IconPlus />
            Nueva Propiedad
          </button>
        </div>
      </div>

      {/* Barra de filtros combinados */}
      <div className="filters-bar">
        <div className="search-box">
          <IconSearch />
          <input
            type="search"
            className="input"
            placeholder="Buscar por ID, dirección, descripción..."
            value={filters.q}
            onChange={(e) => setFilters((f) => ({ ...f, q: e.target.value }))}
          />
        </div>

        <select
          className="select"
          style={{ width: 'auto', minWidth: 160 }}
          value={filters.tipo}
          onChange={(e) => setFilters((f) => ({ ...f, tipo: e.target.value }))}
          aria-label="Filtrar por tipo de inmueble"
        >
          <option value="">Todos los tipos</option>
          {TIPOS_PROPIEDAD.map((t) => (
            <option key={t.value} value={t.value}>
              {t.label}
            </option>
          ))}
        </select>

        <select
          className="select"
          style={{ width: 'auto', minWidth: 145 }}
          value={filters.operacion}
          onChange={(e) => setFilters((f) => ({ ...f, operacion: e.target.value }))}
          aria-label="Filtrar por operación"
        >
          <option value="">Operación</option>
          {TIPOS_OPERACION.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>

        <select
          className="select"
          style={{ width: 'auto', minWidth: 155 }}
          value={filters.estado}
          onChange={(e) => setFilters((f) => ({ ...f, estado: e.target.value }))}
          aria-label="Filtrar por estado"
        >
          <option value="">Todos los estados</option>
          {ESTADOS_PROPIEDAD.map((e) => (
            <option key={e.value} value={e.value}>
              {e.label}
            </option>
          ))}
        </select>

        {(filters.q || filters.tipo || filters.operacion || filters.estado) && (
          <button type="button" className="btn btn-ghost btn-sm" onClick={resetFilters}>
            Limpiar filtros
          </button>
        )}
      </div>

      {/* Tabla de propiedades */}
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Cartera de Inmuebles</h2>
            <p className="card-subtitle tabular">
              {propiedades.length} propiedad{propiedades.length === 1 ? '' : 'es'} encontrada
              {propiedades.length === 1 ? '' : 's'}
            </p>
          </div>
        </div>

        {loading ? (
          <div className="loading-box">
            <span className="spinner" />
            <span>Cargando propiedades...</span>
          </div>
        ) : propiedades.length === 0 ? (
          <div className="empty-state">
            <div className="empty-icon">
              <IconBuilding width="24" height="24" />
            </div>
            <div className="empty-title">No se encontraron propiedades</div>
            <div className="empty-desc">
              Ajusta los filtros de búsqueda o registra una nueva propiedad para tu cartera.
            </div>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Tipo</th>
                  <th>Operación</th>
                  <th>Dirección</th>
                  <th>m²</th>
                  <th>Precio</th>
                  <th>Estado</th>
                  <th>Expediente</th>
                  <th style={{ textAlign: 'right' }}>Acciones</th>
                </tr>
              </thead>
              <tbody>
                {propiedades.map((prop) => (
                  <tr key={prop.idPropiedad}>
                    <td>
                      <span className="id-chip">#{prop.idPropiedad}</span>
                    </td>
                    <td className="cell-main">{labelTipoPropiedad(prop.tipoPropiedad)}</td>
                    <td>
                      <OperacionBadge operacion={prop.tipoOperacion} />
                    </td>
                    <td style={{ maxWidth: 260 }}>{prop.direccion}</td>
                    <td>{prop.mts2} m²</td>
                    <td className="cell-main">{formatCurrency(prop.precio)}</td>
                    <td>
                      <EstadoPropiedadBadge estado={prop.estado} />
                    </td>
                    <td>
                      <EstadoExpedienteBadge estado={prop.estadoExpediente} />
                    </td>
                    <td>
                      <div className="table-actions">
                        <button
                          type="button"
                          className="btn btn-sm btn-secondary"
                          onClick={() => openDetail(prop.idPropiedad)}
                        >
                          <IconEye />
                          Ficha
                        </button>
                        <Link
                          to={`/expedientes/${prop.idPropiedad}`}
                          className="btn btn-sm btn-primary"
                        >
                          <IconFolderDoc />
                          Expediente
                        </Link>
                        <button
                          type="button"
                          className="btn btn-sm btn-ghost btn-icon"
                          title="Editar propiedad"
                          aria-label={`Editar propiedad ${prop.idPropiedad}`}
                          onClick={() => openEditById(prop.idPropiedad)}
                        >
                          <IconEdit />
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-danger-soft btn-icon"
                          title="Eliminar propiedad"
                          aria-label={`Eliminar propiedad ${prop.idPropiedad}`}
                          onClick={() => setDeleteTarget(prop)}
                        >
                          <IconTrash />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Modal Crear / Editar Propiedad */}
      <Modal
        open={formOpen}
        onClose={closeFormModal}
        title={editingProp ? `Editar Propiedad #${editingProp.idPropiedad}` : 'Nueva Propiedad'}
        subtitle={
          editingProp
            ? 'Corrija los datos generales o especificaciones del inmueble; el expediente y sus documentos se conservan'
            : 'Complete los datos generales y las características específicas según el tipo de inmueble'
        }
        size="lg"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={closeFormModal}
              disabled={saving}
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="propiedad-form"
              className="btn btn-primary"
              disabled={saving || editLoading}
            >
              {saving
                ? editingProp
                  ? 'Guardando...'
                  : 'Registrando...'
                : editingProp
                ? 'Guardar Cambios'
                : 'Registrar Propiedad'}
            </button>
          </>
        }
      >
        {editLoading ? (
          <div className="loading-box">
            <span className="spinner" />
            <span>Cargando datos de la propiedad...</span>
          </div>
        ) : (
        <form id="propiedad-form" onSubmit={handleSave} noValidate className="form-grid">
          {formError && (
            <div className="alert alert-danger full" style={{ gridColumn: '1 / -1' }}>
              {formError}
            </div>
          )}

          <div className="form-field">
            <label className="form-label" htmlFor="prop-tipo">
              Tipo de Inmueble <span className="req">*</span>
            </label>
            <select
              id="prop-tipo"
              className="select"
              value={form.tipoPropiedad}
              onChange={(e) => handleTipoChange(e.target.value)}
            >
              {TIPOS_PROPIEDAD.map((t) => (
                <option key={t.value} value={t.value}>
                  {t.label}
                </option>
              ))}
            </select>
            {editingProp?.tipoPropiedad && form.tipoPropiedad !== editingProp.tipoPropiedad && (
              <span className="form-hint">
                Al cambiar el tipo, complete las especificaciones del nuevo inmueble. Los documentos
                del expediente se conservan.
              </span>
            )}
          </div>

          <div className="form-field">
            <label className="form-label" htmlFor="prop-op">
              Tipo de Operación <span className="req">*</span>
            </label>
            <select
              id="prop-op"
              className="select"
              value={form.tipoOperacion}
              onChange={(e) => setForm((f) => ({ ...f, tipoOperacion: e.target.value }))}
            >
              {TIPOS_OPERACION.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </select>
          </div>

          {(() => {
            const st = fieldState('mts2');
            return (
              <div className="form-field">
                <label className="form-label" htmlFor="prop-mts2">
                  Superficie (m²) <span className="req">*</span>
                </label>
                <input
                  id="prop-mts2"
                  type="text"
                  inputMode="decimal"
                  className={st.inputClass}
                  placeholder="Ej. 145.50"
                  value={form.mts2}
                  onChange={(e) => setForm((f) => ({ ...f, mts2: e.target.value }))}
                  onBlur={() => markTouched('mts2')}
                  aria-invalid={st.showError}
                  required
                />
                {st.showError && (
                  <span className="form-error-msg" role="alert">
                    {st.message}
                  </span>
                )}
              </div>
            );
          })()}

          {(() => {
            const st = fieldState('precio');
            return (
              <div className="form-field">
                <label className="form-label" htmlFor="prop-precio">
                  Precio (USD) <span className="req">*</span>
                </label>
                <input
                  id="prop-precio"
                  type="text"
                  inputMode="decimal"
                  className={st.inputClass}
                  placeholder="Ej. 185000.00"
                  value={form.precio}
                  onChange={(e) => setForm((f) => ({ ...f, precio: e.target.value }))}
                  onBlur={() => markTouched('precio')}
                  aria-invalid={st.showError}
                  required
                />
                {st.showError && (
                  <span className="form-error-msg" role="alert">
                    {st.message}
                  </span>
                )}
              </div>
            );
          })()}

          <div className="form-field">
            <label className="form-label" htmlFor="prop-estado">
              {editingProp ? 'Estado' : 'Estado Inicial'}
            </label>
            <select
              id="prop-estado"
              className="select"
              value={form.estado}
              onChange={(e) => setForm((f) => ({ ...f, estado: e.target.value }))}
            >
              {ESTADOS_PROPIEDAD.map((e) => (
                <option key={e.value} value={e.value}>
                  {e.label}
                </option>
              ))}
            </select>
          </div>

          {(() => {
            const st = fieldState('direccion');
            return (
              <div className="form-field">
                <label className="form-label" htmlFor="prop-dir">
                  Dirección <span className="req">*</span>
                </label>
                <input
                  id="prop-dir"
                  type="text"
                  className={st.inputClass}
                  placeholder="Av. Principal, Urb. Altamira..."
                  value={form.direccion}
                  onChange={(e) => setForm((f) => ({ ...f, direccion: e.target.value }))}
                  onBlur={() => markTouched('direccion')}
                  aria-invalid={st.showError}
                  required
                />
                {st.showError && (
                  <span className="form-error-msg" role="alert">
                    {st.message}
                  </span>
                )}
              </div>
            );
          })()}

          {(() => {
            const st = fieldState('descripcion', 'textarea');
            return (
              <div className="form-field full">
                <label className="form-label" htmlFor="prop-desc">
                  Descripción
                </label>
                <textarea
                  id="prop-desc"
                  className={st.inputClass}
                  placeholder="Detalles arquitectónicos, acabados, puntos de interés..."
                  value={form.descripcion}
                  onChange={(e) => setForm((f) => ({ ...f, descripcion: e.target.value }))}
                  onBlur={() => markTouched('descripcion')}
                  aria-invalid={st.showError}
                />
                {st.showError && (
                  <span className="form-error-msg" role="alert">
                    {st.message}
                  </span>
                )}
              </div>
            );
          })()}

          {/* Campos dinamicos por subtipo */}
          <div className="subtype-box">
            <div className="subtype-box-title">
              Especificaciones de {labelTipoPropiedad(form.tipoPropiedad)}
            </div>

            {form.tipoPropiedad === 'CASA' && (
              <div className="form-grid">
                {(() => {
                  const st = fieldState('tipoDeCasa');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="casa-tipo">
                        Tipo de Casa <span className="req">*</span>
                      </label>
                      <input
                        id="casa-tipo"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. Quinta, Townhouse, Unifamiliar"
                        value={form.tipoDeCasa}
                        onChange={(e) => setForm((f) => ({ ...f, tipoDeCasa: e.target.value }))}
                        onBlur={() => markTouched('tipoDeCasa')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                <div className="form-field" style={{ justifyContent: 'flex-end' }}>
                  <label className="checkbox-row">
                    <input
                      type="checkbox"
                      checked={form.urbanizacionCerrada}
                      onChange={(e) =>
                        setForm((f) => ({ ...f, urbanizacionCerrada: e.target.checked }))
                      }
                    />
                    Urbanización cerrada con vigilancia
                  </label>
                </div>
              </div>
            )}

            {form.tipoPropiedad === 'APARTAMENTO' && (
              <div className="form-grid">
                {(() => {
                  const st = fieldState('tipoApto');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="apto-tipo">
                        Tipo de Apartamento <span className="req">*</span>
                      </label>
                      <input
                        id="apto-tipo"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. Estándar, Penthouse, Dúplex"
                        value={form.tipoApto}
                        onChange={(e) => setForm((f) => ({ ...f, tipoApto: e.target.value }))}
                        onBlur={() => markTouched('tipoApto')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                {(() => {
                  const st = fieldState('piso');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="apto-piso">
                        Piso <span className="req">*</span>
                      </label>
                      <input
                        id="apto-piso"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. 5, PB, PH"
                        value={form.piso}
                        onChange={(e) => setForm((f) => ({ ...f, piso: e.target.value }))}
                        onBlur={() => markTouched('piso')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                {(() => {
                  const st = fieldState('nroApto');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="apto-nro">
                        Nro. de Apartamento <span className="req">*</span>
                      </label>
                      <input
                        id="apto-nro"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. 5-B"
                        value={form.nroApto}
                        onChange={(e) => setForm((f) => ({ ...f, nroApto: e.target.value }))}
                        onBlur={() => markTouched('nroApto')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                {(() => {
                  const st = fieldState('puestosEstacionamiento');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="apto-puestos">
                        Puestos de Estacionamiento
                      </label>
                      <input
                        id="apto-puestos"
                        type="text"
                        inputMode="numeric"
                        className={st.inputClass}
                        placeholder="Ej. 2"
                        value={form.puestosEstacionamiento}
                        onChange={(e) =>
                          setForm((f) => ({ ...f, puestosEstacionamiento: e.target.value }))
                        }
                        onBlur={() => markTouched('puestosEstacionamiento')}
                        aria-invalid={st.showError}
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                <div className="form-field full">
                  <label className="checkbox-row">
                    <input
                      type="checkbox"
                      checked={form.tieneMaletero}
                      onChange={(e) => setForm((f) => ({ ...f, tieneMaletero: e.target.checked }))}
                    />
                    Incluye maletero
                  </label>
                </div>
              </div>
            )}

            {form.tipoPropiedad === 'OFICINA' && (
              <div className="form-grid">
                {(() => {
                  const st = fieldState('tipoEdificacion');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="ofi-edif">
                        Tipo de Edificación <span className="req">*</span>
                      </label>
                      <input
                        id="ofi-edif"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. Torre Empresarial, Centro Profesional"
                        value={form.tipoEdificacion}
                        onChange={(e) =>
                          setForm((f) => ({ ...f, tipoEdificacion: e.target.value }))
                        }
                        onBlur={() => markTouched('tipoEdificacion')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                {(() => {
                  const st = fieldState('puestosEstacionamiento');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="ofi-puestos">
                        Puestos de Estacionamiento
                      </label>
                      <input
                        id="ofi-puestos"
                        type="text"
                        inputMode="numeric"
                        className={st.inputClass}
                        placeholder="Ej. 4"
                        value={form.puestosEstacionamiento}
                        onChange={(e) =>
                          setForm((f) => ({ ...f, puestosEstacionamiento: e.target.value }))
                        }
                        onBlur={() => markTouched('puestosEstacionamiento')}
                        aria-invalid={st.showError}
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                <div className="form-field full">
                  <label className="checkbox-row">
                    <input
                      type="checkbox"
                      checked={form.controlDeAcceso}
                      onChange={(e) =>
                        setForm((f) => ({ ...f, controlDeAcceso: e.target.checked }))
                      }
                    />
                    Cuenta con control de acceso biométrico / recepción
                  </label>
                </div>
              </div>
            )}

            {form.tipoPropiedad === 'TERRENO' && (
              <div className="form-grid">
                {(() => {
                  const st = fieldState('varUrbanaTerreno');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="ter-var">
                        Variable Urbana <span className="req">*</span>
                      </label>
                      <input
                        id="ter-var"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. R4 Residencial, C2 Comercial"
                        value={form.varUrbanaTerreno}
                        onChange={(e) =>
                          setForm((f) => ({ ...f, varUrbanaTerreno: e.target.value }))
                        }
                        onBlur={() => markTouched('varUrbanaTerreno')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
                {(() => {
                  const st = fieldState('topografia');
                  return (
                    <div className="form-field">
                      <label className="form-label" htmlFor="ter-topo">
                        Topografía <span className="req">*</span>
                      </label>
                      <input
                        id="ter-topo"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. Plana, Pendiente suave"
                        value={form.topografia}
                        onChange={(e) => setForm((f) => ({ ...f, topografia: e.target.value }))}
                        onBlur={() => markTouched('topografia')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
              </div>
            )}

            {form.tipoPropiedad === 'LOCAL_COMERCIAL' && (
              <div className="form-grid">
                {(() => {
                  const st = fieldState('ubicacionLocal');
                  return (
                    <div className="form-field full">
                      <label className="form-label" htmlFor="loc-ubic">
                        Ubicación del Local <span className="req">*</span>
                      </label>
                      <input
                        id="loc-ubic"
                        type="text"
                        className={st.inputClass}
                        placeholder="Ej. Centro Comercial Nivel Feria, Pie de calle"
                        value={form.ubicacionLocal}
                        onChange={(e) =>
                          setForm((f) => ({ ...f, ubicacionLocal: e.target.value }))
                        }
                        onBlur={() => markTouched('ubicacionLocal')}
                        aria-invalid={st.showError}
                        required
                      />
                      {st.showError && (
                        <span className="form-error-msg" role="alert">
                          {st.message}
                        </span>
                      )}
                    </div>
                  );
                })()}
              </div>
            )}
          </div>
        </form>
        )}
      </Modal>

      {/* Modal Ficha Tecnica de Propiedad */}
      <Modal
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        title={
          selectedDetail
            ? `Ficha Técnica — Propiedad #${selectedDetail.idPropiedad}`
            : 'Ficha Técnica de Propiedad'
        }
        subtitle={
          selectedDetail
            ? `${labelTipoPropiedad(selectedDetail.tipoPropiedad)} • ${selectedDetail.direccion}`
            : ''
        }
        size="lg"
        footer={
          selectedDetail && (
            <>
              <button
                type="button"
                className="btn btn-danger-soft"
                style={{ marginRight: 'auto' }}
                onClick={() => setDeleteTarget(selectedDetail)}
              >
                <IconTrash />
                Eliminar
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => openEditFromDetail(selectedDetail)}
              >
                <IconEdit />
                Editar datos
              </button>
              <Link
                to={`/expedientes/${selectedDetail.idPropiedad}`}
                className="btn btn-amber"
                onClick={() => setDetailOpen(false)}
              >
                <IconFolderDoc />
                Abrir Expediente PDF
              </Link>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setDetailOpen(false)}
              >
                Cerrar
              </button>
            </>
          )
        }
      >
        {detailLoading ? (
          <div className="loading-box">
            <span className="spinner" />
            <span>Cargando ficha técnica...</span>
          </div>
        ) : (
          selectedDetail && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
              <div
                style={{
                  display: 'flex',
                  flexWrap: 'wrap',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 12,
                  padding: '12px 16px',
                  borderRadius: 'var(--radius-md)',
                  background: 'var(--surface-subtle)',
                  border: '1px solid var(--border)',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                  <OperacionBadge operacion={selectedDetail.tipoOperacion} />
                  <EstadoPropiedadBadge estado={selectedDetail.estado} />
                  <EstadoExpedienteBadge estado={selectedDetail.estadoExpediente} />
                </div>

                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <select
                    className="select"
                    style={{ width: 'auto', minWidth: 155 }}
                    value={nextEstado}
                    onChange={(e) => setNextEstado(e.target.value)}
                    disabled={updatingEstado}
                    aria-label="Cambiar estado de propiedad"
                  >
                    {ESTADOS_PROPIEDAD.map((e) => (
                      <option key={e.value} value={e.value}>
                        {e.label}
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    className="btn btn-sm btn-primary"
                    onClick={handleEstadoChange}
                    disabled={updatingEstado || nextEstado === selectedDetail.estado}
                  >
                    {updatingEstado ? 'Guardando...' : 'Cambiar estado'}
                  </button>
                </div>
              </div>

              <div className="detail-grid">
                <div className="detail-item">
                  <div className="detail-label">Tipo de Inmueble</div>
                  <div className="detail-value">{labelTipoPropiedad(selectedDetail.tipoPropiedad)}</div>
                </div>
                <div className="detail-item">
                  <div className="detail-label">Precio</div>
                  <div className="detail-value tabular">{formatCurrency(selectedDetail.precio)}</div>
                </div>
                <div className="detail-item">
                  <div className="detail-label">Superficie</div>
                  <div className="detail-value tabular">{selectedDetail.mts2} m²</div>
                </div>
                <div className="detail-item">
                  <div className="detail-label">Dirección</div>
                  <div className="detail-value">{selectedDetail.direccion}</div>
                </div>
                <div className="detail-item full">
                  <div className="detail-label">Descripción</div>
                  <div className="detail-value" style={{ fontWeight: 500 }}>
                    {selectedDetail.descripcion || 'Sin descripción registrada.'}
                  </div>
                </div>

                {/* Campos especificos */}
                {selectedDetail.tipoPropiedad === 'CASA' && (
                  <>
                    <div className="detail-item">
                      <div className="detail-label">Tipo de Casa</div>
                      <div className="detail-value">{selectedDetail.tipoDeCasa || '—'}</div>
                    </div>
                    <div className="detail-item">
                      <div className="detail-label">Urbanización Cerrada</div>
                      <div className="detail-value">
                        {selectedDetail.urbanizacionCerrada ? 'Sí' : 'No'}
                      </div>
                    </div>
                  </>
                )}

                {selectedDetail.tipoPropiedad === 'APARTAMENTO' && (
                  <>
                    <div className="detail-item">
                      <div className="detail-label">Tipo de Apartamento</div>
                      <div className="detail-value">{selectedDetail.tipoApto || '—'}</div>
                    </div>
                    <div className="detail-item">
                      <div className="detail-label">Piso / Nro. Apto</div>
                      <div className="detail-value">
                        Piso {selectedDetail.piso || '—'} • Apto {selectedDetail.nroApto || '—'}
                      </div>
                    </div>
                    <div className="detail-item">
                      <div className="detail-label">Estacionamiento</div>
                      <div className="detail-value">
                        {selectedDetail.puestosEstacionamiento ?? 0} puesto(s)
                      </div>
                    </div>
                    <div className="detail-item">
                      <div className="detail-label">Maletero</div>
                      <div className="detail-value">{selectedDetail.tieneMaletero ? 'Sí' : 'No'}</div>
                    </div>
                  </>
                )}

                {selectedDetail.tipoPropiedad === 'OFICINA' && (
                  <>
                    <div className="detail-item">
                      <div className="detail-label">Tipo de Edificación</div>
                      <div className="detail-value">{selectedDetail.tipoEdificacion || '—'}</div>
                    </div>
                    <div className="detail-item">
                      <div className="detail-label">Estacionamiento</div>
                      <div className="detail-value">
                        {selectedDetail.puestosEstacionamiento ?? 0} puesto(s)
                      </div>
                    </div>
                    <div className="detail-item full">
                      <div className="detail-label">Control de Acceso</div>
                      <div className="detail-value">
                        {selectedDetail.controlDeAcceso ? 'Sí' : 'No'}
                      </div>
                    </div>
                  </>
                )}

                {selectedDetail.tipoPropiedad === 'TERRENO' && (
                  <>
                    <div className="detail-item">
                      <div className="detail-label">Variable Urbana</div>
                      <div className="detail-value">{selectedDetail.varUrbanaTerreno || '—'}</div>
                    </div>
                    <div className="detail-item">
                      <div className="detail-label">Topografía</div>
                      <div className="detail-value">{selectedDetail.topografia || '—'}</div>
                    </div>
                  </>
                )}

                {selectedDetail.tipoPropiedad === 'LOCAL_COMERCIAL' && (
                  <div className="detail-item full">
                    <div className="detail-label">Ubicación del Local</div>
                    <div className="detail-value">{selectedDetail.ubicacionLocal || '—'}</div>
                  </div>
                )}
              </div>

              <div>
                <h4 style={{ fontSize: 13.5, fontWeight: 700, marginBottom: 10 }}>
                  Resumen Documental Obligatorio
                </h4>
                <div className="detail-grid" style={{ gridTemplateColumns: 'repeat(3, minmax(0, 1fr))' }}>
                  <div className="detail-item">
                    <div className="detail-label">Doc. Propiedad</div>
                    <div style={{ marginTop: 6 }}>
                      <EstadoDocumentoBadge
                        estado={selectedDetail.docPropiedad?.estado}
                        cargado={selectedDetail.docPropiedad?.cargado}
                        vencido={selectedDetail.docPropiedad?.vencido}
                      />
                    </div>
                  </div>
                  <div className="detail-item">
                    <div className="detail-label">Ficha Catastral</div>
                    <div style={{ marginTop: 6 }}>
                      <EstadoDocumentoBadge
                        estado={selectedDetail.fichaCatastral?.estado}
                        cargado={selectedDetail.fichaCatastral?.cargado}
                        vencido={selectedDetail.fichaCatastral?.vencido}
                      />
                    </div>
                  </div>
                  <div className="detail-item">
                    <div className="detail-label">Impuesto Municipal</div>
                    <div style={{ marginTop: 6 }}>
                      <EstadoDocumentoBadge
                        estado={selectedDetail.impuestoMunicipal?.estado}
                        cargado={selectedDetail.impuestoMunicipal?.cargado}
                        vencido={selectedDetail.impuestoMunicipal?.vencido}
                      />
                    </div>
                  </div>
                </div>
                {selectedDetail.documentosOpcionales?.length > 0 && (
                  <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 8 }}>
                    + {selectedDetail.documentosOpcionales.length} documento(s) opcional(es) en el
                    expediente.
                  </p>
                )}
              </div>
            </div>
          )
        )}
      </Modal>

      <ConfirmModal
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleConfirmDelete}
        loading={deleting}
        title="Eliminar propiedad"
        confirmLabel="Sí, eliminar propiedad"
        message={
          deleteTarget
            ? `¿Está seguro de eliminar la propiedad #${deleteTarget.idPropiedad} (${deleteTarget.direccion})? Esta acción eliminará sus registros asociados en el expediente.`
            : ''
        }
      />
    </div>
  );
}
