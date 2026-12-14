package com.inmobiliaria.pruebas;

import com.inmobiliaria.dao.AsesorDao;
import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dao.PropiedadDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dominio.Apartamento;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Casa;
import com.inmobiliaria.dominio.DocOpcional;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.LocalComercial;
import com.inmobiliaria.dominio.Oficina;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.dominio.PropiedadFactory;
import com.inmobiliaria.dominio.Terreno;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.excepcion.PersistenciaException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * DAOs en memoria SOLO para pruebas. Imitan lo importante de MySQL: devuelven COPIAS nuevas en cada
 * lectura, aplican unicidad y simulan las claves foraneas (no dejan borrar una propiedad/persona
 * mientras tenga documentos), para detectar errores de orden en los servicios.
 */
public final class DaosEnMemoria {

    private long seq = 0;
    final Map<String, Asesor> asesores = new LinkedHashMap<>();
    final Map<String, Persona> personas = new LinkedHashMap<>();
    final Map<String, String> personaRegistradaPor = new HashMap<>();
    final Map<String, Propiedad> propiedades = new LinkedHashMap<>();
    final Map<String, String> propiedadDeAsesor = new HashMap<>();
    /** idPersona -> (idPropiedad -> porcentaje) */
    final Map<String, Map<String, BigDecimal>> asociaciones = new HashMap<>();
    final List<Fila> filasDocumentos = new ArrayList<>();
    final Map<String, String[]> ranurasOpcionales = new LinkedHashMap<>(); // idOpc -> {idPropiedad, nombre, idDocumento}
    boolean fallarProximoRegistroDocumento = false;

    public final AsesorDao asesorDao = new AsesorMem();
    public final DocumentoDao documentoDao = new DocumentoMem();
    public final PersonaDao personaDao = new PersonaMem();
    public final PropiedadDao propiedadDao = new PropiedadMem();
    public final Transaccion transaccion = new Transaccion() {
        @Override
        public <T> T ejecutar(Supplier<T> trabajo) {
            return trabajo.get();
        }

        @Override
        public void ejecutarSinResultado(Runnable trabajo) {
            trabajo.run();
        }
    };

    private String siguiente() {
        return String.valueOf(++seq);
    }

    static final class Fila {
        DocumentoPdf doc;
        String idPropiedad;
        String idPersona;
        boolean vigente = true;
    }

    // ------------------------------------------------------------------ copias

    static DocumentoPdf copia(DocumentoPdf d) {
        DocumentoPdf c = new DocumentoPdf();
        c.setIdDocumento(d.getIdDocumento());
        c.setCategoria(d.getCategoria());
        c.setRutaArchivo(d.getRutaArchivo());
        c.setNombreArchivo(d.getNombreArchivo());
        c.setNombreOriginal(d.getNombreOriginal());
        c.setTamanoBytes(d.getTamanoBytes());
        c.setHashSha256(d.getHashSha256());
        c.setEstado(d.getEstado());
        c.setMotivoRechazo(d.getMotivoRechazo());
        c.setFechaSubida(d.getFechaSubida());
        c.setFechaVencimiento(d.getFechaVencimiento());
        return c;
    }

    static Propiedad copiaBase(Propiedad p) {
        Propiedad c = PropiedadFactory.crear(p.getTipoPropiedad());
        c.setIdPropiedad(p.getIdPropiedad());
        c.setTipoOperacion(p.getTipoOperacion());
        c.setMts2(p.getMts2());
        c.setPrecio(p.getPrecio());
        c.setDireccion(p.getDireccion());
        c.setDescripcion(p.getDescripcion());
        c.setEstado(p.getEstado());
        c.setEstadoExpediente(p.getEstadoExpediente());
        if (p instanceof Casa x) {
            ((Casa) c).setTipoDeCasa(x.getTipoDeCasa());
            ((Casa) c).setUrbanizacionCerrada(x.isUrbanizacionCerrada());
        } else if (p instanceof Apartamento x) {
            Apartamento y = (Apartamento) c;
            y.setTipoApto(x.getTipoApto());
            y.setPiso(x.getPiso());
            y.setNroApto(x.getNroApto());
            y.setPuestosEstacionamiento(x.getPuestosEstacionamiento());
            y.setTieneMaletero(x.isTieneMaletero());
        } else if (p instanceof Oficina x) {
            Oficina y = (Oficina) c;
            y.setTipoEdificacion(x.getTipoEdificacion());
            y.setPuestosEstacionamiento(x.getPuestosEstacionamiento());
            y.setControlDeAcesso(x.isControlDeAcesso());
        } else if (p instanceof Terreno x) {
            ((Terreno) c).setVarUrbanaTerreno(x.getVarUrbanaTerreno());
            ((Terreno) c).setTopografia(x.getTopografia());
        } else if (p instanceof LocalComercial x) {
            ((LocalComercial) c).setUbicacionLocal(x.getUbicacionLocal());
        }
        return c;
    }

    static Persona copiaBase(Persona p) {
        Persona c;
        if (p instanceof PersonaNatural n) {
            PersonaNatural x = new PersonaNatural();
            x.setNombres(n.getNombres());
            x.setApellidos(n.getApellidos());
            x.setRif(n.getRif());
            c = x;
        } else {
            PersonaJuridica j = (PersonaJuridica) p;
            PersonaJuridica x = new PersonaJuridica();
            x.setNombreEmpresa(j.getNombreEmpresa());
            x.setNombreRepresentanteLegal(j.getNombreRepresentanteLegal());
            c = x;
        }
        c.setIdPersona(p.getIdPersona());
        c.setDocIdentidad(p.getDocIdentidad());
        c.setNroTelefono(p.getNroTelefono());
        return c;
    }

    // ------------------------------------------------------------------ asesores

    private final class AsesorMem implements AsesorDao {
        @Override
        public Asesor insertar(Asesor a) {
            if (asesores.values().stream().anyMatch(x -> x.getCorreo().equalsIgnoreCase(a.getCorreo()))) {
                throw new NegocioException("correo duplicado");
            }
            a.setIdAsesor(siguiente());
            asesores.put(a.getIdAsesor(), copiar(a));
            return a;
        }

        @Override
        public Optional<Asesor> buscarPorCorreo(String correo) {
            return asesores.values().stream().filter(x -> x.getCorreo().equalsIgnoreCase(correo)).findFirst()
                    .map(AsesorMem::copiar);
        }

        @Override
        public Optional<Asesor> buscarPorId(String id) {
            return Optional.ofNullable(asesores.get(id)).map(AsesorMem::copiar);
        }

        @Override
        public void actualizarContrasena(String id, String hash) {
            asesores.get(id).setContrasena(hash);
        }

        private static Asesor copiar(Asesor a) {
            Asesor c = new Asesor();
            c.setIdAsesor(a.getIdAsesor());
            c.setNombres(a.getNombres());
            c.setApellidos(a.getApellidos());
            c.setCorreo(a.getCorreo());
            c.setContrasena(a.getContrasena());
            c.setNroTelefono(a.getNroTelefono());
            return c;
        }
    }

    // ------------------------------------------------------------------ documentos

    private final class DocumentoMem implements DocumentoDao {
        @Override
        public DocumentoPdf registrar(DocumentoPdf doc, String idPropiedad, String idPersonaJuridica) {
            if (fallarProximoRegistroDocumento) {
                fallarProximoRegistroDocumento = false;
                throw new PersistenciaException("fallo simulado de base de datos", null);
            }
            boolean dueno1 = idPropiedad != null && !idPropiedad.isBlank();
            boolean dueno2 = idPersonaJuridica != null && !idPersonaJuridica.isBlank();
            if (dueno1 == dueno2) {
                throw new IllegalArgumentException("exactamente un dueno");
            }
            if (!DocumentoPdf.CAT_OPCIONAL.equals(doc.getCategoria())) {
                for (Fila f : filasDocumentos) {
                    if (f.vigente && f.doc.getCategoria().equals(doc.getCategoria())
                            && ((dueno1 && idPropiedad.equals(f.idPropiedad))
                            || (dueno2 && idPersonaJuridica.equals(f.idPersona)))) {
                        f.vigente = false;
                    }
                }
            }
            doc.setIdDocumento(siguiente());
            Fila f = new Fila();
            f.doc = copia(doc);
            f.idPropiedad = dueno1 ? idPropiedad : null;
            f.idPersona = dueno2 ? idPersonaJuridica : null;
            filasDocumentos.add(f);
            return doc;
        }

        @Override
        public Optional<DocumentoConDueno> buscarPorId(String idDocumento) {
            return filasDocumentos.stream()
                    .filter(f -> f.doc.getIdDocumento().equals(idDocumento))
                    .findFirst()
                    .map(f -> new DocumentoConDueno(copia(f.doc), f.idPropiedad, f.idPersona));
        }

        @Override
        public Optional<DocumentoPdf> buscarVigente(String idPropiedad, String idPersonaJuridica, String categoria) {
            return filasDocumentos.stream()
                    .filter(f -> f.vigente && f.doc.getCategoria().equals(categoria)
                            && ((idPropiedad != null && idPropiedad.equals(f.idPropiedad))
                            || (idPersonaJuridica != null && idPersonaJuridica.equals(f.idPersona))))
                    .map(f -> copia(f.doc)).reduce((a, b) -> b);
        }

        @Override
        public List<DocumentoPdf> listarVigentesPorPropiedad(String idPropiedad) {
            List<DocumentoPdf> r = new ArrayList<>();
            for (Fila f : filasDocumentos) {
                if (f.vigente && idPropiedad.equals(f.idPropiedad) && !DocumentoPdf.CAT_OPCIONAL.equals(f.doc.getCategoria())) {
                    r.add(copia(f.doc));
                }
            }
            return r;
        }

        @Override
        public void actualizarEstado(String idDocumento, String estado, String motivo) {
            for (Fila f : filasDocumentos) {
                if (f.doc.getIdDocumento().equals(idDocumento)) {
                    f.doc.setEstado(estado);
                    f.doc.setMotivoRechazo(motivo == null ? "" : motivo);
                    return;
                }
            }
            throw new NegocioException("El documento " + idDocumento + " no existe.");
        }

        @Override
        public DocOpcional registrarOpcional(String idPropiedad, String nombreDoc, DocumentoPdf doc) {
            doc.setCategoria(DocumentoPdf.CAT_OPCIONAL);
            registrar(doc, idPropiedad, null);
            String idOpc = siguiente();
            ranurasOpcionales.put(idOpc, new String[] {idPropiedad, nombreDoc, doc.getIdDocumento()});
            DocOpcional op = new DocOpcional();
            op.setIdDoc(idOpc);
            op.setNombreDoc(nombreDoc);
            op.setDocumento(doc);
            return op;
        }

        @Override
        public List<DocOpcional> listarOpcionales(String idPropiedad) {
            List<DocOpcional> r = new ArrayList<>();
            ranurasOpcionales.forEach((idOpc, s) -> {
                if (s[0].equals(idPropiedad)) {
                    DocOpcional op = new DocOpcional();
                    op.setIdDoc(idOpc);
                    op.setNombreDoc(s[1]);
                    filasDocumentos.stream().filter(f -> f.doc.getIdDocumento().equals(s[2])).findFirst()
                            .ifPresent(f -> op.setDocumento(copia(f.doc)));
                    r.add(op);
                }
            });
            return r;
        }

        @Override
        public List<String> listarRutasPorPropiedad(String idPropiedad) {
            List<String> r = new ArrayList<>();
            filasDocumentos.stream().filter(f -> idPropiedad.equals(f.idPropiedad)).forEach(f -> r.add(f.doc.getRutaArchivo()));
            return r;
        }

        @Override
        public List<String> listarRutasPorPersonaJuridica(String idPersona) {
            List<String> r = new ArrayList<>();
            filasDocumentos.stream().filter(f -> idPersona.equals(f.idPersona)).forEach(f -> r.add(f.doc.getRutaArchivo()));
            return r;
        }

        @Override
        public void eliminarPorPropiedad(String idPropiedad) {
            ranurasOpcionales.values().removeIf(s -> s[0].equals(idPropiedad));
            filasDocumentos.removeIf(f -> idPropiedad.equals(f.idPropiedad));
        }

        @Override
        public void eliminarPorPersonaJuridica(String idPersona) {
            filasDocumentos.removeIf(f -> idPersona.equals(f.idPersona));
        }
    }

    // ------------------------------------------------------------------ propiedades

    private final class PropiedadMem implements PropiedadDao {
        @Override
        public Propiedad insertar(Propiedad p, String idAsesor) {
            p.setIdPropiedad(siguiente());
            propiedades.put(p.getIdPropiedad(), copiaBase(p));
            propiedadDeAsesor.put(p.getIdPropiedad(), idAsesor);
            return p;
        }

        private Propiedad leer(String id) {
            Propiedad c = copiaBase(propiedades.get(id));
            for (DocumentoPdf d : documentoDao.listarVigentesPorPropiedad(id)) {
                switch (d.getCategoria()) {
                    case DocumentoPdf.CAT_DOC_PROPIEDAD -> c.setDocPropiedad(d);
                    case DocumentoPdf.CAT_FICHA_CATASTRAL -> c.setFichaCatastral(d);
                    case DocumentoPdf.CAT_IMPUESTO_MUNICIPAL -> c.setImpuestoMunicipal(d);
                    default -> { }
                }
            }
            documentoDao.listarOpcionales(id).forEach(c::agregarDocOpcional);
            return c;
        }

        @Override
        public Optional<Propiedad> buscarPorId(String id) {
            return propiedades.containsKey(id) ? Optional.of(leer(id)) : Optional.empty();
        }

        @Override
        public List<Propiedad> listarPorAsesor(String idAsesor) {
            List<Propiedad> r = new ArrayList<>();
            propiedades.keySet().stream().filter(id -> idAsesor.equals(propiedadDeAsesor.get(id))).forEach(id -> r.add(leer(id)));
            return r;
        }

        @Override
        public List<Propiedad> listarPorPropietario(String idPersona) {
            List<Propiedad> r = new ArrayList<>();
            asociaciones.getOrDefault(idPersona, Map.of()).keySet().forEach(id -> r.add(leer(id)));
            return r;
        }

        @Override
        public void actualizar(Propiedad p) {
            propiedades.put(p.getIdPropiedad(), copiaBase(p));
        }

        @Override
        public void actualizarEstado(String id, String estado) {
            propiedades.get(id).setEstado(estado);
        }

        @Override
        public void actualizarEstadoExpediente(String id, String estado) {
            propiedades.get(id).setEstadoExpediente(estado);
        }

        @Override
        public void eliminar(String id) {
            if (filasDocumentos.stream().anyMatch(f -> id.equals(f.idPropiedad))
                    || ranurasOpcionales.values().stream().anyMatch(s -> s[0].equals(id))) {
                throw new PersistenciaException("FK: la propiedad aun tiene documentos", null);
            }
            propiedades.remove(id);
            propiedadDeAsesor.remove(id);
            asociaciones.values().forEach(m -> m.remove(id));
        }
    }

    // ------------------------------------------------------------------ personas

    private final class PersonaMem implements PersonaDao {
        private Persona leer(String id) {
            Persona c = copiaBase(personas.get(id));
            if (c instanceof PersonaJuridica j) {
                documentoDao.buscarVigente(null, id, DocumentoPdf.CAT_ACTA_CONJUNTIVA).ifPresent(j::setActaConjuntiva);
                documentoDao.buscarVigente(null, id, DocumentoPdf.CAT_ACTA_ASAMBLEAS).ifPresent(j::setActaAsambleas);
            }
            return c;
        }

        @Override
        public Persona insertar(Persona p, String idAsesor) {
            if (personas.values().stream().anyMatch(x -> x.getDocIdentidad().equals(p.getDocIdentidad()))) {
                throw new NegocioException("documento duplicado (restriccion UNIQUE)");
            }
            p.setIdPersona(siguiente());
            personas.put(p.getIdPersona(), copiaBase(p));
            personaRegistradaPor.put(p.getIdPersona(), idAsesor);
            return p;
        }

        @Override
        public void actualizar(Persona p) {
            personas.put(p.getIdPersona(), copiaBase(p));
        }

        @Override
        public void eliminar(String id) {
            if (filasDocumentos.stream().anyMatch(f -> id.equals(f.idPersona))) {
                throw new PersistenciaException("FK: la persona juridica aun tiene documentos", null);
            }
            personas.remove(id);
            personaRegistradaPor.remove(id);
            asociaciones.remove(id);
        }

        @Override
        public Optional<Persona> buscarPorId(String id) {
            return personas.containsKey(id) ? Optional.of(leer(id)) : Optional.empty();
        }

        @Override
        public Optional<Persona> buscarPorDocIdentidad(String doc) {
            return personas.values().stream().filter(p -> p.getDocIdentidad().equals(doc)).findFirst()
                    .map(p -> leer(p.getIdPersona()));
        }

        @Override
        public List<Persona> buscar(String texto) {
            String t = texto.toLowerCase();
            List<Persona> r = new ArrayList<>();
            for (Persona p : personas.values()) {
                String todo = (p.getDocIdentidad() + " " + p.getNombreCompleto() + " "
                        + (p instanceof PersonaNatural n ? n.getRif() : ((PersonaJuridica) p).getNombreRepresentanteLegal())).toLowerCase();
                if (todo.contains(t)) {
                    r.add(leer(p.getIdPersona()));
                }
            }
            return r;
        }

        @Override
        public List<Persona> listarRelacionadasConAsesor(String idAsesor) {
            List<Persona> r = new ArrayList<>();
            for (String id : personas.keySet()) {
                boolean registrada = idAsesor.equals(personaRegistradaPor.get(id));
                boolean duena = asociaciones.getOrDefault(id, Map.of()).keySet().stream()
                        .anyMatch(pr -> idAsesor.equals(propiedadDeAsesor.get(pr)));
                if (registrada || duena) {
                    r.add(leer(id));
                }
            }
            return r;
        }

        @Override
        public List<Persona> listarPorPropiedad(String idPropiedad) {
            List<Persona> r = new ArrayList<>();
            asociaciones.forEach((idPersona, m) -> {
                if (m.containsKey(idPropiedad)) {
                    r.add(leer(idPersona));
                }
            });
            return r;
        }

        @Override
        public int contarInmuebles(String id) {
            return asociaciones.getOrDefault(id, Map.of()).size();
        }

        @Override
        public boolean existeAsociacion(String idPersona, String idPropiedad) {
            return asociaciones.getOrDefault(idPersona, Map.of()).containsKey(idPropiedad);
        }

        @Override
        public BigDecimal sumarParticipacion(String idPropiedad) {
            BigDecimal s = BigDecimal.ZERO;
            for (Map<String, BigDecimal> m : asociaciones.values()) {
                s = s.add(m.getOrDefault(idPropiedad, BigDecimal.ZERO));
            }
            return s;
        }

        @Override
        public Map<String, BigDecimal> participacionesPorPropiedad(String idPropiedad) {
            Map<String, BigDecimal> r = new java.util.LinkedHashMap<>();
            asociaciones.forEach((idPersona, m) -> {
                if (m.containsKey(idPropiedad)) {
                    r.put(idPersona, m.get(idPropiedad));
                }
            });
            return r;
        }

        @Override
        public void asociar(String idPersona, String idPropiedad, BigDecimal pct) {
            asociaciones.computeIfAbsent(idPersona, k -> new HashMap<>()).put(idPropiedad, pct);
        }

        @Override
        public void desasociar(String idPersona, String idPropiedad) {
            asociaciones.getOrDefault(idPersona, new HashMap<>()).remove(idPropiedad);
        }
    }
}
