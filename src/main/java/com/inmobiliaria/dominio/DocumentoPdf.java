package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;

/**
 * Un archivo PDF guardado en la carpeta gestionada del servidor. En MySQL solo se guarda su metadato.
 * Un documento solo cuenta como valido si tiene archivo, esta PROCESADO y no esta vencido.
 */
public class DocumentoPdf {

    public static final String ESTADO_POR_PROCESAR = "POR_PROCESAR";
    public static final String ESTADO_EN_PROCESO = "EN_PROCESO";
    public static final String ESTADO_PROCESADO = "PROCESADO";
    public static final String ESTADO_RECHAZADO = "RECHAZADO";
    public static final String ESTADO_VENCIDO = "VENCIDO";
    public static final Set<String> ESTADOS_VALIDOS = Set.of(
            ESTADO_POR_PROCESAR, ESTADO_EN_PROCESO, ESTADO_PROCESADO, ESTADO_RECHAZADO, ESTADO_VENCIDO);

    public static final String CAT_DOC_PROPIEDAD = "DOC_PROPIEDAD";
    public static final String CAT_FICHA_CATASTRAL = "FICHA_CATASTRAL";
    public static final String CAT_IMPUESTO_MUNICIPAL = "IMPUESTO_MUNICIPAL";
    public static final String CAT_OPCIONAL = "OPCIONAL";
    public static final String CAT_ACTA_CONJUNTIVA = "ACTA_CONJUNTIVA";
    public static final String CAT_ACTA_ASAMBLEAS = "ACTA_ASAMBLEAS";

    private String idDocumento = "";
    private String categoria = "";
    private String rutaArchivo = "";
    private String nombreArchivo = "";
    private String nombreOriginal = "";
    private long tamanoBytes = 0L;
    private String hashSha256 = "";
    private String estado = ESTADO_POR_PROCESAR;
    private String motivoRechazo = "";
    private String fechaSubida = "";
    private String fechaVencimiento = "";

    public DocumentoPdf() {
    }

    /** Convierte "por procesar", "En proceso", "procesado"... a su valor canonico. */
    public static String normalizarEstado(String estado) {
        String e = Texto.clave(estado);
        if (!ESTADOS_VALIDOS.contains(e)) {
            throw new IllegalArgumentException("Estado de documento no valido: '" + estado
                    + "'. Use: por procesar, en proceso, procesado, rechazado o vencido.");
        }
        return e;
    }

    public boolean tieneArchivo() {
        return rutaArchivo != null && !rutaArchivo.isBlank();
    }

    public boolean estaProcesado() {
        return tieneArchivo() && ESTADO_PROCESADO.equals(estado);
    }

    /** Vencido si tiene fecha de vencimiento anterior a hoy (una fecha ilegible se trata como vencida). */
    public boolean estaVencido() {
        if (fechaVencimiento == null || fechaVencimiento.isBlank()) {
            return false;
        }
        try {
            return LocalDate.parse(fechaVencimiento).isBefore(LocalDate.now());
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    /** Documento utilizable para el expediente: con archivo, procesado y no vencido. */
    public boolean estaVigente() {
        return estaProcesado() && !estaVencido();
    }

    public String getIdDocumento() {
        return idDocumento;
    }

    public void setIdDocumento(String idDocumento) {
        this.idDocumento = Texto.limpio(idDocumento);
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = Texto.limpio(categoria);
    }

    public String getRutaArchivo() {
        return rutaArchivo;
    }

    public void setRutaArchivo(String rutaArchivo) {
        this.rutaArchivo = Texto.limpio(rutaArchivo);
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public void setNombreArchivo(String nombreArchivo) {
        this.nombreArchivo = Texto.limpio(nombreArchivo);
    }

    public String getNombreOriginal() {
        return nombreOriginal;
    }

    public void setNombreOriginal(String nombreOriginal) {
        this.nombreOriginal = Texto.limpio(nombreOriginal);
    }

    public long getTamanoBytes() {
        return tamanoBytes;
    }

    public void setTamanoBytes(long tamanoBytes) {
        this.tamanoBytes = tamanoBytes;
    }

    public String getHashSha256() {
        return hashSha256;
    }

    public void setHashSha256(String hashSha256) {
        this.hashSha256 = Texto.limpio(hashSha256);
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = Texto.esVacio(estado) ? ESTADO_POR_PROCESAR : estado.trim();
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = Texto.limpio(motivoRechazo);
    }

    public String getFechaSubida() {
        return fechaSubida;
    }

    public void setFechaSubida(String fechaSubida) {
        this.fechaSubida = Texto.limpio(fechaSubida);
    }

    /** Fecha ISO (yyyy-MM-dd) o cadena vacia si el documento no vence. */
    public String getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(String fechaVencimiento) {
        this.fechaVencimiento = Texto.limpio(fechaVencimiento);
    }
}
