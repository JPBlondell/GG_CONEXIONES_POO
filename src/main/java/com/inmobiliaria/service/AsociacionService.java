package com.inmobiliaria.service;

import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.excepcion.NegocioException;
import java.math.BigDecimal;
import java.util.List;

/** Asociar un propietario a una propiedad (Caso de Uso: Asociar Propietario a Propiedad). */
public class AsociacionService {

    private static final BigDecimal CIEN = new BigDecimal("100.00");

    private final SesionAsesor sesion;
    private final PersonaDao personaDao;
    private final PropietarioService propietarioService;
    private final ExpedienteEvaluador evaluador;
    private final Transaccion tx;

    public AsociacionService(SesionAsesor sesion, PersonaDao personaDao, PropietarioService propietarioService,
                             ExpedienteEvaluador evaluador, Transaccion tx) {
        this.sesion = sesion;
        this.personaDao = personaDao;
        this.propietarioService = propietarioService;
        this.evaluador = evaluador;
        this.tx = tx;
    }

    /** "Buscar propietario en catalogo". */
    public List<Persona> buscarEnCatalogo(String texto) {
        return propietarioService.buscar(texto);
    }

    /**
     * Asocia el propietario a una propiedad que el asesor gestiona. El porcentaje (1-100) es la
     * participacion; la suma de todos los propietarios de una propiedad no puede pasar de 100.
     * Despues re-evalua el expediente (un propietario nuevo con documentos incompletos lo deja PENDIENTE).
     */
    public void asociar(String idPersona, String idPropiedad, BigDecimal porcentaje) {
        Asesor a = sesion.requerirAsesor();
        Propiedad prop = PropiedadService.gestionada(a, idPropiedad);
        Persona persona = propietarioService.obtener(idPersona);
        BigDecimal pct = (porcentaje == null ? CIEN : porcentaje).setScale(2, java.math.RoundingMode.HALF_UP);
        if (pct.signum() <= 0 || pct.compareTo(CIEN) > 0) {
            throw new NegocioException("El porcentaje de participacion debe estar entre 0.01 y 100.");
        }
        if (personaDao.existeAsociacion(persona.getIdPersona(), prop.getIdPropiedad())) {
            throw new NegocioException("El propietario ya esta asociado a esta propiedad.");
        }
        BigDecimal usado = personaDao.sumarParticipacion(prop.getIdPropiedad());
        if (usado.add(pct).compareTo(CIEN) > 0) {
            throw new NegocioException("La participacion superaria el 100%: ya hay " + usado.toPlainString()
                    + "% asignado; disponible: " + CIEN.subtract(usado).toPlainString() + "%.");
        }
        String expedienteAnterior = prop.getEstadoExpediente();
        try {
            tx.ejecutarSinResultado(() -> {
                personaDao.asociar(persona.getIdPersona(), prop.getIdPropiedad(), pct);
                a.asociarPropietarioAPropiedad(persona, prop);
                evaluador.sincronizar(a, prop);
            });
        } catch (RuntimeException e) {
            // la transaccion se revirtio: deshacer tambien lo hecho en memoria
            a.desasociarPropietarioDePropiedad(persona, prop);
            prop.setEstadoExpediente(expedienteAnterior);
            throw e;
        }
    }

    /** Deshace la asociacion (necesario para poder eliminar a un propietario con inmuebles). */
    public void desasociar(String idPersona, String idPropiedad) {
        Asesor a = sesion.requerirAsesor();
        Propiedad prop = PropiedadService.gestionada(a, idPropiedad);
        Persona persona = propietarioService.obtener(idPersona);
        if (!personaDao.existeAsociacion(persona.getIdPersona(), prop.getIdPropiedad())) {
            throw new NegocioException("El propietario no esta asociado a esta propiedad.");
        }
        String expedienteAnterior = prop.getEstadoExpediente();
        try {
            tx.ejecutarSinResultado(() -> {
                personaDao.desasociar(persona.getIdPersona(), prop.getIdPropiedad());
                a.desasociarPropietarioDePropiedad(persona, prop);
                evaluador.sincronizar(a, prop);
            });
        } catch (RuntimeException e) {
            a.asociarPropietarioAPropiedad(persona, prop);
            prop.setEstadoExpediente(expedienteAnterior);
            throw e;
        }
    }

    /** Propietarios de una propiedad que el asesor gestiona. */
    public List<Persona> propietariosDe(String idPropiedad) {
        Asesor a = sesion.requerirAsesor();
        Propiedad prop = PropiedadService.gestionada(a, idPropiedad);
        return personaDao.listarPorPropiedad(prop.getIdPropiedad());
    }
}
