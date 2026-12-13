import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { expedientesApi, propiedadesApi } from '../api/endpoints';
import { AuditControls } from '../components/AuditControls';
import {
  EstadoDocumentoBadge,
  EstadoExpedienteBadge,
  EstadoPropiedadBadge,
} from '../components/Badges';
import {
  IconBuilding,
  IconCheckCircle,
  IconEye,
  IconFolderDoc,
  IconPlus,
  IconRefresh,
  IconShield,
} from '../components/Icons';
import { PdfDropZone } from '../components/PdfDropZone';
import { PdfViewerModal } from '../components/PdfViewerModal';
import { useToast } from '../context/ToastContext';
import {
  CATEGORIAS_OBLIGATORIAS,
  formatBytes,
  formatDateTime,
  labelTipoPropiedad,
} from '../utils/format';
import {
  fieldValidationState,
  validarFechaVencimiento,
  validarRequerido,
} from '../utils/validators';

const MANDATORY_KEYS = new Set(CATEGORIAS_OBLIGATORIAS.map((c) => c.clave));

export function ExpedientesPage() {
  const { idPropiedad: routePropId } = useParams();
  const navigate = useNavigate();
  const toast = useToast();

  const [propiedades, setPropiedades] = useState([]);
  const [loadingProps, setLoadingProps] = useState(true);
  const [selectedPropId, setSelectedPropId] = useState(routePropId || '');

  const [expediente, setExpediente] = useState(null);
  const [loadingExp, setLoadingExp] = useState(false);
  const [validating, setValidating] = useState(false);

  const [busyKey, setBusyKey] = useState('');
  const [uploadingKey, setUploadingKey] = useState('');

  // Formulario documento opcional
  const [optNombre, setOptNombre] = useState('');
  const [optNombreTouched, setOptNombreTouched] = useState(false);
  const [optFile, setOptFile] = useState(null);
  const [uploadingOpt, setUploadingOpt] = useState(false);

  // Fechas de vencimiento para actas juridicas: key = `${idEntidad}:${clave}`
  const [actaVencimientos, setActaVencimientos] = useState({});
  const [actaVencTouched, setActaVencTouched] = useState({});

  // Visor PDF embebido
  const [pdfModal, setPdfModal] = useState({
    open: false,
    idDocumento: '',
    titulo: '',
    nombreArchivo: '',
  });

  useEffect(() => {
    if (routePropId) {
      setSelectedPropId(routePropId);
    }
  }, [routePropId]);

  const cargarPropiedades = useCallback(async () => {
    setLoadingProps(true);
    try {
      const list = await propiedadesApi.listar();
      setPropiedades(list || []);
      if (!routePropId && list?.length > 0) {
        setSelectedPropId((prev) => prev || list[0].idPropiedad);
      }
    } catch (err) {
      toast.error(err.message || 'No se pudieron cargar las propiedades.');
    } finally {
      setLoadingProps(false);
    }
  }, [routePropId, toast]);

  const cargarExpediente = useCallback(
    async (idProp) => {
      if (!idProp) {
        setExpediente(null);
        return;
      }
      setLoadingExp(true);
      try {
        const res = await expedientesApi.obtener(idProp);
        setExpediente(res);
        // Inicializar fechas de vencimiento conocidas de actas
        const nextVenc = {};
        for (const item of res?.items || []) {
          if (item.ambito === 'PERSONA') {
            nextVenc[`${item.idEntidad}:${item.clave}`] = item.documento?.fechaVencimiento || '';
          }
        }
        setActaVencimientos((prev) => ({ ...nextVenc, ...prev }));
      } catch (err) {
        toast.error(err.message || 'No se pudo cargar el expediente.');
        setExpediente(null);
      } finally {
        setLoadingExp(false);
      }
    },
    [toast]
  );

  useEffect(() => {
    cargarPropiedades();
  }, [cargarPropiedades]);

  useEffect(() => {
    if (selectedPropId) {
      cargarExpediente(selectedPropId);
    }
  }, [selectedPropId, cargarExpediente]);

  const handleSelectProperty = (nextId) => {
    setSelectedPropId(nextId);
    setActaVencimientos({});
    setActaVencTouched({});
    setOptNombreTouched(false);
    if (nextId) {
      navigate(`/expedientes/${nextId}`, { replace: true });
    }
  };

  const optNombreError = validarRequerido(optNombre, 'nombre del documento', 150);
  const optNombreState = fieldValidationState(optNombre, optNombreError, optNombreTouched);

  const handleValidar = async () => {
    if (!selectedPropId) return;
    setValidating(true);
    try {
      const res = await expedientesApi.validar(selectedPropId);
      setExpediente(res);
      if (res.completo) {
        toast.success('Expediente COMPLETO. Todos los requisitos están vigentes y aprobados.');
      } else {
        toast.warning(
          `Expediente PENDIENTE (${res.pendientes?.length ?? 0} requisito(s) por completar).`
        );
      }
      cargarPropiedades();
    } catch (err) {
      toast.error(err.message || 'No se pudo validar el expediente.');
    } finally {
      setValidating(false);
    }
  };

  const handleUploadMandatory = async (categoria, file) => {
    if (!selectedPropId) return;
    setUploadingKey(categoria);
    try {
      await expedientesApi.cargarDocumentoPropiedad(selectedPropId, categoria, file);
      toast.success('Documento PDF cargado correctamente.');
      await cargarExpediente(selectedPropId);
    } catch (err) {
      toast.error(err.message || 'No se pudo subir el documento PDF.');
    } finally {
      setUploadingKey('');
    }
  };

  const handleAddOptional = async (e) => {
    e.preventDefault();
    if (!selectedPropId) return;
    setOptNombreTouched(true);
    if (optNombreError) {
      toast.warning(optNombreError);
      return;
    }
    if (!optFile) {
      toast.warning('Seleccione o arrastre un archivo PDF.');
      return;
    }
    setUploadingOpt(true);
    try {
      await expedientesApi.agregarDocumentoOpcional(selectedPropId, optNombre.trim(), optFile);
      toast.success(`Documento opcional "${optNombre.trim()}" agregado.`);
      setOptNombre('');
      setOptNombreTouched(false);
      setOptFile(null);
      await cargarExpediente(selectedPropId);
    } catch (err) {
      toast.error(err.message || 'No se pudo agregar el documento opcional.');
    } finally {
      setUploadingOpt(false);
    }
  };

  const handleAuditPropDoc = async (clave, estado, motivo) => {
    if (!selectedPropId) return;
    setBusyKey(`PROP:${clave}`);
    try {
      const updatedExp = await expedientesApi.cambiarEstadoDocumento(
        selectedPropId,
        clave,
        estado,
        motivo
      );
      setExpediente(updatedExp);
      toast.success(`Estado actualizado a ${estado}.`);
      cargarPropiedades();
    } catch (err) {
      toast.error(err.message || 'No se pudo auditar el documento.');
    } finally {
      setBusyKey('');
    }
  };

  const handleUploadActa = async (idPersona, categoria, file) => {
    const k = `${idPersona}:${categoria}`;
    setUploadingKey(k);
    try {
      await expedientesApi.cargarActa(idPersona, categoria, file, actaVencimientos[k] || '');
      toast.success('Acta societaria cargada correctamente.');
      await cargarExpediente(selectedPropId);
      cargarPropiedades();
    } catch (err) {
      toast.error(err.message || 'No se pudo cargar el acta PDF.');
    } finally {
      setUploadingKey('');
    }
  };

  const handleAuditActa = async (idPersona, categoria, estado, motivo) => {
    const k = `ACTA:${idPersona}:${categoria}`;
    setBusyKey(k);
    try {
      const res = await expedientesApi.cambiarEstadoActa(idPersona, categoria, estado, motivo);
      toast.success(res?.mensaje || 'Estado del acta actualizado.');
      await cargarExpediente(selectedPropId);
      cargarPropiedades();
    } catch (err) {
      toast.error(err.message || 'No se pudo auditar el acta.');
    } finally {
      setBusyKey('');
    }
  };

  const items = expediente?.items || [];
  const mandatoryMap = new Map(
    items
      .filter((i) => i.ambito === 'PROPIEDAD' && MANDATORY_KEYS.has(i.clave))
      .map((i) => [i.clave, i])
  );
  const optionalItems = items.filter(
    (i) => i.ambito === 'PROPIEDAD' && !MANDATORY_KEYS.has(i.clave)
  );
  const actaItems = items.filter((i) => i.ambito === 'PERSONA');

  const openViewer = (doc, titulo) => {
    if (!doc?.idDocumento) return;
    setPdfModal({
      open: true,
      idDocumento: doc.idDocumento,
      titulo,
      nombreArchivo: doc.nombreOriginal || 'documento.pdf',
    });
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Expedientes y Auditoría PDF</h1>
          <p className="page-subtitle">
            Carga documentos obligatorios y opcionales, audita estados legales y previsualiza PDFs
            con control de acceso.
          </p>
        </div>
        <div className="page-actions">
          {selectedPropId && (
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => cargarExpediente(selectedPropId)}
                disabled={loadingExp}
              >
                <IconRefresh />
                Refrescar
              </button>
              <button
                type="button"
                className="btn btn-amber"
                onClick={handleValidar}
                disabled={validating || loadingExp}
              >
                <IconShield />
                {validating ? 'Validando...' : 'Validar Expediente'}
              </button>
            </>
          )}
        </div>
      </div>

      {/* Selector de propiedad */}
      <div className="filters-bar" style={{ justifyContent: 'space-between' }}>
        {loadingProps ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '4px 0' }}>
            <span className="spinner spinner-sm" />
            <span>Cargando propiedades...</span>
          </div>
        ) : propiedades.length === 0 ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
            <span style={{ color: 'var(--text-secondary)' }}>
              No tienes propiedades registradas todavía.
            </span>
            <Link to="/propiedades" className="btn btn-sm btn-primary">
              Registrar Propiedad
            </Link>
          </div>
        ) : (
          <>
            <div className="form-field" style={{ flex: '1 1 360px', maxWidth: 620 }}>
              <label className="form-label" htmlFor="exp-prop-select">
                Propiedad del Expediente
              </label>
              <select
                id="exp-prop-select"
                className="select"
                value={selectedPropId}
                onChange={(e) => handleSelectProperty(e.target.value)}
              >
                {propiedades.map((p) => (
                  <option key={p.idPropiedad} value={p.idPropiedad}>
                    #{p.idPropiedad} — {labelTipoPropiedad(p.tipoPropiedad)} • {p.direccion} (
                    {p.estadoExpediente})
                  </option>
                ))}
              </select>
            </div>

            {expediente?.propiedad && (
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                <EstadoPropiedadBadge estado={expediente.propiedad.estado} />
                <EstadoExpedienteBadge estado={expediente.estadoExpediente} />
              </div>
            )}
          </>
        )}
      </div>

      {loadingExp ? (
        <div className="card">
          <div className="loading-box">
            <span className="spinner" />
            <span>Cargando expediente y documentos...</span>
          </div>
        </div>
      ) : !expediente ? (
        propiedades.length > 0 && (
          <div className="card">
            <div className="empty-state">
              <div className="empty-icon">
                <IconFolderDoc width="24" height="24" />
              </div>
              <div className="empty-title">Seleccione una propiedad</div>
              <div className="empty-desc">
                Elija un inmueble en el selector superior para auditar su expediente documental.
              </div>
            </div>
          </div>
        )
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 22 }}>
          {/* Banner COMPLETO / PENDIENTE + Checklist */}
          <div className={`expediente-banner ${expediente.completo ? 'completo' : 'pendiente'}`}>
            <div style={{ flex: '1 1 380px' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                <EstadoExpedienteBadge estado={expediente.estadoExpediente} />
                <h2 style={{ fontSize: 18, fontWeight: 800 }}>
                  {expediente.completo
                    ? 'Expediente Completo y Validado'
                    : 'Expediente Pendiente de Requisitos'}
                </h2>
              </div>

              {expediente.completo ? (
                <p style={{ marginTop: 8, fontSize: 13.5, color: 'var(--success)' }}>
                  <IconCheckCircle
                    width="15"
                    height="15"
                    style={{ verticalAlign: 'text-bottom', marginRight: 6 }}
                  />
                  Todos los documentos obligatorios, porcentajes de copropiedad (100%) y actas
                  jurídicas vigentes cumplen con los requisitos de GG Conexiones.
                </p>
              ) : (
                <>
                  <p style={{ marginTop: 6, fontSize: 13, color: 'var(--text-secondary)' }}>
                    Requisitos pendientes detectados por el evaluador:
                  </p>
                  <ul className="checklist-list">
                    {(expediente.pendientes || []).map((reqText, idx) => (
                      <li key={idx}>
                        <span className="checklist-dot" />
                        <span>{reqText}</span>
                      </li>
                    ))}
                  </ul>
                </>
              )}
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 8, alignItems: 'flex-end' }}>
              <button
                type="button"
                className="btn btn-primary"
                onClick={handleValidar}
                disabled={validating}
              >
                <IconShield />
                {validating ? 'Validando...' : 'Validar Expediente'}
              </button>
              <Link to="/asociaciones" className="btn btn-sm btn-secondary">
                <IconBuilding />
                Gestionar Copropiedad
              </Link>
            </div>
          </div>

          {/* 1. Documentos Obligatorios del Inmueble */}
          <section>
            <div style={{ marginBottom: 12 }}>
              <h2 style={{ fontSize: 17, fontWeight: 800 }}>Documentos Obligatorios del Inmueble</h2>
              <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                Los tres documentos deben estar cargados en formato PDF y auditados en estado{' '}
                <strong>PROCESADO</strong>.
              </p>
            </div>

            <div className="doc-grid">
              {CATEGORIAS_OBLIGATORIAS.map(({ clave, titulo, descripcion }) => {
                const item = mandatoryMap.get(clave);
                const doc = item?.documento;
                const cargado = Boolean(doc?.cargado);

                return (
                  <div key={clave} className="doc-card">
                    <div className="doc-card-head">
                      <div>
                        <div className="doc-card-title">{titulo}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>
                          {descripcion}
                        </div>
                      </div>
                      <EstadoDocumentoBadge
                        estado={doc?.estado}
                        cargado={cargado}
                        vencido={doc?.vencido}
                      />
                    </div>

                    {cargado ? (
                      <div className="doc-meta">
                        <div className="doc-meta-row">
                          <span>Archivo</span>
                          <span>{doc.nombreOriginal || 'documento.pdf'}</span>
                        </div>
                        <div className="doc-meta-row">
                          <span>Tamaño</span>
                          <span className="tabular">{formatBytes(doc.tamanoBytes)}</span>
                        </div>
                        <div className="doc-meta-row">
                          <span>Subido</span>
                          <span className="tabular">{formatDateTime(doc.fechaSubida)}</span>
                        </div>
                      </div>
                    ) : (
                      <div className="doc-meta" style={{ color: 'var(--text-muted)' }}>
                        Aún no se ha cargado un PDF para esta categoría.
                      </div>
                    )}

                    {doc?.estado === 'RECHAZADO' && doc?.motivoRechazo && (
                      <div className="rejection-box">
                        <strong>Motivo rechazo:</strong> {doc.motivoRechazo}
                      </div>
                    )}

                    <PdfDropZone
                      label={cargado ? 'Reemplazar PDF' : 'Cargar PDF'}
                      uploading={uploadingKey === clave}
                      onFileSelected={(file) => handleUploadMandatory(clave, file)}
                    />

                    {cargado && (
                      <>
                        <button
                          type="button"
                          className="btn btn-sm btn-secondary"
                          onClick={() => openViewer(doc, `${titulo} — Propiedad #${selectedPropId}`)}
                        >
                          <IconEye />
                          Ver PDF
                        </button>

                        <AuditControls
                          currentEstado={doc.estado}
                          busy={busyKey === `PROP:${clave}`}
                          docLabel={titulo}
                          onChangeEstado={(estado, motivo) =>
                            handleAuditPropDoc(clave, estado, motivo)
                          }
                        />
                      </>
                    )}
                  </div>
                );
              })}
            </div>
          </section>

          {/* 2. Documentos Opcionales */}
          <section className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">Documentos Opcionales / Anexos</h2>
                <p className="card-subtitle">
                  Planos, solvencias de condominio, autorizaciones, poderes u otros anexos PDF
                </p>
              </div>
              <span className="badge badge-neutral">{optionalItems.length} anexo(s)</span>
            </div>

            <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
              <form onSubmit={handleAddOptional} noValidate className="optional-upload-form">
                <div className="form-field">
                  <label className="form-label" htmlFor="opt-doc-name">
                    Nombre del documento opcional <span className="req">*</span>
                  </label>
                  <input
                    id="opt-doc-name"
                    type="text"
                    className={optNombreState.inputClass}
                    placeholder="Ej. Solvencia de Condominio, Plano Arquitectónico"
                    value={optNombre}
                    onChange={(e) => setOptNombre(e.target.value)}
                    onBlur={() => setOptNombreTouched(true)}
                    aria-invalid={optNombreState.showError}
                    required
                  />
                  {optNombreState.showError && (
                    <span className="form-error-msg" role="alert">
                      {optNombreState.message}
                    </span>
                  )}
                </div>

                <div className="form-field">
                  <span className="form-label">
                    Archivo PDF <span className="req">*</span>
                  </span>
                  <PdfDropZone
                    label={optFile ? `Seleccionado: ${optFile.name}` : 'Seleccionar o arrastrar PDF'}
                    hint={optFile ? formatBytes(optFile.size) : 'Solo .pdf (máx. 25 MB)'}
                    disabled={uploadingOpt}
                    onFileSelected={(file) => setOptFile(file)}
                  />
                </div>

                <button
                  type="submit"
                  className="btn btn-primary"
                  style={{ height: 42 }}
                  disabled={uploadingOpt}
                >
                  <IconPlus />
                  {uploadingOpt ? 'Agregando...' : 'Agregar'}
                </button>
              </form>

              {optionalItems.length === 0 ? (
                <p style={{ fontSize: 13, color: 'var(--text-secondary)', textAlign: 'center', padding: '8px 0' }}>
                  No hay documentos opcionales cargados en este expediente.
                </p>
              ) : (
                <div className="doc-grid">
                  {optionalItems.map((item) => {
                    const doc = item.documento;
                    return (
                      <div key={item.clave} className="doc-card">
                        <div className="doc-card-head">
                          <div className="doc-card-title">{item.etiqueta}</div>
                          <EstadoDocumentoBadge
                            estado={doc?.estado || item.estado}
                            cargado={item.cargado}
                            vencido={item.vencido}
                          />
                        </div>

                        {doc?.cargado && (
                          <div className="doc-meta">
                            <div className="doc-meta-row">
                              <span>Archivo</span>
                              <span>{doc.nombreOriginal}</span>
                            </div>
                            <div className="doc-meta-row">
                              <span>Tamaño / Subida</span>
                              <span className="tabular">
                                {formatBytes(doc.tamanoBytes)} • {formatDateTime(doc.fechaSubida)}
                              </span>
                            </div>
                          </div>
                        )}

                        {doc?.estado === 'RECHAZADO' && doc?.motivoRechazo && (
                          <div className="rejection-box">
                            <strong>Motivo rechazo:</strong> {doc.motivoRechazo}
                          </div>
                        )}

                        {doc?.cargado && (
                          <>
                            <button
                              type="button"
                              className="btn btn-sm btn-secondary"
                              onClick={() => openViewer(doc, item.etiqueta)}
                            >
                              <IconEye />
                              Ver PDF
                            </button>

                            <AuditControls
                              currentEstado={doc.estado}
                              busy={busyKey === `PROP:${item.clave}`}
                              docLabel={item.etiqueta}
                              onChangeEstado={(estado, motivo) =>
                                handleAuditPropDoc(item.clave, estado, motivo)
                              }
                            />
                          </>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          </section>

          {/* 3. Actas de Propietarios Juridicos Asociados */}
          <section className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">Actas de Propietarios Jurídicos Asociados</h2>
                <p className="card-subtitle">
                  Requeridas cuando alguno de los copropietarios asociados es una Persona Jurídica
                </p>
              </div>
              <span className="badge badge-primary">{actaItems.length} acta(s)</span>
            </div>

            <div className="card-body">
              {actaItems.length === 0 ? (
                <p style={{ fontSize: 13, color: 'var(--text-secondary)', textAlign: 'center', padding: '8px 0' }}>
                  Esta propiedad no tiene propietarios jurídicos asociados actualmente.
                </p>
              ) : (
                <div className="doc-grid-2">
                  {actaItems.map((item) => {
                    const doc = item.documento;
                    const key = `${item.idEntidad}:${item.clave}`;
                    const cargado = Boolean(doc?.cargado);

                    return (
                      <div key={key} className="doc-card">
                        <div className="doc-card-head">
                          <div>
                            <div className="doc-card-title">{item.etiqueta}</div>
                            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                              Propietario Jurídico #{item.idEntidad}
                            </div>
                          </div>
                          <EstadoDocumentoBadge
                            estado={doc?.estado || item.estado}
                            cargado={cargado}
                            vencido={Boolean(doc?.vencido || item.vencido)}
                          />
                        </div>

                        {cargado ? (
                          <div className="doc-meta">
                            <div className="doc-meta-row">
                              <span>Archivo</span>
                              <span>{doc.nombreOriginal}</span>
                            </div>
                            <div className="doc-meta-row">
                              <span>Tamaño / Subida</span>
                              <span className="tabular">
                                {formatBytes(doc.tamanoBytes)} • {formatDateTime(doc.fechaSubida)}
                              </span>
                            </div>
                            <div className="doc-meta-row">
                              <span>Vencimiento</span>
                              <span className="tabular">
                                {doc.fechaVencimiento || 'Sin vencimiento'}
                              </span>
                            </div>
                          </div>
                        ) : (
                          <div className="doc-meta" style={{ color: 'var(--text-muted)' }}>
                            Sin archivo PDF cargado para esta acta.
                          </div>
                        )}

                        {doc?.estado === 'RECHAZADO' && doc?.motivoRechazo && (
                          <div className="rejection-box">
                            <strong>Motivo rechazo:</strong> {doc.motivoRechazo}
                          </div>
                        )}

                        {(() => {
                          const vencVal = actaVencimientos[key] ?? '';
                          const vencErr = validarFechaVencimiento(vencVal);
                          const vencSt = fieldValidationState(
                            vencVal,
                            vencErr,
                            Boolean(actaVencTouched[key])
                          );
                          return (
                            <div className="form-field">
                              <label className="form-label" htmlFor={`exp-venc-${key}`}>
                                Fecha de vencimiento (opcional)
                              </label>
                              <input
                                id={`exp-venc-${key}`}
                                type="date"
                                className={vencSt.inputClass}
                                value={vencVal}
                                onChange={(e) =>
                                  setActaVencimientos((prev) => ({ ...prev, [key]: e.target.value }))
                                }
                                onBlur={() =>
                                  setActaVencTouched((prev) => ({ ...prev, [key]: true }))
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
                          label={cargado ? 'Reemplazar acta PDF' : 'Cargar acta PDF'}
                          uploading={uploadingKey === key}
                          onFileSelected={(file) =>
                            handleUploadActa(item.idEntidad, item.clave, file)
                          }
                        />

                        {cargado && (
                          <>
                            <button
                              type="button"
                              className="btn btn-sm btn-secondary"
                              onClick={() => openViewer(doc, item.etiqueta)}
                            >
                              <IconEye />
                              Ver PDF
                            </button>

                            <AuditControls
                              currentEstado={doc.estado}
                              busy={busyKey === `ACTA:${key}`}
                              docLabel={item.etiqueta}
                              onChangeEstado={(estado, motivo) =>
                                handleAuditActa(item.idEntidad, item.clave, estado, motivo)
                              }
                            />
                          </>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          </section>
        </div>
      )}

      <PdfViewerModal
        open={pdfModal.open}
        idDocumento={pdfModal.idDocumento}
        titulo={pdfModal.titulo}
        nombreArchivo={pdfModal.nombreArchivo}
        onClose={() => setPdfModal((p) => ({ ...p, open: false }))}
      />
    </div>
  );
}
