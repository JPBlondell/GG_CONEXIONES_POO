package com.inmobiliaria.service;

import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.DocOpcional;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import com.inmobiliaria.storage.ArchivoAlmacenado;
import com.inmobiliaria.util.Fechas;
import com.inmobiliaria.util.Texto;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Carga de PDFs, validacion de expedientes y auditoria documental
 * (Casos de Uso: Verificar Expedientes / Frag. Sec. Auditoria Documental).
 */
public class ExpedienteService {

    private static final Logger LOG = Logger.getLogger(ExpedienteService.class.getName());
    private static final Set<String> CATEGORIAS_PROPIEDAD = Set.of(
            DocumentoPdf.CAT_DOC_PROPIEDAD, DocumentoPdf.CAT_FICHA_CATASTRAL, DocumentoPdf.CAT_IMPUESTO_MUNICIPAL);
    private static final Set<String> CATEGORIAS_ACTA = Set.of(
            DocumentoPdf.CAT_ACTA_CONJUNTIVA, DocumentoPdf.CAT_ACTA_ASAMBLEAS);

    private final SesionAsesor sesion;
    private final DocumentoDao documentoDao;
    private final PersonaDao personaDao;
    private final AlmacenamientoDocumentos almacenamiento;
    private final ExpedienteEvaluador evaluador;
    private final Transaccion tx;

    public ExpedienteService(SesionAsesor sesion, DocumentoDao documentoDao, PersonaDao personaDao,
                             AlmacenamientoDocumentos almacenamiento, ExpedienteEvaluador evaluador, Transaccion tx) {
        this.sesion = sesion;
        this.documentoDao = documentoDao;
        this.personaDao = personaDao;
        this.almacenamiento = almacenamiento;
        this.evaluador = evaluador;
        this.tx = tx;
    }

    // ================================================================== carga de documentos

    /** Carga (o reemplaza; la version anterior queda en historial) un documento obligatorio de la propiedad. */
    public DocumentoPdf cargarDocumentoPropiedad(String idPropiedad, String categoria, Path pdf) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = PropiedadService.gestionada(a, idPropiedad);
        String cat = Texto.clave(categoria);
        if (!CATEGORIAS_PROPIEDAD.contains(cat)) {
            throw new NegocioException("Categoria no valida. Use: DOC_PROPIEDAD, FICHA_CATASTRAL o IMPUESTO_MUNICIPAL.");
        }
        DocumentoPdf doc = guardarYRegistrar(pdf, "propiedades/" + p.getIdPropiedad(), cat, "",
                d -> documentoDao.registrar(d, p.getIdPropiedad(), null));
        switch (cat) {
            case DocumentoPdf.CAT_DOC_PROPIEDAD -> p.setDocPropiedad(doc);
            case DocumentoPdf.CAT_FICHA_CATASTRAL -> p.setFichaCatastral(doc);
            default -> p.setImpuestoMunicipal(doc);
        }
        sincronizar(a, p);
        return doc;
    }

    /** Agrega un documento opcional (nombre libre + PDF) a la propiedad. */
    public DocOpcional agregarDocumentoOpcional(String idPropiedad, String nombreDoc, Path pdf) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = PropiedadService.gestionada(a, idPropiedad);
        String nombre = Validaciones.requerido(nombreDoc, "nombre del documento", 150);
        DocOpcional[] creado = new DocOpcional[1];
        guardarYRegistrar(pdf, "propiedades/" + p.getIdPropiedad(), DocumentoPdf.CAT_OPCIONAL, "", d -> {
            creado[0] = documentoDao.registrarOpcional(p.getIdPropiedad(), nombre, d);
            return creado[0].getDocumento();
        });
        p.agregarDocOpcional(creado[0]);
        return creado[0];
    }

    /**
     * Carga un acta de una persona juridica. {@code vencimiento} (yyyy-MM-dd) es opcional; si se
     * informa, no puede estar en el pasado.
     */
    public DocumentoPdf cargarActa(String idPersona, String categoria, Path pdf, String vencimiento) {
        Asesor a = sesion.requerirAsesor();
        String cat = Texto.clave(categoria);
        if (!CATEGORIAS_ACTA.contains(cat)) {
            throw new NegocioException("Categoria no valida. Use: ACTA_CONJUNTIVA o ACTA_ASAMBLEAS.");
        }
        PersonaJuridica j = personaJuridica(a, idPersona);
        String venc = validarVencimiento(vencimiento);
        DocumentoPdf doc = guardarYRegistrar(pdf, "personas/" + j.getIdPersona(), cat, venc,
                d -> documentoDao.registrar(d, null, j.getIdPersona()));
        if (DocumentoPdf.CAT_ACTA_CONJUNTIVA.equals(cat)) {
            j.setActaConjuntiva(doc);
        } else {
            j.setActaAsambleas(doc);
        }
        sincronizarPropiedadesDe(a, j);
        return doc;
    }

    // ================================================================== consulta

    /** Estatus registrado del expediente: COMPLETO o PENDIENTE. */
    public String consultarEstatusExpediente(String idPropiedad) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = PropiedadService.gestionada(a, idPropiedad);
        return p.consultarEstatusExpediente(p.getIdPropiedad());
    }

    /** Todos los documentos del expediente: los de la propiedad, sus opcionales y las actas de sus propietarios juridicos. */
    public List<ItemExpediente> listarItems(String idPropiedad) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = PropiedadService.gestionada(a, idPropiedad);
        List<ItemExpediente> items = new ArrayList<>();
        String id = p.getIdPropiedad();
        items.add(itemPropiedad(id, DocumentoPdf.CAT_DOC_PROPIEDAD, "Documento de propiedad", p.getDocPropiedad()));
        items.add(itemPropiedad(id, DocumentoPdf.CAT_FICHA_CATASTRAL, "Ficha catastral", p.getFichaCatastral()));
        items.add(itemPropiedad(id, DocumentoPdf.CAT_IMPUESTO_MUNICIPAL, "Impuesto municipal", p.getImpuestoMunicipal()));
        p.getDocumentosOp().values().stream()
                .sorted(Comparator.comparingLong(o -> Long.parseLong(o.getIdDoc())))
                .forEach(o -> items.add(itemPropiedad(id, o.getIdDoc(), "Opcional: " + o.getNombreDoc(), o.getDocumento())));
        for (Persona persona : a.getPropietarios()) {
            if (persona instanceof PersonaJuridica j && persona.getInmueblesAsociados().contains(p)) {
                items.add(itemPersona(j, DocumentoPdf.CAT_ACTA_CONJUNTIVA, "Acta conjuntiva - " + j.getNombreEmpresa(),
                        j.getActaConjuntiva()));
                items.add(itemPersona(j, DocumentoPdf.CAT_ACTA_ASAMBLEAS, "Acta de asambleas - " + j.getNombreEmpresa(),
                        j.getActaAsambleas()));
            }
        }
        return items;
    }

    /** Documentos cargados que aun no estan PROCESADO (la condicion del loop "mientras existan documentos por auditar"). */
    public List<ItemExpediente> documentosPorAuditar(String idPropiedad) {
        List<ItemExpediente> pendientes = new ArrayList<>();
        for (ItemExpediente i : listarItems(idPropiedad)) {
            if (i.cargado() && !DocumentoPdf.ESTADO_PROCESADO.equals(i.estado())) {
                pendientes.add(i);
            }
        }
        return pendientes;
    }

    // ================================================================== auditoria

    /** Cambia el estado de un documento de la propiedad (obligatorio u opcional) y re-evalua el expediente. */
    public void cambiarEstadoDocumento(String idPropiedad, String clave, String nuevoEstado, String motivo) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = PropiedadService.gestionada(a, idPropiedad);
        String estado = estadoCanonico(nuevoEstado);
        DocumentoPdf doc = p.obtenerDocumento(clave)
                .orElseThrow(() -> new NegocioException("No existe el documento '" + clave + "' en la propiedad."));
        aplicarEstado(doc, estado, motivo, () -> p.cambiarEstatusDocumento(clave, estado));
        sincronizar(a, p);
    }

    /** Cambia el estado de un acta de una persona juridica y re-evalua los expedientes que la usan. */
    public void cambiarEstadoActa(String idPersona, String categoria, String nuevoEstado, String motivo) {
        Asesor a = sesion.requerirAsesor();
        PersonaJuridica j = personaJuridica(a, idPersona);
        String cat = Texto.clave(categoria);
        if (!CATEGORIAS_ACTA.contains(cat)) {
            throw new NegocioException("Categoria no valida. Use: ACTA_CONJUNTIVA o ACTA_ASAMBLEAS.");
        }
        DocumentoPdf doc = DocumentoPdf.CAT_ACTA_CONJUNTIVA.equals(cat) ? j.getActaConjuntiva() : j.getActaAsambleas();
        aplicarEstado(doc, estadoCanonico(nuevoEstado), motivo, () -> true);
        sincronizarPropiedadesDe(a, j);
    }

    /** "Validar Expediente": registra el expediente como COMPLETO o PENDIENTE y explica que falta. */
    public ResultadoValidacion validarExpediente(String idPropiedad) {
        Asesor a = sesion.requerirAsesor();
        Propiedad p = PropiedadService.gestionada(a, idPropiedad);
        String estado = sincronizar(a, p);
        return new ResultadoValidacion(estado, Propiedad.EXPEDIENTE_COMPLETO.equals(estado),
                evaluador.pendientes(a, p));
    }

    // ================================================================== interno

    /**
     * Guarda el PDF en disco y lo registra en MySQL. Si el registro falla se borra el archivo recien
     * copiado para no dejar huerfanos.
     */
    private DocumentoPdf guardarYRegistrar(Path pdf, String subcarpeta, String categoria, String vencimiento,
                                           java.util.function.Function<DocumentoPdf, DocumentoPdf> registro) {
        ArchivoAlmacenado arch = almacenamiento.guardar(pdf, subcarpeta);
        try {
            DocumentoPdf d = new DocumentoPdf();
            d.setCategoria(categoria);
            d.setRutaArchivo(arch.rutaRelativa());
            d.setNombreArchivo(arch.nombreAlmacenado());
            d.setNombreOriginal(arch.nombreOriginal());
            d.setTamanoBytes(arch.tamanoBytes());
            d.setHashSha256(arch.hashSha256());
            d.setEstado(DocumentoPdf.ESTADO_POR_PROCESAR);
            d.setFechaSubida(Fechas.ahora());
            d.setFechaVencimiento(vencimiento);
            return tx.ejecutar(() -> registro.apply(d));
        } catch (RuntimeException e) {
            try {
                almacenamiento.eliminar(arch.rutaRelativa());
            } catch (RuntimeException limpieza) {
                LOG.log(Level.WARNING, "No se pudo limpiar el archivo huerfano " + arch.rutaRelativa(), limpieza);
            }
            throw e;
        }
    }

    private void aplicarEstado(DocumentoPdf doc, String estado, String motivo, Supplier<Boolean> memoria) {
        if (!doc.tieneArchivo()) {
            throw new NegocioException("El documento aun no tiene archivo cargado.");
        }
        String motivoFinal = DocumentoPdf.ESTADO_RECHAZADO.equals(estado) ? Texto.limpio(motivo) : "";
        tx.ejecutarSinResultado(() -> documentoDao.actualizarEstado(doc.getIdDocumento(), estado, motivoFinal));
        // la base ya confirmo: reflejar en el dominio
        if (!memoria.get()) {
            throw new NegocioException("No se pudo actualizar el documento en memoria.");
        }
        doc.setEstado(estado);
        doc.setMotivoRechazo(motivoFinal);
    }

    private String sincronizar(Asesor a, Propiedad p) {
        return tx.ejecutar(() -> evaluador.sincronizar(a, p));
    }

    private void sincronizarPropiedadesDe(Asesor a, Persona persona) {
        for (Propiedad p : new ArrayList<>(persona.getInmueblesAsociados())) {
            if (a.buscarPropiedadPorId(p.getIdPropiedad()).isPresent()) {
                sincronizar(a, a.buscarPropiedadPorId(p.getIdPropiedad()).get());
            }
        }
    }

    private PersonaJuridica personaJuridica(Asesor a, String idPersona) {
        Persona p = a.buscarPropietarioPorId(idPersona).or(() -> personaDao.buscarPorId(idPersona))
                .orElseThrow(() -> new NegocioException("No existe el propietario " + idPersona + "."));
        if (!(p instanceof PersonaJuridica j)) {
            throw new NegocioException("Las actas solo aplican a personas juridicas.");
        }
        return j;
    }

    private static String estadoCanonico(String estado) {
        try {
            return DocumentoPdf.normalizarEstado(estado);
        } catch (IllegalArgumentException e) {
            throw new NegocioException(e.getMessage());
        }
    }

    private static String validarVencimiento(String vencimiento) {
        String v = Texto.limpio(vencimiento);
        if (v.isEmpty()) {
            return "";
        }
        try {
            if (LocalDate.parse(v).isBefore(LocalDate.now())) {
                throw new NegocioException("La fecha de vencimiento ya paso: el acta estaria vencida.");
            }
            return v;
        } catch (DateTimeParseException e) {
            throw new NegocioException("La fecha de vencimiento debe tener formato yyyy-MM-dd (ej. 2027-12-31).");
        }
    }

    private static ItemExpediente itemPropiedad(String idPropiedad, String clave, String etiqueta, DocumentoPdf d) {
        return new ItemExpediente(ItemExpediente.AMBITO_PROPIEDAD, idPropiedad, clave, etiqueta, d.getEstado(),
                d.tieneArchivo(), d.estaVencido());
    }

    private static ItemExpediente itemPersona(PersonaJuridica j, String clave, String etiqueta, DocumentoPdf d) {
        return new ItemExpediente(ItemExpediente.AMBITO_PERSONA, j.getIdPersona(), clave, etiqueta, d.getEstado(),
                d.tieneArchivo(), d.estaVencido());
    }
}
