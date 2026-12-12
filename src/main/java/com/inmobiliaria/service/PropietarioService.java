package com.inmobiliaria.service;

import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Registrar, actualizar, buscar y eliminar propietarios (Frag. Sec. Registrar/Eliminar Propietario). */
public class PropietarioService {

    private static final Logger LOG = Logger.getLogger(PropietarioService.class.getName());

    private final SesionAsesor sesion;
    private final PersonaDao personaDao;
    private final DocumentoDao documentoDao;
    private final AlmacenamientoDocumentos almacenamiento;
    private final Transaccion tx;

    public PropietarioService(SesionAsesor sesion, PersonaDao personaDao, DocumentoDao documentoDao,
                              AlmacenamientoDocumentos almacenamiento, Transaccion tx) {
        this.sesion = sesion;
        this.personaDao = personaDao;
        this.documentoDao = documentoDao;
        this.almacenamiento = almacenamiento;
        this.tx = tx;
    }

    /** Paso 1 del registro: crea el propietario vacio ("Natural" o "Juridica") via Asesor.registrarPropietario. */
    public Persona nuevoPropietario(String tipoPersona) {
        Asesor a = sesion.requerirAsesor();
        try {
            return a.registrarPropietario(tipoPersona);
        } catch (IllegalArgumentException e) {
            throw new NegocioException(e.getMessage());
        }
    }

    /** Paso 2: valida los datos, guarda (persona + tabla hija) y lo agrega a la memoria del asesor. */
    public Persona registrar(Persona p) {
        Asesor a = sesion.requerirAsesor();
        if (p == null) {
            throw new NegocioException("El propietario es obligatorio.");
        }
        if (!p.getIdPersona().isBlank()) {
            throw new NegocioException("El propietario ya esta registrado.");
        }
        validarYNormalizar(p);
        if (personaDao.buscarPorDocIdentidad(p.getDocIdentidad()).isPresent()) {
            throw new NegocioException("Ya existe un propietario con el documento " + p.getDocIdentidad() + ".");
        }
        tx.ejecutar(() -> personaDao.insertar(p, a.getIdAsesor()));
        a.agregarPropietario(p);
        return p;
    }

    /** Aplica los cambios sobre una copia, valida, guarda y recien entonces actualiza la instancia en memoria. */
    public Persona actualizar(String idPersona, CambiosPersona cambios) {
        sesion.requerirAsesor();
        Persona original = obtener(idPersona);
        Persona candidata = copiar(original);
        aplicar(candidata, cambios);
        validarYNormalizar(candidata);
        Optional<Persona> duplicada = personaDao.buscarPorDocIdentidad(candidata.getDocIdentidad());
        if (duplicada.isPresent() && !duplicada.get().getIdPersona().equals(original.getIdPersona())) {
            throw new NegocioException("Ya existe otro propietario con el documento " + candidata.getDocIdentidad() + ".");
        }
        tx.ejecutarSinResultado(() -> personaDao.actualizar(candidata));
        aplicar(original, cambios);
        validarYNormalizar(original);
        return original;
    }

    /**
     * Elimina el propietario solo si no tiene inmuebles asociados. Para personas juridicas tambien
     * borra sus actas (filas y archivos).
     */
    public void eliminar(String idPersona) {
        Asesor a = sesion.requerirAsesor();
        Persona p = obtener(idPersona);
        int inmuebles = personaDao.contarInmuebles(p.getIdPersona());
        if (inmuebles > 0) {
            throw new NegocioException("No se puede eliminar: el propietario tiene " + inmuebles
                    + " inmueble(s) asociado(s). Desasocielos primero.");
        }
        boolean juridica = p instanceof PersonaJuridica;
        tx.ejecutarSinResultado(() -> {
            if (juridica) {
                documentoDao.eliminarPorPersonaJuridica(p.getIdPersona());
            }
            personaDao.eliminar(p.getIdPersona());
        });
        p.getInmueblesAsociados().clear(); // la base confirmo que no tiene inmuebles
        a.eliminarPropietario(p);
        if (juridica) {
            try {
                almacenamiento.eliminarCarpeta("personas/" + p.getIdPersona());
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Propietario " + p.getIdPersona() + " eliminado; fallo el borrado de sus PDFs", e);
            }
        }
    }

    /** Catalogo: busqueda global por documento, nombre, RIF o empresa. */
    public List<Persona> buscar(String texto) {
        sesion.requerirAsesor();
        return personaDao.buscar(texto);
    }

    /** Devuelve la instancia en memoria del asesor si existe; si no, la lee de MySQL. */
    public Persona obtener(String idPersona) {
        Asesor a = sesion.requerirAsesor();
        return a.buscarPropietarioPorId(idPersona)
                .or(() -> personaDao.buscarPorId(idPersona))
                .orElseThrow(() -> new NegocioException("No existe el propietario " + idPersona + "."));
    }

    public List<Persona> listarMisPropietarios() {
        Asesor a = sesion.requerirAsesor();
        List<Persona> lista = new ArrayList<>(a.getPropietarios());
        lista.sort(Comparator.comparingLong(x -> Long.parseLong(x.getIdPersona())));
        return lista;
    }

    // ------------------------------------------------------------------ interno

    private static Persona copiar(Persona o) {
        Persona c;
        if (o instanceof PersonaNatural n) {
            PersonaNatural x = new PersonaNatural();
            x.setNombres(n.getNombres());
            x.setApellidos(n.getApellidos());
            x.setRif(n.getRif());
            c = x;
        } else {
            PersonaJuridica j = (PersonaJuridica) o;
            PersonaJuridica x = new PersonaJuridica();
            x.setNombreEmpresa(j.getNombreEmpresa());
            x.setNombreRepresentanteLegal(j.getNombreRepresentanteLegal());
            c = x;
        }
        c.setIdPersona(o.getIdPersona());
        c.setDocIdentidad(o.getDocIdentidad());
        c.setNroTelefono(o.getNroTelefono());
        return c;
    }

    private static void aplicar(Persona p, CambiosPersona c) {
        if (c.docIdentidad() != null) {
            p.setDocIdentidad(c.docIdentidad());
        }
        if (c.nroTelefono() != null) {
            p.setNroTelefono(c.nroTelefono());
        }
        if (p instanceof PersonaNatural n) {
            if (c.nombres() != null) {
                n.setNombres(c.nombres());
            }
            if (c.apellidos() != null) {
                n.setApellidos(c.apellidos());
            }
            if (c.rif() != null) {
                n.setRif(c.rif());
            }
        } else if (p instanceof PersonaJuridica j) {
            if (c.nombreEmpresa() != null) {
                j.setNombreEmpresa(c.nombreEmpresa());
            }
            if (c.nombreRepresentanteLegal() != null) {
                j.setNombreRepresentanteLegal(c.nombreRepresentanteLegal());
            }
        }
    }

    private static void validarYNormalizar(Persona p) {
        p.setDocIdentidad(Validaciones.requerido(p.getDocIdentidad(), "documento de identidad", 30)
                .toUpperCase(java.util.Locale.ROOT));
        p.setNroTelefono(Validaciones.telefono(p.getNroTelefono()));
        if (p instanceof PersonaNatural n) {
            n.setNombres(Validaciones.requerido(n.getNombres(), "nombres", 100));
            n.setApellidos(Validaciones.requerido(n.getApellidos(), "apellidos", 100));
            n.setRif(Validaciones.requerido(n.getRif(), "RIF", 20).toUpperCase(java.util.Locale.ROOT));
        } else if (p instanceof PersonaJuridica j) {
            j.setNombreEmpresa(Validaciones.requerido(j.getNombreEmpresa(), "nombre de la empresa", 150));
            j.setNombreRepresentanteLegal(
                    Validaciones.requerido(j.getNombreRepresentanteLegal(), "representante legal", 150));
        }
    }
}
