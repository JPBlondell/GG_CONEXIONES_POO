package com.inmobiliaria.dao;

import com.inmobiliaria.dominio.DocOpcional;
import com.inmobiliaria.dominio.DocumentoPdf;
import java.util.List;
import java.util.Optional;

public interface DocumentoDao {

    /** Documento junto con el identificador de su dueno (propiedad o persona juridica) para control de acceso. */
    record DocumentoConDueno(DocumentoPdf documento, String idPropiedad, String idPersonaJuridica) {
    }

    /**
     * Registra un documento obligatorio/acta (la categoria va en el propio documento). Marca como no
     * vigente la version anterior de la misma categoria y dueno (se conserva el historial).
     * Exactamente uno de idPropiedad / idPersonaJuridica debe venir informado.
     */
    DocumentoPdf registrar(DocumentoPdf doc, String idPropiedad, String idPersonaJuridica);

    Optional<DocumentoConDueno> buscarPorId(String idDocumento);

    Optional<DocumentoPdf> buscarVigente(String idPropiedad, String idPersonaJuridica, String categoria);

    /** Documentos obligatorios vigentes de una propiedad (sin los opcionales). */
    List<DocumentoPdf> listarVigentesPorPropiedad(String idPropiedad);

    void actualizarEstado(String idDocumento, String estado, String motivoRechazo);

    /** Registra el PDF (categoria OPCIONAL) y su "ranura" doc_opcional; asigna idDoc. */
    DocOpcional registrarOpcional(String idPropiedad, String nombreDoc, DocumentoPdf doc);

    List<DocOpcional> listarOpcionales(String idPropiedad);

    /** Rutas de TODOS los archivos de la propiedad, incluido el historial de versiones. */
    List<String> listarRutasPorPropiedad(String idPropiedad);

    List<String> listarRutasPorPersonaJuridica(String idPersona);

    /** Borra las filas de doc_opcional y documento_pdf de la propiedad. */
    void eliminarPorPropiedad(String idPropiedad);

    void eliminarPorPersonaJuridica(String idPersona);
}
