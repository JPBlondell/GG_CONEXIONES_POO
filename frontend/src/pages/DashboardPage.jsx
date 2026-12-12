import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { dashboardApi } from '../api/endpoints';
import {
  EstadoExpedienteBadge,
  EstadoPropiedadBadge,
  OperacionBadge,
} from '../components/Badges';
import {
  IconAlertCircle,
  IconBuilding,
  IconCheckCircle,
  IconClock,
  IconFolderDoc,
  IconLink,
  IconPlus,
  IconRefresh,
  IconUsers,
} from '../components/Icons';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatCurrency, labelTipoPropiedad } from '../utils/format';

export function DashboardPage() {
  const { asesor } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  const cargar = useCallback(async () => {
    setLoading(true);
    try {
      const res = await dashboardApi.obtenerResumen();
      setData(res);
    } catch (err) {
      toast.error(err.message || 'No se pudo cargar el resumen ejecutivo.');
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    cargar();
  }, [cargar]);

  const totalProps = data?.totalPropiedades ?? 0;
  const completos = data?.expedientesCompletos ?? 0;
  const pendientes = data?.expedientesPendientes ?? 0;
  const pctCompleto = totalProps > 0 ? Math.round((completos / totalProps) * 100) : 0;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">
            Resumen General{asesor?.nombres ? ` — ${asesor.nombres}` : ''}
          </h1>
          <p className="page-subtitle">
            Indicadores clave de tu cartera inmobiliaria y estado de control documental.
          </p>
        </div>
        <div className="page-actions">
          <button type="button" className="btn btn-secondary" onClick={cargar} disabled={loading}>
            <IconRefresh />
            Actualizar
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => navigate('/propiedades', { state: { openNew: true } })}
          >
            <IconPlus />
            Nueva Propiedad
          </button>
        </div>
      </div>

      {loading && !data ? (
        <div className="card">
          <div className="loading-box">
            <span className="spinner" />
            <span>Cargando indicadores ejecutivos...</span>
          </div>
        </div>
      ) : (
        <>
          <div className="kpi-grid">
            <div className="kpi-card">
              <div className="kpi-top">
                <span className="kpi-label">Total Propiedades</span>
                <span className="kpi-icon">
                  <IconBuilding />
                </span>
              </div>
              <div className="kpi-value">{data?.totalPropiedades ?? 0}</div>
              <div className="kpi-hint">Inmuebles bajo tu gestión</div>
            </div>

            <div className="kpi-card kpi-success">
              <div className="kpi-top">
                <span className="kpi-label">Expedientes Completos</span>
                <span className="kpi-icon">
                  <IconCheckCircle />
                </span>
              </div>
              <div className="kpi-value">{completos}</div>
              <div className="kpi-hint">{pctCompleto}% de la cartera validada</div>
            </div>

            <div className="kpi-card kpi-warning">
              <div className="kpi-top">
                <span className="kpi-label">Expedientes Pendientes</span>
                <span className="kpi-icon">
                  <IconClock />
                </span>
              </div>
              <div className="kpi-value">{pendientes}</div>
              <div className="kpi-hint">Requieren carga o auditoría</div>
            </div>

            <div className="kpi-card kpi-navy">
              <div className="kpi-top">
                <span className="kpi-label">Total Propietarios</span>
                <span className="kpi-icon">
                  <IconUsers />
                </span>
              </div>
              <div className="kpi-value">{data?.totalPropietarios ?? 0}</div>
              <div className="kpi-hint">Naturales y jurídicos vinculados</div>
            </div>

            <div className="kpi-card kpi-danger">
              <div className="kpi-top">
                <span className="kpi-label">Docs por Auditar</span>
                <span className="kpi-icon">
                  <IconAlertCircle />
                </span>
              </div>
              <div className="kpi-value">{data?.documentosPorAuditar ?? 0}</div>
              <div className="kpi-hint">PDFs cargados sin procesar</div>
            </div>
          </div>

          <div className="dashboard-split">
            <div className="card">
              <div className="card-header">
                <div>
                  <h2 className="card-title">Cumplimiento Documental de Cartera</h2>
                  <p className="card-subtitle">
                    Avance de expedientes completos listos para cierre comercial
                  </p>
                </div>
                <span
                  className="tabular"
                  style={{
                    fontFamily: 'var(--font-heading)',
                    fontSize: 22,
                    fontWeight: 800,
                    color: pctCompleto === 100 && totalProps > 0 ? 'var(--success)' : 'var(--primary)',
                  }}
                >
                  {pctCompleto}%
                </span>
              </div>
              <div className="card-body">
                <div className="progress-track" aria-label="Porcentaje de expedientes completos">
                  <div
                    className={`progress-fill ${pctCompleto === 100 && totalProps > 0 ? 'success' : ''}`}
                    style={{ width: `${pctCompleto}%` }}
                  />
                </div>

                <div
                  style={{
                    display: 'flex',
                    flexWrap: 'wrap',
                    justifyContent: 'space-between',
                    gap: 12,
                    marginTop: 14,
                    fontSize: 13,
                    color: 'var(--text-secondary)',
                  }}
                >
                  <span>
                    <strong style={{ color: 'var(--success)' }}>{completos}</strong> completos
                  </span>
                  <span>
                    <strong style={{ color: 'var(--warning)' }}>{pendientes}</strong> pendientes
                  </span>
                  <span>
                    <strong style={{ color: 'var(--danger)' }}>
                      {data?.documentosPorAuditar ?? 0}
                    </strong>{' '}
                    documentos por auditar
                  </span>
                </div>
              </div>
            </div>

            <div className="card">
              <div className="card-header">
                <div>
                  <h2 className="card-title">Accesos Rápidos</h2>
                  <p className="card-subtitle">Flujos frecuentes de gestión diaria</p>
                </div>
              </div>
              <div className="card-body">
                <div className="quick-actions-grid">
                  <button
                    type="button"
                    className="quick-action-tile"
                    onClick={() => navigate('/propiedades', { state: { openNew: true } })}
                  >
                    <IconBuilding width="20" height="20" style={{ color: 'var(--primary)' }} />
                    <strong>Registrar Inmueble</strong>
                    <span>Alta con ficha por subtipo</span>
                  </button>

                  <button
                    type="button"
                    className="quick-action-tile"
                    onClick={() => navigate('/propietarios', { state: { openNew: true } })}
                  >
                    <IconUsers width="20" height="20" style={{ color: 'var(--primary)' }} />
                    <strong>Nuevo Propietario</strong>
                    <span>Persona natural o jurídica</span>
                  </button>

                  <button
                    type="button"
                    className="quick-action-tile"
                    onClick={() => navigate('/asociaciones')}
                  >
                    <IconLink width="20" height="20" style={{ color: 'var(--amber-hover)' }} />
                    <strong>Asociar Copropiedad</strong>
                    <span>Distribuir hasta el 100%</span>
                  </button>

                  <button
                    type="button"
                    className="quick-action-tile"
                    onClick={() => navigate('/expedientes')}
                  >
                    <IconFolderDoc width="20" height="20" style={{ color: 'var(--success)' }} />
                    <strong>Auditar Expedientes</strong>
                    <span>Subir y validar PDFs</span>
                  </button>
                </div>
              </div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">Propiedades Recientes</h2>
                <p className="card-subtitle">Últimos inmuebles registrados en tu cartera</p>
              </div>
              <Link to="/propiedades" className="btn btn-sm btn-secondary">
                Ver todas las propiedades
              </Link>
            </div>

            {!data?.propiedadesRecientes?.length ? (
              <div className="empty-state">
                <div className="empty-icon">
                  <IconBuilding width="24" height="24" />
                </div>
                <div className="empty-title">Aún no tienes propiedades registradas</div>
                <div className="empty-desc">
                  Registra tu primer inmueble para comenzar a asociar propietarios y gestionar su
                  expediente documental PDF.
                </div>
                <button
                  type="button"
                  className="btn btn-primary"
                  style={{ marginTop: 16 }}
                  onClick={() => navigate('/propiedades', { state: { openNew: true } })}
                >
                  <IconPlus />
                  Registrar primera propiedad
                </button>
              </div>
            ) : (
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Inmueble</th>
                      <th>Operación</th>
                      <th>Dirección</th>
                      <th>Superficie</th>
                      <th>Precio</th>
                      <th>Estado</th>
                      <th>Expediente</th>
                      <th style={{ textAlign: 'right' }}>Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.propiedadesRecientes.map((prop) => (
                      <tr key={prop.idPropiedad}>
                        <td>
                          <span className="id-chip">#{prop.idPropiedad}</span>
                        </td>
                        <td>
                          <span className="cell-main">{labelTipoPropiedad(prop.tipoPropiedad)}</span>
                        </td>
                        <td>
                          <OperacionBadge operacion={prop.tipoOperacion} />
                        </td>
                        <td style={{ maxWidth: 280 }}>{prop.direccion}</td>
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
                            <Link
                              to={`/expedientes/${prop.idPropiedad}`}
                              className="btn btn-sm btn-primary"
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
        </>
      )}
    </div>
  );
}
