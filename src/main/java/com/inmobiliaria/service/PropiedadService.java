package com.inmobiliaria.service;

import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dao.PropiedadDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dominio.Apartamento;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Casa;
import com.inmobiliaria.dominio.LocalComercial;
import com.inmobiliaria.dominio.Oficina;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.dominio.PropiedadFactory;
import com.inmobiliaria.dominio.Terreno;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import com.inmobiliaria.util.Texto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Registrar, actualizar y eliminar propiedades (Frag. Sec. Registrar/Eliminar Propiedad). */
public class PropiedadService {

    private static final Logger LOG = Logger.getLogger(PropiedadService.class.getName());

    private final SesionAsesor sesion;
    private final PropiedadDao propiedadDao;
    private final DocumentoDao documentoDao;
    private final AlmacenamientoDocumentos almacenamiento;
    private final Transaccion tx;

    public PropiedadService(SesionAsesor sesion, PropiedadDao propiedadDao, DocumentoDao documentoDao,
                            AlmacenamientoDocumentos almacenamiento, Transaccion tx) {
        this.sesion = sesion;
        this.propiedadDao = propiedadDao;
        this.documentoDao = documentoDao;
        this.almacenamiento = almacenamiento;
        this.tx = tx;
    }

    /**
     * Valida, normaliza y guarda la propiedad (fila base + tabla hija) y la agrega a las propiedades
     * del asesor. Los documentos se cargan despues con ExpedienteService; mientras tanto el
     * expediente queda PENDIENTE.
     */
    public Propiedad registrar(Propiedad p) {
        Asesor a = sesion.requerirAsesor();
        if (p == null) {
            throw new NegocioException("La propiedad es obligatoria.");
        }
        if (!p.getIdPropiedad().isBlank()) {
            throw new NegocioException("La propiedad ya esta registrada.");
        }
        validarYNormalizar(p, true);
        tx.ejecutar(() -> propiedadDao.insertar(p, a.getIdAsesor()));
        a.agregarPropiedad(p);
        return p;
    }

    /**
     * Aplica los cambios sobre una copia, valida, guarda en la base de datos y recien entonces
     * actualiza la instancia en memoria. Conserva intactos el estado del expediente, los documentos
     * cargados y las asociaciones con propietarios (incluso si se corrige el tipo de inmueble).
     */
    public Propiedad actualizar(String idPropiedad, CambiosPropiedad cambios) {
        Asesor a = sesion.requerirAsesor();
        if (cambios == null) {
            throw new NegocioException("Los datos a actualizar son obligatorios.");
        }
        Propiedad original = gestionada(a, idPropiedad);
        Propiedad candidata = construirCandidata(original, cambios);
        aplicar(candidata, cambios);
        validarYNormalizar(candidata, false);
        tx.ejecutarSinResultado(() -> propiedadDao.actualizar(candidata));

        if (candidata.getTipoPropiedad().equals(original.getTipoPropiedad())) {
            aplicar(original, cambios);
            validarYNormalizar(original, false);
            return original;
        }

        a.getPropiedades().remove(original);
        a.getPropiedades().add(candidata);
        for (Persona per : a.getPropietarios()) {
            if (per.getInmueblesAsociados().contains(original)) {
                per.quitarInmueble(original);
                per.agregarInmueble(candidata);
            }
        }
        return candidata;
    }

    /**
     * Elimina la propiedad: primero los registros en MySQL (una transaccion) y, ya confirmada,
     * la carpeta con sus PDFs. Si el borrado de archivos falla queda registrado en el log.
     */
    public void eliminar(String idPropiedad) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = gestionada(a, idPropiedad);
        String id = p.getIdPropiedad();
        tx.ejecutarSinResultado(() -> {
            documentoDao.eliminarPorPropiedad(id);
            propiedadDao.eliminar(id);
        });
        a.eliminarPropiedad(p);
        try {
            almacenamiento.eliminarCarpeta("propiedades/" + id);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "La propiedad " + id + " se elimino, pero no se pudo borrar su carpeta de PDFs", e);
        }
    }

    public void cambiarEstado(String idPropiedad, String nuevoEstado) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = gestionada(a, idPropiedad);
        String estado = Texto.clave(nuevoEstado);
        if (!Propiedad.ESTADOS_VALIDOS.contains(estado)) {
            throw new NegocioException("Estado no valido. Use: " + String.join(", ", Propiedad.ESTADOS_VALIDOS));
        }
        tx.ejecutarSinResultado(() -> propiedadDao.actualizarEstado(p.getIdPropiedad(), estado));
        p.setEstado(estado);
    }

    public List<Propiedad> listarMisPropiedades() {
        Asesor a = sesion.requerirAsesor();
        List<Propiedad> lista = new ArrayList<>(a.getPropiedades());
        lista.sort(Comparator.comparingLong(x -> Long.parseLong(x.getIdPropiedad())));
        return lista;
    }

    public Propiedad obtener(String idPropiedad) {
        return gestionada(sesion.requerirAsesor(), idPropiedad);
    }

    /** Busca la propiedad entre las que gestiona el asesor; si no es suya, no existe para el. */
    static Propiedad gestionada(Asesor a, String idPropiedad) {
        return a.buscarPropiedadPorId(idPropiedad).orElseThrow(() -> new NegocioException(
                "No existe la propiedad " + idPropiedad + " entre las que usted gestiona."));
    }

    // ------------------------------------------------------------------ validaciones e interno

    private static Propiedad construirCandidata(Propiedad o, CambiosPropiedad cambios) {
        Propiedad c;
        if (Texto.esVacio(cambios.tipoPropiedad())) {
            c = PropiedadFactory.crear(o.getTipoPropiedad());
        } else {
            try {
                c = PropiedadFactory.crear(cambios.tipoPropiedad());
            } catch (IllegalArgumentException e) {
                throw new NegocioException(e.getMessage());
            }
        }
        c.setIdPropiedad(o.getIdPropiedad());
        c.setTipoOperacion(o.getTipoOperacion());
        c.setMts2(o.getMts2());
        c.setPrecio(o.getPrecio());
        c.setDireccion(o.getDireccion());
        c.setDescripcion(o.getDescripcion());
        c.setEstado(o.getEstado());
        c.setEstadoExpediente(o.getEstadoExpediente());
        c.setDocPropiedad(o.getDocPropiedad());
        c.setFichaCatastral(o.getFichaCatastral());
        c.setImpuestoMunicipal(o.getImpuestoMunicipal());
        c.setDocumentosOp(new HashMap<>(o.getDocumentosOp()));

        if (c instanceof Casa dst && o instanceof Casa src) {
            dst.setUrbanizacionCerrada(src.isUrbanizacionCerrada());
            dst.setTipoDeCasa(src.getTipoDeCasa());
        } else if (c instanceof Apartamento dst && o instanceof Apartamento src) {
            dst.setTipoApto(src.getTipoApto());
            dst.setPiso(src.getPiso());
            dst.setNroApto(src.getNroApto());
            dst.setPuestosEstacionamiento(src.getPuestosEstacionamiento());
            dst.setTieneMaletero(src.isTieneMaletero());
        } else if (c instanceof Oficina dst && o instanceof Oficina src) {
            dst.setTipoEdificacion(src.getTipoEdificacion());
            dst.setPuestosEstacionamiento(src.getPuestosEstacionamiento());
            dst.setControlDeAcesso(src.isControlDeAcesso());
        } else if (c instanceof Terreno dst && o instanceof Terreno src) {
            dst.setVarUrbanaTerreno(src.getVarUrbanaTerreno());
            dst.setTopografia(src.getTopografia());
        } else if (c instanceof LocalComercial dst && o instanceof LocalComercial src) {
            dst.setUbicacionLocal(src.getUbicacionLocal());
        }
        return c;
    }

    private static void aplicar(Propiedad p, CambiosPropiedad c) {
        if (c.tipoOperacion() != null) {
            p.setTipoOperacion(c.tipoOperacion());
        }
        if (c.mts2() != null) {
            p.setMts2(c.mts2());
        }
        if (c.precio() != null) {
            p.setPrecio(c.precio());
        }
        if (c.direccion() != null) {
            p.setDireccion(c.direccion());
        }
        if (c.descripcion() != null) {
            p.setDescripcion(c.descripcion());
        }
        if (c.estado() != null) {
            p.setEstado(c.estado());
        }
        if (p instanceof Casa x) {
            if (c.urbanizacionCerrada() != null) {
                x.setUrbanizacionCerrada(c.urbanizacionCerrada());
            }
            if (c.tipoDeCasa() != null) {
                x.setTipoDeCasa(c.tipoDeCasa());
            }
        } else if (p instanceof Apartamento x) {
            if (c.tipoApto() != null) {
                x.setTipoApto(c.tipoApto());
            }
            if (c.piso() != null) {
                x.setPiso(c.piso());
            }
            if (c.nroApto() != null) {
                x.setNroApto(c.nroApto());
            }
            if (c.puestosEstacionamiento() != null) {
                x.setPuestosEstacionamiento(c.puestosEstacionamiento());
            }
            if (c.tieneMaletero() != null) {
                x.setTieneMaletero(c.tieneMaletero());
            }
        } else if (p instanceof Oficina x) {
            if (c.tipoEdificacion() != null) {
                x.setTipoEdificacion(c.tipoEdificacion());
            }
            if (c.puestosEstacionamiento() != null) {
                x.setPuestosEstacionamiento(c.puestosEstacionamiento());
            }
            if (c.controlDeAcceso() != null) {
                x.setControlDeAcesso(c.controlDeAcceso());
            }
        } else if (p instanceof Terreno x) {
            if (c.varUrbanaTerreno() != null) {
                x.setVarUrbanaTerreno(c.varUrbanaTerreno());
            }
            if (c.topografia() != null) {
                x.setTopografia(c.topografia());
            }
        } else if (p instanceof LocalComercial x) {
            if (c.ubicacionLocal() != null) {
                x.setUbicacionLocal(c.ubicacionLocal());
            }
        }
    }

    private void validarYNormalizar(Propiedad p, boolean esRegistro) {
        String operacion = Texto.clave(p.getTipoOperacion());
        if (!Propiedad.OPERACIONES_VALIDAS.contains(operacion)) {
            throw new NegocioException("El tipo de operacion debe ser venta o alquiler.");
        }
        p.setTipoOperacion(operacion);

        String estado = Texto.esVacio(p.getEstado()) ? Propiedad.ESTADO_EN_REVISION : Texto.clave(p.getEstado());
        if (!Propiedad.ESTADOS_VALIDOS.contains(estado)) {
            throw new NegocioException("Estado no valido. Use: " + String.join(", ", Propiedad.ESTADOS_VALIDOS));
        }
        p.setEstado(estado);
        if (esRegistro) {
            p.setEstadoExpediente(Propiedad.EXPEDIENTE_PENDIENTE);
        }

        BigDecimal mts2 = Validaciones.decimal(p.getMts2(), "metros cuadrados", 10, false);
        p.setMts2(mts2.stripTrailingZeros().toPlainString());
        if (Double.isNaN(p.getPrecio()) || Double.isInfinite(p.getPrecio())) {
            throw new NegocioException("El precio no es valido.");
        }
        BigDecimal precio = Validaciones.decimal(BigDecimal.valueOf(p.getPrecio()).toPlainString(), "precio", 13, true);
        p.setPrecio(precio.doubleValue());
        p.setDireccion(Validaciones.requerido(p.getDireccion(), "direccion", 255));
        p.setDescripcion(Validaciones.opcional(p.getDescripcion(), "descripcion", 5000));

        if (p instanceof Casa x) {
            x.setTipoDeCasa(Validaciones.requerido(x.getTipoDeCasa(), "tipo de casa", 50));
        } else if (p instanceof Apartamento x) {
            x.setTipoApto(Validaciones.requerido(x.getTipoApto(), "tipo de apartamento", 50));
            x.setPiso(Validaciones.requerido(x.getPiso(), "piso", 10));
            x.setNroApto(Validaciones.requerido(x.getNroApto(), "numero de apartamento", 10));
            Validaciones.enteroNoNegativo(x.getPuestosEstacionamiento(), "puestos de estacionamiento", 999);
        } else if (p instanceof Oficina x) {
            x.setTipoEdificacion(Validaciones.requerido(x.getTipoEdificacion(), "tipo de edificacion", 50));
            Validaciones.enteroNoNegativo(x.getPuestosEstacionamiento(), "puestos de estacionamiento", 999);
        } else if (p instanceof Terreno x) {
            x.setVarUrbanaTerreno(Validaciones.requerido(x.getVarUrbanaTerreno(), "variable urbana", 100));
            x.setTopografia(Validaciones.requerido(x.getTopografia(), "topografia", 50));
        } else if (p instanceof LocalComercial x) {
            x.setUbicacionLocal(Validaciones.requerido(x.getUbicacionLocal(), "ubicacion del local", 150));
        }
    }
}
