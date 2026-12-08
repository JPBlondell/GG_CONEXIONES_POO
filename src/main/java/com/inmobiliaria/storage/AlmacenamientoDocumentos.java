package com.inmobiliaria.storage;

import java.nio.file.Path;

/**
 * Contrato del almacenamiento de PDFs. Hoy hay una implementacion en disco local; mañana puede
 * ser una carpeta de red o un bucket sin cambiar los servicios.
 * Las rutas devueltas son RELATIVAS a la raiz, con "/" como separador (portables entre equipos).
 */
public interface AlmacenamientoDocumentos {

    /**
     * Copia el PDF a {@code subcarpeta} (ej. "propiedades/12") con un nombre unico y seguro.
     * Nunca sobrescribe. Lanza NegocioException si el archivo no es un PDF valido.
     */
    ArchivoAlmacenado guardar(Path origen, String subcarpeta);

    /** Ruta absoluta de un documento ya guardado (para abrirlo). */
    Path resolver(String rutaRelativa);

    boolean existe(String rutaRelativa);

    /** Borra un archivo; si no existe no hace nada. */
    void eliminar(String rutaRelativa);

    /** Borra una subcarpeta completa (ej. al eliminar una propiedad). */
    void eliminarCarpeta(String subcarpeta);
}
