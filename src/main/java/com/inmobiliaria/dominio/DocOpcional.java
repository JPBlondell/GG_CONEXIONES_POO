package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;
import java.util.Objects;

/**
 * Documento opcional de una propiedad. Estado, fecha y ruta viven en su {@link DocumentoPdf}
 * (una sola fuente de verdad); los getters/setters del UML delegan en el.
 */
public class DocOpcional {

    private String idDoc = "";
    private String nombreDoc = "";
    private DocumentoPdf documento = new DocumentoPdf();

    public DocOpcional() {
        documento.setCategoria(DocumentoPdf.CAT_OPCIONAL);
    }

    /** Cambia el estado (acepta "por procesar", "en proceso", "procesado"...). */
    public void actualizarEstatus(String nuevoEstatus) {
        documento.setEstado(DocumentoPdf.normalizarEstado(nuevoEstatus));
    }

    public String getIdDoc() {
        return idDoc;
    }

    public void setIdDoc(String idDoc) {
        this.idDoc = Texto.limpio(idDoc);
    }

    public String getNombreDoc() {
        return nombreDoc;
    }

    public void setNombreDoc(String nombreDoc) {
        this.nombreDoc = Texto.limpio(nombreDoc);
    }

    public String getEstado() {
        return documento.getEstado();
    }

    public void setEstado(String estado) {
        documento.setEstado(estado);
    }

    public String getFechaSubida() {
        return documento.getFechaSubida();
    }

    public void setFechaSubida(String fechaSubida) {
        documento.setFechaSubida(fechaSubida);
    }

    public String getRutaArchivo() {
        return documento.getRutaArchivo();
    }

    public void setRutaArchivo(String rutaArchivo) {
        documento.setRutaArchivo(rutaArchivo);
    }

    public DocumentoPdf getDocumento() {
        return documento;
    }

    public void setDocumento(DocumentoPdf documento) {
        this.documento = (documento != null) ? documento : new DocumentoPdf();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DocOpcional otro)) {
            return false;
        }
        return !idDoc.isEmpty() && idDoc.equals(otro.idDoc);
    }

    @Override
    public int hashCode() {
        return idDoc.isEmpty() ? System.identityHashCode(this) : Objects.hash(idDoc);
    }
}
