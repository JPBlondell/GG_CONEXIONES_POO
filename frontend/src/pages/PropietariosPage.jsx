import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { expedientesApi, propietariosApi } from '../api/endpoints';
import {
  EstadoDocumentoBadge,
  EstadoExpedienteBadge,
  TipoPersonaBadge,
} from '../components/Badges';
import { AuditControls } from '../components/AuditControls';
import { ConfirmModal } from '../components/ConfirmModal';
import {
  IconEdit,
  IconEye,
  IconFolderDoc,
  IconPlus,
  IconRefresh,
  IconSearch,
  IconTrash,
  IconUsers,
} from '../components/Icons';
import { Modal } from '../components/Modal';
import { PdfDropZone } from '../components/PdfDropZone';
import { PdfViewerModal } from '../components/PdfViewerModal';
import { useToast } from '../context/ToastContext';
import {
  CATEGORIAS_ACTA,
  formatBytes,
  formatDateTime,
  labelTipoPropiedad,
} from '../utils/format';
import {
  fieldValidationState,
  validarDocIdentidad,
  validarFechaVencimiento,
  validarNombrePersona,
  validarRequerido,
  validarRif,
  validarTelefono,
} from '../utils/validators';

const EMPTY_OWNER = {
  tipoPersona: 'NATURAL',
  docIdentidad: '',
  nroTelefono: '',
  nombres: '',
  apellidos: '',
  rif: '',
  nombreEmpresa: '',
  nombreRepresentanteLegal: '',
};

export function PropietariosPage() {
  const toast = useToast();
  const location = useLocation();

  const [tab, setTab] = useState('mios'); // mios | catalogo
  const [misPropietarios, setMisPropietarios] = useState([]);
  const [catalogo, setCatalogo] = useState([]);
  const [catalogQuery, setCatalogQuery] = useState('');
  const [localFilter, setLocalFilter] = useState('');
  const [loading, setLoading] = useState(true);

  const [formOpen, setFormOpen] = useState(false);
  const [editingOwner, setEditingOwner] = useState(null);
  const [form, setForm] = useState(EMPTY_OWNER);
  const [touched, setTouched] = useState({});
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const [detailOpen, setDetailOpen] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailOwner, setDetailOwner] = useState(null);
  const [vencimientos, setVencimientos] = useState({
    ACTA_CONJUNTIVA: '',
    ACTA_ASAMBLEAS: '',
  });
  const [vencTouched, setVencTouched] = useState({});
  const [uploadingActa, setUploadingActa] = useState('');
  const [auditingActa, setAuditingActa] = useState('');

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const [pdfPreview, setPdfPreview] = useState({
    open: false,
    idDocumento: '',
    titulo: '',
    nombreArchivo: '',
  });

  useEffect(() => {
    if (location.state?.openNew) {
      setEditingOwner(null);
      setForm(EMPTY_OWNER);
      setTouched({});
      setFormError('');
      setFormOpen(true);
    }
  }, [location.state]);

  const cargarMios = useCallback(async () => {
    setLoading(true);
    try {
      const list = await propietariosApi.listarMios();
      setMisPropietarios(list || []);
    } catch (err) {
      toast.error(err.message || 'No se pudieron cargar tus propietarios.');
    } finally {
      setLoading(false);
    }
  }, [toast]);

  const buscarCatalogo = useCallback(
    async (q) => {
      setLoading(true);
      try {
        const list = await propietariosApi.buscarCatalogo(q);
        setCatalogo(list || []);
      } catch (err) {
        toast.error(err.message || 'Error consultando el catálogo global.');
      } finally {
        setLoading(false);
      }
    },
    [toast]
  );

  useEffect(() => {
    if (tab === 'mios') {
      cargarMios();
    }
  }, [tab, cargarMios]);

  useEffect(() => {
    if (tab !== 'catalogo') return undefined;
    const timer = window.setTimeout(() => {
      buscarCatalogo(catalogQuery);
    }, 240);
    return () => window.clearTimeout(timer);
  }, [tab, catalogQuery, buscarCatalogo]);

  const refrescarListaActual = () => {
    if (tab === 'mios') {
      cargarMios();
    } else {
      buscarCatalogo(catalogQuery);
    }
  };

  const openCreate = () => {
    setEditingOwner(null);
    setForm(EMPTY_OWNER);
    setTouched({});
    setFormError('');
    setFormOpen(true);
  };

  const openEdit = (owner) => {
    setEditingOwner(owner);
    setForm({
      tipoPersona: owner.tipoPersona || 'NATURAL',
      docIdentidad: owner.docIdentidad || '',
      nroTelefono: owner.nroTelefono || '',
      nombres: owner.nombres || '',
      apellidos: owner.apellidos || '',
      rif: owner.rif || '',
      nombreEmpresa: owner.nombreEmpresa || '',
      nombreRepresentanteLegal: owner.nombreRepresentanteLegal || '',
    });
    setTouched({});
    setFormError('');
    setFormOpen(true);
  };

  const closeFormModal = () => {
    if (saving) return;
    setFormOpen(false);
    setTouched({});
    setFormError('');
  };

  const handleTipoPersonaChange = (nextTipo) => {
    setForm((f) => ({ ...f, tipoPersona: nextTipo }));
    setTouched((prev) => ({
      nroTelefono: prev.nroTelefono,
    }));
  };

  const openDetail = async (idPersona) => {
    setDetailOpen(true);
    setDetailLoading(true);
    setDetailOwner(null);
    setVencTouched({});
    try {
      const det = await propietariosApi.obtener(idPersona);
      setDetailOwner(det);
      setVencimientos({
        ACTA_CONJUNTIVA: det.actaConjuntiva?.fechaVencimiento || '',
        ACTA_ASAMBLEAS: det.actaAsambleas?.fechaVencimiento || '',
      });
    } catch (err) {
      toast.error(err.message || 'No se pudo cargar el detalle del propietario.');
      setDetailOpen(false);
    } finally {
      setDetailLoading(false);
    }
  };

  const refreshDetail = async (idPersona) => {
    try {
      const det = await propietariosApi.obtener(idPersona);
      setDetailOwner(det);
      setVencimientos({
        ACTA_CONJUNTIVA: det.actaConjuntiva?.fechaVencimiento || '',
        ACTA_ASAMBLEAS: det.actaAsambleas?.fechaVencimiento || '',
      });
    } catch (err) {
      toast.error(err.message || 'No se pudo actualizar el propietario.');
    }
  };

  const ownerErrors = {
    nombres:
      form.tipoPersona === 'NATURAL' ? validarNombrePersona(form.nombres, 'nombres', 100) : '',
    apellidos:
      form.tipoPersona === 'NATURAL' ? validarNombrePersona(form.apellidos, 'apellidos', 100) : '',
    rif: form.tipoPersona === 'NATURAL' ? validarRif(form.rif) : '',
    nombreEmpresa:
      form.tipoPersona === 'JURIDICA'
        ? validarRequerido(form.nombreEmpresa, 'nombre de la empresa', 150)
        : '',
    nombreRepresentanteLegal:
      form.tipoPersona === 'JURIDICA'
        ? validarNombrePersona(form.nombreRepresentanteLegal, 'representante legal', 150)
        : '',
    docIdentidad: validarDocIdentidad(form.docIdentidad, form.tipoPersona),
    nroTelefono: validarTelefono(form.nroTelefono),
  };

  const ownerFieldState = (name) =>
    fieldValidationState(form[name], ownerErrors[name], touched[name]);

  const markTouched = (name) => setTouched((prev) => ({ ...prev, [name]: true }));

  const handleSave = async (e) => {
    e.preventDefault();
    setFormError('');

    const activeFields =
      form.tipoPersona === 'NATURAL'
        ? ['nombres', 'apellidos', 'docIdentidad', 'rif', 'nroTelefono']
        : ['nombreEmpresa', 'nombreRepresentanteLegal', 'docIdentidad', 'nroTelefono'];

    setTouched((prev) => {
      const next = { ...prev };
      for (const k of activeFields) {
        next[k] = true;
      }
      return next;
    });

    const firstErr = activeFields.map((k) => ownerErrors[k]).find(Boolean);
    if (firstErr) {
      setFormError(firstErr);
      return;
    }

    setSaving(true);

    const payload = {
      tipoPersona: form.tipoPersona,
      docIdentidad: form.docIdentidad.trim(),
      nroTelefono: form.nroTelefono.trim(),
      nombres: form.tipoPersona === 'NATURAL' ? form.nombres.trim() : null,
      apellidos: form.tipoPersona === 'NATURAL' ? form.apellidos.trim() : null,
      rif: form.tipoPersona === 'NATURAL' ? form.rif.trim() : null,
      nombreEmpresa: form.tipoPersona === 'JURIDICA' ? form.nombreEmpresa.trim() : null,
      nombreRepresentanteLegal:
        form.tipoPersona === 'JURIDICA' ? form.nombreRepresentanteLegal.trim() : null,
    };

    try {
      if (editingOwner) {
        const updated = await propietariosApi.actualizar(editingOwner.idPersona, payload);
        toast.success(`Propietario ${updated.nombreCompleto} actualizado.`);
        if (detailOwner?.idPersona === updated.idPersona) {
          setDetailOwner(updated);
        }
      } else {
        const created = await propietariosApi.crear(payload);
        toast.success(`Propietario ${created.nombreCompleto} registrado.`);
      }
      setFormOpen(false);
      setTouched({});
      refrescarListaActual();
    } catch (err) {
      setFormError(err.message || 'No se pudo guardar el propietario.');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      const res = await propietariosApi.eliminar(deleteTarget.idPersona);
      toast.success(res?.mensaje || 'Propietario eliminado correctamente.');
      if (detailOwner?.idPersona === deleteTarget.idPersona) {
        setDetailOpen(false);
        setDetailOwner(null);
      }
      setDeleteTarget(null);
      refrescarListaActual();
    } catch (err) {
      toast.error(err.message || 'No se pudo eliminar el propietario.');
    } finally {
      setDeleting(false);
    }
  };

  const handleUploadActa = async (categoria, file) => {
    if (!detailOwner) return;
    setUploadingActa(categoria);
    try {
      await expedientesApi.cargarActa(
        detailOwner.idPersona,
        categoria,
        file,
        vencimientos[categoria] || ''
      );
      toast.success('Acta PDF cargada correctamente.');
      await refreshDetail(detailOwner.idPersona);
      refrescarListaActual();
    } catch (err) {
      toast.error(err.message || 'No se pudo cargar el acta PDF.');
    } finally {
      setUploadingActa('');
    }
  };

  const handleAuditActa = async (categoria, estado, motivo) => {
    if (!detailOwner) return;
    setAuditingActa(categoria);
    try {
      const res = await expedientesApi.cambiarEstadoActa(
        detailOwner.idPersona,
        categoria,
        estado,
        motivo
      );
      toast.success(res?.mensaje || 'Estado del acta actualizado.');
      await refreshDetail(detailOwner.idPersona);
      refrescarListaActual();
    } catch (err) {
      toast.error(err.message || 'No se pudo actualizar el estado del acta.');
    } finally {
      setAuditingActa('');
    }
  };

  const displayedList =
    tab === 'mios'
      ? misPropietarios.filter((p) => {
          const q = localFilter.trim().toLowerCase();
          if (!q) return true;
          return (
            (p.nombreCompleto || '').toLowerCase().includes(q) ||
            (p.docIdentidad || '').toLowerCase().includes(q) ||
            (p.rif || '').toLowerCase().includes(q) ||
            (p.nroTelefono || '').toLowerCase().includes(q)
          );
        })
      : catalogo;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Gestión de Propietarios</h1>
          <p className="page-subtitle">
            Administra personas naturales y jurídicas, consulta el catálogo global y audita actas
            societarias.
          </p>
        </div>
        <div className="page-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={refrescarListaActual}
            disabled={loading}
          >
            <IconRefresh />
            Refrescar
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            <IconPlus />
            Nuevo Propietario
          </button>
        </div>
      </div>

      {/* Pestanas y busqueda */}
      <div className="filters-bar" style={{ justifyContent: 'space-between' }}>
        <div className="tabs" role="tablist">
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'mios'}
            className={`tab-btn ${tab === 'mios' ? 'active' : ''}`}
            onClick={() => setTab('mios')}
          >
            Mis Propietarios
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'catalogo'}
            className={`tab-btn ${tab === 'catalogo' ? 'active' : ''}`}
            onClick={() => setTab('catalogo')}
          >
            Catálogo Global
          </button>
        </div>

        <div className="search-box" style={{ maxWidth: 380 }}>
          <IconSearch />
          {tab === 'mios' ? (
            <input
              type="search"
              className="input"
              placeholder="Filtrar mis propietarios por nombre, cédula, RIF..."
              value={localFilter}
              onChange={(e) => setLocalFilter(e.target.value)}
            />
          ) : (
            <input
              type="search"
              className="input"
              placeholder="Buscar en catálogo global (PostgreSQL ILIKE)..."
              value={catalogQuery}
              onChange={(e) => setCatalogQuery(e.target.value)}
            />
          )}
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              {tab === 'mios' ? 'Mis Propietarios Vinculados' : 'Catálogo Global de Propietarios'}
            </h2>
            <p className="card-subtitle tabular">
              {displayedList.length} registro{displayedList.length === 1 ? '' : 's'}
            </p>
          </div>
        </div>

        {loading ? (
          <div className="loading-box">
            <span className="spinner" />
            <span>Consultando propietarios...</span>
          </div>
        ) : displayedList.length === 0 ? (
          <div className="empty-state">
            <div className="empty-icon">
              <IconUsers width="24" height="24" />
            </div>
            <div className="empty-title">Sin propietarios para mostrar</div>
            <div className="empty-desc">
              {tab === 'mios'
                ? 'Registra un propietario o asocia uno existente desde el módulo de Asociaciones.'
                : 'No hubo coincidencias en el catálogo global para esa búsqueda.'}
            </div>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Nombre / Razón Social</th>
                  <th>Tipo</th>
                  <th>Doc. Identidad / RIF</th>
                  <th>Teléfono</th>
                  <th>Inmuebles</th>
                  <th>Documentación</th>
                  <th style={{ textAlign: 'right' }}>Acciones</th>
                </tr>
              </thead>
              <tbody>
                {displayedList.map((owner) => (
                  <tr key={owner.idPersona}>
                    <td>
                      <span className="id-chip">#{owner.idPersona}</span>
                    </td>
                    <td>
                      <div className="cell-main">{owner.nombreCompleto}</div>
                      {owner.tipoPersona === 'JURIDICA' && owner.nombreRepresentanteLegal && (
                        <div className="cell-sub">Rep.: {owner.nombreRepresentanteLegal}</div>
                      )}
                    </td>
                    <td>
                      <TipoPersonaBadge tipo={owner.tipoPersona} />
                    </td>
                    <td>
                      <div className="cell-main">{owner.docIdentidad}</div>
                      {owner.rif && <div className="cell-sub">RIF: {owner.rif}</div>}
                    </td>
                    <td>{owner.nroTelefono}</td>
                    <td>
                      <span className="badge badge-neutral">
                        {owner.inmueblesAsociados?.length ?? 0} inmueble(s)
                      </span>
                    </td>
                    <td>
                      {owner.tipoPersona === 'JURIDICA' ? (
                        <span
                          className={`badge ${
                            owner.actasVigentes ? 'badge-success' : 'badge-warning'
                          }`}
                        >
                          <span className="badge-dot" />
                          {owner.actasVigentes ? 'Actas vigentes' : 'Actas pendientes'}
                        </span>
                      ) : (
                        <span
                          className={`badge ${
                            owner.documentosCompletos ? 'badge-success' : 'badge-warning'
                          }`}
                        >
                          <span className="badge-dot" />
                          {owner.documentosCompletos ? 'Completo' : 'Incompleto'}
                        </span>
                      )}
                    </td>
                    <td>
                      <div className="table-actions">
                        <button
                          type="button"
                          className="btn btn-sm btn-secondary"
                          onClick={() => openDetail(owner.idPersona)}
                        >
                          <IconEye />
                          Detalle
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-ghost btn-icon"
                          title="Editar propietario"
                          aria-label={`Editar ${owner.nombreCompleto}`}
                          onClick={() => openEdit(owner)}
                        >
                          <IconEdit />
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-danger-soft btn-icon"
                          title="Eliminar propietario"
                          aria-label={`Eliminar ${owner.nombreCompleto}`}
                          onClick={() => setDeleteTarget(owner)}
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

      {/* Modal Crear / Editar Propietario */}
      <Modal
        open={formOpen}
        onClose={closeFormModal}
        title={editingOwner ? `Editar Propietario #${editingOwner.idPersona}` : 'Nuevo Propietario'}
        subtitle={
          editingOwner
            ? 'Actualice los datos de contacto o identificación del propietario'
            : 'Seleccione Persona Natural o Persona Jurídica y complete los campos requeridos'
        }
        size="md"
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
              form="owner-form"
              className="btn btn-primary"
              disabled={saving}
            >
              {saving ? 'Guardando...' : editingOwner ? 'Guardar Cambios' : 'Registrar Propietario'}
            </button>
          </>
        }
      >
        <form id="owner-form" onSubmit={handleSave} noValidate className="form-grid">
          {formError && (
            <div className="alert alert-danger full" style={{ gridColumn: '1 / -1' }}>
              {formError}
            </div>
          )}

          <div className="form-field full">
            <label className="form-label" htmlFor="owner-tipo">
              Tipo de Persona <span className="req">*</span>
            </label>
            <select
              id="owner-tipo"
              className="select"
              value={form.tipoPersona}
              onChange={(e) => handleTipoPersonaChange(e.target.value)}
              disabled={Boolean(editingOwner)}
            >
              <option value="NATURAL">Persona Natural</option>
              <option value="JURIDICA">Persona Jurídica (Empresa)</option>
            </select>
          </div>

          {form.tipoPersona === 'NATURAL' ? (
            <>
              {(() => {
                const st = ownerFieldState('nombres');
                return (
                  <div className="form-field">
                    <label className="form-label" htmlFor="owner-nombres">
                      Nombres <span className="req">*</span>
                    </label>
                    <input
                      id="owner-nombres"
                      type="text"
                      className={st.inputClass}
                      placeholder="Carlos Eduardo"
                      value={form.nombres}
                      onChange={(e) => setForm((f) => ({ ...f, nombres: e.target.value }))}
                      onBlur={() => markTouched('nombres')}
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
                const st = ownerFieldState('apellidos');
                return (
                  <div className="form-field">
                    <label className="form-label" htmlFor="owner-apellidos">
                      Apellidos <span className="req">*</span>
                    </label>
                    <input
                      id="owner-apellidos"
                      type="text"
                      className={st.inputClass}
                      placeholder="Mendoza Ríos"
                      value={form.apellidos}
                      onChange={(e) => setForm((f) => ({ ...f, apellidos: e.target.value }))}
                      onBlur={() => markTouched('apellidos')}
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
                const st = ownerFieldState('docIdentidad');
                return (
                  <div className="form-field">
                    <label className="form-label" htmlFor="owner-doc">
                      Cédula / Doc. Identidad <span className="req">*</span>
                    </label>
                    <input
                      id="owner-doc"
                      type="text"
                      className={st.inputClass}
                      placeholder="V-18456789"
                      value={form.docIdentidad}
                      onChange={(e) =>
                        setForm((f) => ({ ...f, docIdentidad: e.target.value.toUpperCase() }))
                      }
                      onBlur={() => markTouched('docIdentidad')}
                      aria-invalid={st.showError}
                      required
                    />
                    {st.showError ? (
                      <span className="form-error-msg" role="alert">
                        {st.message}
                      </span>
                    ) : (
                      <span className="form-hint">V, E o J seguido de "-" y solo dígitos.</span>
                    )}
                  </div>
                );
              })()}
              {(() => {
                const st = ownerFieldState('rif');
                return (
                  <div className="form-field">
                    <label className="form-label" htmlFor="owner-rif">
                      RIF <span className="req">*</span>
                    </label>
                    <input
                      id="owner-rif"
                      type="text"
                      className={st.inputClass}
                      placeholder="V-184567890"
                      value={form.rif}
                      onChange={(e) =>
                        setForm((f) => ({ ...f, rif: e.target.value.toUpperCase() }))
                      }
                      onBlur={() => markTouched('rif')}
                      aria-invalid={st.showError}
                      required
                    />
                    {st.showError ? (
                      <span className="form-error-msg" role="alert">
                        {st.message}
                      </span>
                    ) : (
                      <span className="form-hint">V, E o J seguido de "-" y solo dígitos.</span>
                    )}
                  </div>
                );
              })()}
            </>
          ) : (
            <>
              {(() => {
                const st = ownerFieldState('nombreEmpresa');
                return (
                  <div className="form-field full">
                    <label className="form-label" htmlFor="owner-empresa">
                      Nombre de la Empresa / Razón Social <span className="req">*</span>
                    </label>
                    <input
                      id="owner-empresa"
                      type="text"
                      className={st.inputClass}
                      placeholder="Inversiones Horizontes C.A."
                      value={form.nombreEmpresa}
                      onChange={(e) => setForm((f) => ({ ...f, nombreEmpresa: e.target.value }))}
                      onBlur={() => markTouched('nombreEmpresa')}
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
                const st = ownerFieldState('nombreRepresentanteLegal');
                return (
                  <div className="form-field full">
                    <label className="form-label" htmlFor="owner-rep">
                      Representante Legal <span className="req">*</span>
                    </label>
                    <input
                      id="owner-rep"
                      type="text"
                      className={st.inputClass}
                      placeholder="Ing. Alejandro Suárez"
                      value={form.nombreRepresentanteLegal}
                      onChange={(e) =>
                        setForm((f) => ({ ...f, nombreRepresentanteLegal: e.target.value }))
                      }
                      onBlur={() => markTouched('nombreRepresentanteLegal')}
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
                const st = ownerFieldState('docIdentidad');
                return (
                  <div className="form-field">
                    <label className="form-label" htmlFor="owner-doc-j">
                      RIF / Documento de Identidad <span className="req">*</span>
                    </label>
                    <input
                      id="owner-doc-j"
                      type="text"
                      className={st.inputClass}
                      placeholder="J-301234567"
                      value={form.docIdentidad}
                      onChange={(e) =>
                        setForm((f) => ({ ...f, docIdentidad: e.target.value.toUpperCase() }))
                      }
                      onBlur={() => markTouched('docIdentidad')}
                      aria-invalid={st.showError}
                      required
                    />
                    {st.showError ? (
                      <span className="form-error-msg" role="alert">
                        {st.message}
                      </span>
                    ) : (
                      <span className="form-hint">V, E o J seguido de "-" y solo dígitos.</span>
                    )}
                  </div>
                );
              })()}
            </>
          )}

          {(() => {
            const st = ownerFieldState('nroTelefono');
            return (
              <div className={`form-field ${form.tipoPersona === 'NATURAL' ? 'full' : ''}`}>
                <label className="form-label" htmlFor="owner-tel">
                  Teléfono de contacto <span className="req">*</span>
                </label>
                <input
                  id="owner-tel"
                  type="tel"
                  className={st.inputClass}
                  placeholder="+58 414-5550101"
                  value={form.nroTelefono}
                  onChange={(e) => setForm((f) => ({ ...f, nroTelefono: e.target.value }))}
                  onBlur={() => markTouched('nroTelefono')}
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
        </form>
      </Modal>

      {/* Modal Detalle Propietario + Actas Persona Juridica */}
      <Modal
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        title={detailOwner ? detailOwner.nombreCompleto : 'Detalle del Propietario'}
        subtitle={
          detailOwner
            ? `ID #${detailOwner.idPersona} • ${detailOwner.docIdentidad}`
            : ''
        }
        size="lg"
        footer={
          detailOwner && (
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => openEdit(detailOwner)}
              >
                <IconEdit />
                Editar datos
              </button>
              <button
                type="button"
                className="btn btn-primary"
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
            <span>Cargando información del propietario...</span>
          </div>
        ) : (
          detailOwner && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
              <div className="detail-grid">
                <div className="detail-item">
                  <div className="detail-label">Tipo de Persona</div>
                  <div style={{ marginTop: 4 }}>
                    <TipoPersonaBadge tipo={detailOwner.tipoPersona} />
                  </div>
                </div>
                <div className="detail-item">
                  <div className="detail-label">Teléfono</div>
                  <div className="detail-value">{detailOwner.nroTelefono}</div>
                </div>
                <div className="detail-item">
                  <div className="detail-label">Doc. Identidad</div>
                  <div className="detail-value">{detailOwner.docIdentidad}</div>
                </div>
                {detailOwner.tipoPersona === 'NATURAL' ? (
                  <div className="detail-item">
                    <div className="detail-label">RIF</div>
                    <div className="detail-value">{detailOwner.rif || '—'}</div>
                  </div>
                ) : (
                  <div className="detail-item">
                    <div className="detail-label">Representante Legal</div>
                    <div className="detail-value">
                      {detailOwner.nombreRepresentanteLegal || '—'}
                    </div>
                  </div>
                )}
              </div>

              {/* Actas para Persona Juridica */}
              {detailOwner.tipoPersona === 'JURIDICA' && (
                <div>
                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: 10,
                      marginBottom: 12,
                    }}
                  >
                    <div>
                      <h4 style={{ fontSize: 15, fontWeight: 700 }}>
                        Actas Societarias (Persona Jurídica)
                      </h4>
                      <p style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                        Cargue, audite y visualice las actas vigentes requeridas para expedientes
                        asociados.
                      </p>
                    </div>
                    <span
                      className={`badge ${
                        detailOwner.actasVigentes ? 'badge-success' : 'badge-warning'
                      }`}
                    >
                      <span className="badge-dot" />
                      {detailOwner.actasVigentes ? 'Actas vigentes' : 'Actas pendientes'}
                    </span>
                  </div>

                  <div className="form-grid">
                    {CATEGORIAS_ACTA.map(({ clave, titulo, descripcion }) => {
                      const doc =
                        clave === 'ACTA_CONJUNTIVA'
                          ? detailOwner.actaConjuntiva
                          : detailOwner.actaAsambleas;
                      return (
                        <div key={clave} className="doc-card">
                          <div className="doc-card-head">
                            <div>
                              <div className="doc-card-title">{titulo}</div>
                              <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                                {descripcion}
                              </div>
                            </div>
                            <EstadoDocumentoBadge
                              estado={doc?.estado}
                              cargado={doc?.cargado}
                              vencido={doc?.vencido}
                            />
                          </div>

                          {doc?.cargado && (
                            <div className="doc-meta">
                              <div className="doc-meta-row">
                                <span>Archivo</span>
                                <span>{doc.nombreOriginal || 'documento.pdf'}</span>
                              </div>
                              <div className="doc-meta-row">
                                <span>Tamaño / Carga</span>
                                <span>
                                  {formatBytes(doc.tamanoBytes)} • {formatDateTime(doc.fechaSubida)}
                                </span>
                              </div>
                              <div className="doc-meta-row">
                                <span>Vencimiento</span>
                                <span>{doc.fechaVencimiento || 'Sin vencimiento'}</span>
                              </div>
                            </div>
                          )}

                          {doc?.estado === 'RECHAZADO' && doc?.motivoRechazo && (
                            <div className="rejection-box">
                              <strong>Motivo rechazo:</strong> {doc.motivoRechazo}
                            </div>
                          )}

                          {(() => {
                            const vencVal = vencimientos[clave] || '';
                            const vencErr = validarFechaVencimiento(vencVal);
                            const vencSt = fieldValidationState(
                              vencVal,
                              vencErr,
                              Boolean(vencTouched[clave])
                            );
                            return (
                              <div className="form-field">
                                <label className="form-label" htmlFor={`venc-${clave}`}>
                                  Fecha de vencimiento (opcional)
                                </label>
                                <input
                                  id={`venc-${clave}`}
                                  type="date"
                                  className={vencSt.inputClass}
                                  value={vencVal}
                                  onChange={(e) =>
                                    setVencimientos((prev) => ({ ...prev, [clave]: e.target.value }))
                                  }
                                  onBlur={() =>
                                    setVencTouched((prev) => ({ ...prev, [clave]: true }))
                                  }
                                  aria-invalid={vencSt.showError}
                                />
                                {vencSt.showError && (
                                  <span className="form-error-msg" role="alert">
                                    {vencSt.message}
                                  </span>
                                )}
                              </div>
                            );
                          })()}

                          <PdfDropZone
                            label={doc?.cargado ? 'Reemplazar acta PDF' : 'Subir acta PDF'}
                            uploading={uploadingActa === clave}
                            onFileSelected={(file) => handleUploadActa(clave, file)}
                          />

                          {doc?.cargado && (
                            <>
                              <button
                                type="button"
                                className="btn btn-sm btn-secondary"
                                onClick={() =>
                                  setPdfPreview({
                                    open: true,
                                    idDocumento: doc.idDocumento,
                                    titulo: `${titulo} — ${detailOwner.nombreEmpresa}`,
                                    nombreArchivo: doc.nombreOriginal,
                                  })
                                }
                              >
                                <IconEye />
                                Ver PDF en visor
                              </button>

                              <AuditControls
                                currentEstado={doc.estado}
                                busy={auditingActa === clave}
                                docLabel={titulo}
                                onChangeEstado={(estado, motivo) =>
                                  handleAuditActa(clave, estado, motivo)
                                }
                              />
                            </>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}

              {/* Inmuebles Asociados */}
              <div>
                <h4 style={{ fontSize: 15, fontWeight: 700, marginBottom: 10 }}>
                  Inmuebles Asociados ({detailOwner.inmueblesAsociados?.length ?? 0})
                </h4>
                {!detailOwner.inmueblesAsociados?.length ? (
                  <div className="alert alert-info">
                    Este propietario aún no tiene inmuebles asociados. Puede vincularlo desde el
                    módulo de Asociaciones.
                  </div>
                ) : (
                  <div className="table-wrap" style={{ border: '1px solid var(--border)', borderRadius: 'var(--radius-md)' }}>
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>ID</th>
                          <th>Tipo</th>
                          <th>Dirección</th>
                          <th>Expediente</th>
                          <th style={{ textAlign: 'right' }}>Acceso</th>
                        </tr>
                      </thead>
                      <tbody>
                        {detailOwner.inmueblesAsociados.map((prop) => (
                          <tr key={prop.idPropiedad}>
                            <td>
                              <span className="id-chip">#{prop.idPropiedad}</span>
                            </td>
                            <td className="cell-main">{labelTipoPropiedad(prop.tipoPropiedad)}</td>
                            <td>{prop.direccion}</td>
                            <td>
                              <EstadoExpedienteBadge estado={prop.estadoExpediente} />
                            </td>
                            <td>
                              <div className="table-actions">
                                <Link
                                  to={`/expedientes/${prop.idPropiedad}`}
                                  className="btn btn-sm btn-primary"
                                  onClick={() => setDetailOpen(false)}
                                >
                                  <IconFolderDoc />
                                  Expediente
                                </Link>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          )
        )}
      </Modal>

      <PdfViewerModal
        open={pdfPreview.open}
        idDocumento={pdfPreview.idDocumento}
        titulo={pdfPreview.titulo}
        nombreArchivo={pdfPreview.nombreArchivo}
        onClose={() => setPdfPreview((p) => ({ ...p, open: false }))}
      />

      <ConfirmModal
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        loading={deleting}
        title="Eliminar propietario"
        confirmLabel="Sí, eliminar"
        message={
          deleteTarget
            ? `¿Está seguro de eliminar a ${deleteTarget.nombreCompleto}? Solo es posible eliminar propietarios sin inmuebles asociados.`
            : ''
        }
      />
    </div>
  );
}
