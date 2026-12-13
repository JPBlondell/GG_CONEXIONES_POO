import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { asociacionesApi, propiedadesApi, propietariosApi } from '../api/endpoints';
import { EstadoExpedienteBadge, TipoPersonaBadge } from '../components/Badges';
import { ConfirmModal } from '../components/ConfirmModal';
import {
  IconBuilding,
  IconFolderDoc,
  IconLink,
  IconRefresh,
  IconSearch,
  IconTrash,
} from '../components/Icons';
import { useToast } from '../context/ToastContext';
import { labelTipoPropiedad } from '../utils/format';
import { fieldValidationState, validarPorcentaje } from '../utils/validators';

const SEGMENT_COLORS = ['#0B2265', '#F59600', '#157F3D', '#2D5BD1', '#C27400', '#5E3A9B'];

export function AsociacionesPage() {
  const toast = useToast();

  const [propiedades, setPropiedades] = useState([]);
  const [loadingProps, setLoadingProps] = useState(true);
  const [selectedPropId, setSelectedPropId] = useState('');

  const [asociacionData, setAsociacionData] = useState(null);
  const [loadingAssoc, setLoadingAssoc] = useState(false);

  const [searchQuery, setSearchQuery] = useState('');
  const [catalogOwners, setCatalogOwners] = useState([]);
  const [searchingCatalog, setSearchingCatalog] = useState(false);
  const [selectedOwner, setSelectedOwner] = useState(null);
  const [porcentaje, setPorcentaje] = useState('');
  const [pctTouched, setPctTouched] = useState(false);
  const [associating, setAssociating] = useState(false);

  const [disassocTarget, setDisassocTarget] = useState(null);
  const [disassociating, setDisassociating] = useState(false);

  const cargarPropiedades = useCallback(async () => {
    setLoadingProps(true);
    try {
      const list = await propiedadesApi.listar();
      setPropiedades(list || []);
      if (list?.length > 0) {
        setSelectedPropId((prev) => prev || list[0].idPropiedad);
      }
    } catch (err) {
      toast.error(err.message || 'No se pudieron cargar las propiedades.');
    } finally {
      setLoadingProps(false);
    }
  }, [toast]);

  const cargarAsociaciones = useCallback(
    async (idProp) => {
      if (!idProp) {
        setAsociacionData(null);
        return;
      }
      setLoadingAssoc(true);
      try {
        const res = await asociacionesApi.listarPorPropiedad(idProp);
        setAsociacionData(res);
      } catch (err) {
        toast.error(err.message || 'No se pudieron cargar los copropietarios.');
      } finally {
        setLoadingAssoc(false);
      }
    },
    [toast]
  );

  useEffect(() => {
    cargarPropiedades();
  }, [cargarPropiedades]);

  useEffect(() => {
    if (selectedPropId) {
      cargarAsociaciones(selectedPropId);
    }
  }, [selectedPropId, cargarAsociaciones]);

  useEffect(() => {
    const timer = window.setTimeout(async () => {
      setSearchingCatalog(true);
      try {
        const list = await propietariosApi.buscarCatalogo(searchQuery);
        setCatalogOwners(list || []);
      } catch (err) {
        toast.error(err.message || 'Error al buscar en el catálogo global.');
      } finally {
        setSearchingCatalog(false);
      }
    }, 240);
    return () => window.clearTimeout(timer);
  }, [searchQuery, toast]);

  const selectedProp = propiedades.find((p) => p.idPropiedad === selectedPropId);
  const asignado = Number(asociacionData?.porcentajeAsignado ?? 0);
  const disponible = Number(asociacionData?.porcentajeDisponible ?? 100);
  const copropietarios = asociacionData?.propietarios ?? [];
  const associatedIds = new Set(copropietarios.map((p) => p.idPersona));

  const pctError = validarPorcentaje(porcentaje, disponible);
  const pctState = fieldValidationState(porcentaje, pctError, pctTouched, 'input tabular');

  const handleAsociar = async (e) => {
    e.preventDefault();
    if (!selectedPropId || !selectedOwner) {
      toast.warning('Seleccione una propiedad y un propietario del catálogo.');
      return;
    }

    setPctTouched(true);
    if (pctError) {
      toast.error(pctError);
      return;
    }

    const pct = Number(String(porcentaje).trim().replace(',', '.'));

    setAssociating(true);
    try {
      const res = await asociacionesApi.asociar({
        idPersona: selectedOwner.idPersona,
        idPropiedad: selectedPropId,
        porcentaje: pct,
      });
      toast.success(res?.mensaje || 'Propietario asociado correctamente.');
      setSelectedOwner(null);
      setPorcentaje('');
      setPctTouched(false);
      await cargarAsociaciones(selectedPropId);
      cargarPropiedades();
    } catch (err) {
      toast.error(err.message || 'No se pudo asociar el propietario.');
    } finally {
      setAssociating(false);
    }
  };

  const handleDesasociar = async () => {
    if (!disassocTarget || !selectedPropId) return;
    setDisassociating(true);
    try {
      const res = await asociacionesApi.desasociar({
        idPersona: disassocTarget.idPersona,
        idPropiedad: selectedPropId,
      });
      toast.success(res?.mensaje || 'Propietario desasociado correctamente.');
      setDisassocTarget(null);
      await cargarAsociaciones(selectedPropId);
      cargarPropiedades();
    } catch (err) {
      toast.error(err.message || 'No se pudo desasociar el propietario.');
    } finally {
      setDisassociating(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Asociaciones y Copropiedad</h1>
          <p className="page-subtitle">
            Vincula propietarios a cada inmueble y controla la distribución exacta de participación
            hasta completar el 100%.
          </p>
        </div>
        <div className="page-actions">
          {selectedPropId && (
            <Link to={`/expedientes/${selectedPropId}`} className="btn btn-amber">
              <IconFolderDoc />
              Ver Expediente
            </Link>
          )}
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => selectedPropId && cargarAsociaciones(selectedPropId)}
            disabled={loadingAssoc}
          >
            <IconRefresh />
            Actualizar
          </button>
        </div>
      </div>

      {/* Selector de Propiedad + Barra 0%-100% */}
      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-body">
          {loadingProps ? (
            <div className="loading-box" style={{ padding: 20 }}>
              <span className="spinner" />
              <span>Cargando propiedades...</span>
            </div>
          ) : propiedades.length === 0 ? (
            <div className="empty-state" style={{ padding: 24 }}>
              <div className="empty-icon">
                <IconBuilding width="24" height="24" />
              </div>
              <div className="empty-title">No hay propiedades disponibles</div>
              <div className="empty-desc">
                Primero registra una propiedad en el módulo de Propiedades para asignar
                copropietarios.
              </div>
              <Link to="/propiedades" className="btn btn-primary" style={{ marginTop: 14 }}>
                Ir a Propiedades
              </Link>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
              <div
                style={{
                  display: 'flex',
                  flexWrap: 'wrap',
                  alignItems: 'flex-end',
                  justifyContent: 'space-between',
                  gap: 14,
                }}
              >
                <div className="form-field" style={{ flex: '1 1 360px', maxWidth: 560 }}>
                  <label className="form-label" htmlFor="assoc-prop-select">
                    Seleccionar Propiedad
                  </label>
                  <select
                    id="assoc-prop-select"
                    className="select"
                    value={selectedPropId}
                    onChange={(e) => {
                      setSelectedPropId(e.target.value);
                      setSelectedOwner(null);
                      setPorcentaje('');
                      setPctTouched(false);
                    }}
                  >
                    {propiedades.map((p) => (
                      <option key={p.idPropiedad} value={p.idPropiedad}>
                        #{p.idPropiedad} — {labelTipoPropiedad(p.tipoPropiedad)} • {p.direccion} (
                        {p.estadoExpediente})
                      </option>
                    ))}
                  </select>
                </div>

                {selectedProp && (
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <EstadoExpedienteBadge estado={selectedProp.estadoExpediente} />
                  </div>
                )}
              </div>

              {/* Medidor visual 0% - 100% */}
              <div className="equity-meter">
                <div className="equity-stats">
                  <div>
                    <div
                      style={{
                        fontSize: 12,
                        fontWeight: 700,
                        textTransform: 'uppercase',
                        letterSpacing: '0.05em',
                        color: 'var(--text-secondary)',
                      }}
                    >
                      Participación Asignada
                    </div>
                    <div className="equity-big">
                      {asignado.toFixed(2)}%
                      <span
                        style={{
                          fontSize: 14,
                          fontWeight: 600,
                          color: disponible > 0 ? 'var(--warning)' : 'var(--success)',
                          marginLeft: 10,
                        }}
                      >
                        ({disponible.toFixed(2)}% disponible)
                      </span>
                    </div>
                  </div>
                  <span
                    className={`badge ${
                      Math.abs(asignado - 100) < 0.005 ? 'badge-success' : 'badge-warning'
                    }`}
                  >
                    <span className="badge-dot" />
                    {Math.abs(asignado - 100) < 0.005
                      ? 'Copropiedad completa (100%)'
                      : `Falta ${disponible.toFixed(2)}% por asignar`}
                  </span>
                </div>

                <div className="equity-segments" role="progressbar" aria-valuenow={asignado} aria-valuemin={0} aria-valuemax={100}>
                  {copropietarios.map((owner, idx) => {
                    const pct = Number(owner.porcentajeParticipacion ?? 0);
                    return (
                      <div
                        key={owner.idPersona}
                        className="equity-seg"
                        style={{
                          width: `${Math.min(100, Math.max(0, pct))}%`,
                          background: SEGMENT_COLORS[idx % SEGMENT_COLORS.length],
                        }}
                        title={`${owner.nombreCompleto}: ${pct.toFixed(2)}%`}
                      />
                    );
                  })}
                </div>

                {copropietarios.length > 0 && (
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, fontSize: 12 }}>
                    {copropietarios.map((owner, idx) => (
                      <span
                        key={owner.idPersona}
                        style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}
                      >
                        <span
                          style={{
                            width: 10,
                            height: 10,
                            borderRadius: 3,
                            background: SEGMENT_COLORS[idx % SEGMENT_COLORS.length],
                          }}
                        />
                        <strong>{owner.nombreCompleto}</strong>
                        <span className="tabular" style={{ color: 'var(--text-secondary)' }}>
                          {Number(owner.porcentajeParticipacion ?? 0).toFixed(2)}%
                        </span>
                      </span>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}
        </div>
      </div>

      {selectedPropId && (
        <div className="two-col-layout">
          {/* Panel izquierdo: buscar en catalogo global y asociar */}
          <div className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">Asociar Propietario</h2>
                <p className="card-subtitle">
                  Busque en el catálogo global y asigne un porcentaje de participación
                </p>
              </div>
            </div>
            <div className="card-body">
              <form
                onSubmit={handleAsociar}
                noValidate
                style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
              >
                <div className="form-field">
                  <label className="form-label" htmlFor="assoc-search">
                    Buscar propietario (Catálogo Global)
                  </label>
                  <div className="search-box">
                    <IconSearch />
                    <input
                      id="assoc-search"
                      type="search"
                      className="input"
                      placeholder="Nombre, empresa, cédula o RIF..."
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                    />
                  </div>
                </div>

                <div className="catalog-results">
                  {searchingCatalog ? (
                    <div className="loading-box" style={{ padding: 20 }}>
                      <span className="spinner spinner-sm" />
                      <span>Buscando...</span>
                    </div>
                  ) : catalogOwners.length === 0 ? (
                    <div
                      style={{
                        padding: 20,
                        textAlign: 'center',
                        color: 'var(--text-secondary)',
                        fontSize: 13,
                      }}
                    >
                      Sin resultados. Puedes crear un nuevo propietario en{' '}
                      <Link to="/propietarios" style={{ fontWeight: 600 }}>
                        Propietarios
                      </Link>
                      .
                    </div>
                  ) : (
                    catalogOwners.map((owner) => {
                      const already = associatedIds.has(owner.idPersona);
                      const isSelected = selectedOwner?.idPersona === owner.idPersona;
                      return (
                        <button
                          key={owner.idPersona}
                          type="button"
                          className={`catalog-option ${isSelected ? 'selected' : ''}`}
                          disabled={already}
                          onClick={() => setSelectedOwner(owner)}
                        >
                          <div style={{ minWidth: 0 }}>
                            <div className="cell-main" style={{ fontSize: 13.5 }}>
                              {owner.nombreCompleto}
                            </div>
                            <div className="cell-sub">
                              #{owner.idPersona} • {owner.docIdentidad}
                            </div>
                          </div>
                          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                            <TipoPersonaBadge tipo={owner.tipoPersona} />
                            {already && <span className="badge badge-success">Asociado</span>}
                          </div>
                        </button>
                      );
                    })
                  )}
                </div>

                {selectedOwner && (
                  <div className="alert alert-info">
                    Seleccionado: <strong>{selectedOwner.nombreCompleto}</strong> (
                    {selectedOwner.docIdentidad})
                  </div>
                )}

                <div className="form-field">
                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                    }}
                  >
                    <label className="form-label" htmlFor="assoc-pct">
                      Porcentaje de participación (%) <span className="req">*</span>
                    </label>
                    {disponible > 0 && (
                      <button
                        type="button"
                        className="btn btn-ghost btn-sm"
                        style={{ padding: '2px 8px', fontSize: 11.5 }}
                        onClick={() => {
                          setPorcentaje(disponible.toFixed(2));
                          setPctTouched(true);
                        }}
                      >
                        Usar disponible ({disponible.toFixed(2)}%)
                      </button>
                    )}
                  </div>
                  <input
                    id="assoc-pct"
                    type="text"
                    inputMode="decimal"
                    className={pctState.inputClass}
                    placeholder="Ej. 50.00"
                    value={porcentaje}
                    onChange={(e) => setPorcentaje(e.target.value)}
                    onBlur={() => setPctTouched(true)}
                    aria-invalid={pctState.showError}
                    disabled={disponible <= 0}
                    required
                  />
                  {pctState.showError && (
                    <span className="form-error-msg" role="alert">
                      {pctState.message}
                    </span>
                  )}
                </div>

                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={associating || !selectedOwner || disponible <= 0}
                >
                  <IconLink />
                  {associating ? 'Asociando...' : 'Asociar a la Propiedad'}
                </button>
              </form>
            </div>
          </div>

          {/* Panel derecho: tabla de copropietarios actuales */}
          <div className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">Copropietarios Actuales</h2>
                <p className="card-subtitle tabular">
                  {copropietarios.length} propietario{copropietarios.length === 1 ? '' : 's'}{' '}
                  vinculado{copropietarios.length === 1 ? '' : 's'} a #{selectedPropId}
                </p>
              </div>
            </div>

            {loadingAssoc ? (
              <div className="loading-box">
                <span className="spinner" />
                <span>Cargando copropietarios...</span>
              </div>
            ) : copropietarios.length === 0 ? (
              <div className="empty-state">
                <div className="empty-icon">
                  <IconLink width="24" height="24" />
                </div>
                <div className="empty-title">Sin propietarios asociados</div>
                <div className="empty-desc">
                  Seleccione un propietario del catálogo global a la izquierda y asigne su
                  porcentaje de participación.
                </div>
              </div>
            ) : (
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Propietario</th>
                      <th>Tipo</th>
                      <th>Documento</th>
                      <th>Participación</th>
                      <th style={{ textAlign: 'right' }}>Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {copropietarios.map((owner) => (
                      <tr key={owner.idPersona}>
                        <td>
                          <div className="cell-main">{owner.nombreCompleto}</div>
                          <div className="cell-sub">{owner.nroTelefono}</div>
                        </td>
                        <td>
                          <TipoPersonaBadge tipo={owner.tipoPersona} />
                        </td>
                        <td>{owner.docIdentidad}</td>
                        <td>
                          <span className="badge badge-primary tabular">
                            {Number(owner.porcentajeParticipacion ?? 0).toFixed(2)}%
                          </span>
                        </td>
                        <td>
                          <div className="table-actions">
                            <button
                              type="button"
                              className="btn btn-sm btn-danger-soft"
                              onClick={() => setDisassocTarget(owner)}
                            >
                              <IconTrash />
                              Desasociar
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
        </div>
      )}

      <ConfirmModal
        open={Boolean(disassocTarget)}
        onClose={() => setDisassocTarget(null)}
        onConfirm={handleDesasociar}
        loading={disassociating}
        title="Desasociar propietario"
        confirmLabel="Sí, desasociar"
        message={
          disassocTarget
            ? `¿Desea desasociar a ${disassocTarget.nombreCompleto} de la propiedad #${selectedPropId}? Su porcentaje volverá a estar disponible.`
            : ''
        }
      />
    </div>
  );
}
