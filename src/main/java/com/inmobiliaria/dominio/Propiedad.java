package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Superclase de los inmuebles. Igualdad por idPropiedad: agregue una propiedad a un Set
 * solo despues de persistirla (cuando ya tiene id).
 */
public abstract class Propiedad {

    public static final String OPERACION_VENTA = "VENTA";
    public static final String OPERACION_ALQUILER = "ALQUILER";
    public static final Set<String> OPERACIONES_VALIDAS = Set.of(OPERACION_VENTA, OPERACION_ALQUILER);

    public static final String ESTADO_EN_REVISION = "EN_REVISION";
    public static final Set<String> ESTADOS_VALIDOS = Set.of(
            ESTADO_EN_REVISION, "DISPONIBLE", "RESERVADA", "CERRADA", "INACTIVA");

    public static final String EXPEDIENTE_COMPLETO = "COMPLETO";
    public static final String EXPEDIENTE_PENDIENTE = "PENDIENTE";

    private String idPropiedad = "";
    private String tipoOperacion = "";
    private String mts2 = "";
    private double precio = 0.0;
    private String direccion = "";
    private String descripcion = "";
    private String estado = ESTADO_EN_REVISION;
    private String estadoExpediente = EXPEDIENTE_PENDIENTE;
    private DocumentoPdf docPropiedad = new DocumentoPdf();
    private DocumentoPdf fichaCatastral = new DocumentoPdf();
    private DocumentoPdf impuestoMunicipal = new DocumentoPdf();
    private Map<String, DocOpcional> documentosOp = new HashMap<>();

    public Propiedad() {
    }

    /** Discriminador usado en la base de datos: CASA, APARTAMENTO, OFICINA, TERRENO, LOCAL_COMERCIAL. */
    public abstract String getTipoPropiedad();

    /** Los tres documentos obligatorios deben estar procesados y vigentes. */
    public boolean verificarDocumentosCompletos() {
        return docPropiedad.estaVigente() && fichaCatastral.estaVigente() && impuestoMunicipal.estaVigente();
    }

    public void agregarDocOpcional(DocOpcional doc) {
        if (doc == null) {
            throw new IllegalArgumentException("El documento opcional es obligatorio");
        }
        if (doc.getIdDoc().isBlank()) {
            throw new IllegalArgumentException("El documento opcional debe estar registrado (idDoc vacio)");
        }
        documentosOp.put(doc.getIdDoc(), doc);
    }

    /**
     * Busca un documento del expediente por su clave: el id de un DocOpcional o una de las
     * categorias obligatorias (DOC_PROPIEDAD, FICHA_CATASTRAL, IMPUESTO_MUNICIPAL).
     */
    public Optional<DocumentoPdf> obtenerDocumento(String idDoc) {
        if (idDoc == null) {
            return Optional.empty();
        }
        switch (idDoc) {
            case DocumentoPdf.CAT_DOC_PROPIEDAD:
                return Optional.of(docPropiedad);
            case DocumentoPdf.CAT_FICHA_CATASTRAL:
                return Optional.of(fichaCatastral);
            case DocumentoPdf.CAT_IMPUESTO_MUNICIPAL:
                return Optional.of(impuestoMunicipal);
            default:
                DocOpcional op = documentosOp.get(idDoc);
                return op == null ? Optional.empty() : Optional.of(op.getDocumento());
        }
    }

    /** Cambia el estado de un documento. Devuelve false si no existe o aun no tiene archivo. */
    public boolean cambiarEstatusDocumento(String idDoc, String nuevoEstatus) {
        String estadoCanonico = DocumentoPdf.normalizarEstado(nuevoEstatus);
        Optional<DocumentoPdf> doc = obtenerDocumento(idDoc);
        if (doc.isEmpty() || !doc.get().tieneArchivo()) {
            return false;
        }
        doc.get().setEstado(estadoCanonico);
        return true;
    }

    /** Estatus registrado del expediente: COMPLETO, PENDIENTE o NO_ENCONTRADO si el id no es el de esta propiedad. */
    public String consultarEstatusExpediente(String idPropiedad) {
        if (idPropiedad == null || idPropiedad.isBlank() || !idPropiedad.equals(this.idPropiedad)) {
            return "NO_ENCONTRADO";
        }
        return estadoExpediente;
    }

    public String resumen() {
        return String.format("[%s] %s | %s | %s m2 | %.2f | %s | estado: %s | expediente: %s",
                idPropiedad, getTipoPropiedad(), tipoOperacion, mts2, precio, direccion, estado, estadoExpediente);
    }

    public String getIdPropiedad() {
        return idPropiedad;
    }

    public void setIdPropiedad(String idPropiedad) {
        this.idPropiedad = Texto.limpio(idPropiedad);
    }

    public String getTipoOperacion() {
        return tipoOperacion;
    }

    public void setTipoOperacion(String tipoOperacion) {
        this.tipoOperacion = Texto.limpio(tipoOperacion);
    }

    public String getMts2() {
        return mts2;
    }

    public void setMts2(String mts2) {
        this.mts2 = Texto.limpio(mts2);
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = Texto.limpio(direccion);
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = Texto.limpio(descripcion);
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = Texto.esVacio(estado) ? ESTADO_EN_REVISION : estado.trim();
    }

    public String getEstadoExpediente() {
        return estadoExpediente;
    }

    public void setEstadoExpediente(String estadoExpediente) {
        this.estadoExpediente = Texto.esVacio(estadoExpediente) ? EXPEDIENTE_PENDIENTE : estadoExpediente.trim();
    }

    public DocumentoPdf getDocPropiedad() {
        return docPropiedad;
    }

    public void setDocPropiedad(DocumentoPdf docPropiedad) {
        this.docPropiedad = (docPropiedad != null) ? docPropiedad : new DocumentoPdf();
    }

    public DocumentoPdf getFichaCatastral() {
        return fichaCatastral;
    }

    public void setFichaCatastral(DocumentoPdf fichaCatastral) {
        this.fichaCatastral = (fichaCatastral != null) ? fichaCatastral : new DocumentoPdf();
    }

    public DocumentoPdf getImpuestoMunicipal() {
        return impuestoMunicipal;
    }

    public void setImpuestoMunicipal(DocumentoPdf impuestoMunicipal) {
        this.impuestoMunicipal = (impuestoMunicipal != null) ? impuestoMunicipal : new DocumentoPdf();
    }

    public Map<String, DocOpcional> getDocumentosOp() {
        return documentosOp;
    }

    public void setDocumentosOp(Map<String, DocOpcional> documentosOp) {
        this.documentosOp = (documentosOp != null) ? documentosOp : new HashMap<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Propiedad otra)) {
            return false;
        }
        return !idPropiedad.isEmpty() && idPropiedad.equals(otra.idPropiedad);
    }

    @Override
    public int hashCode() {
        return idPropiedad.isEmpty() ? System.identityHashCode(this) : idPropiedad.hashCode();
    }
}
