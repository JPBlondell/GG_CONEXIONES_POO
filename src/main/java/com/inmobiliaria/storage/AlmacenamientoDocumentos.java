package com.inmobiliaria.storage;

import java.io.InputStream;
import java.nio.file.Path;

/**
 * Contrato del almacenamiento de PDFs. Hoy hay una implementacion en disco local; mañana puede
 * ser un bucket S3 / Cloudflare R2 / Supabase Storage sin cambiar los servicios.
 * Las rutas devueltas son RELATIVAS a la raiz, con "/" como separador (portables entre equipos).
 */
public interface AlmacenamientoDocumentos {

    /**
     * Copia el PDF a {@code subcarpeta} (ej. "propiedades/12") con un nombre unico y seguro.
     * Nunca sobrescribe. Lanza NegocioException si el archivo no es un PDF valido.
     */
    ArchivoAlmacenado guardar(Path origen, String subcarpeta);

    /**
     * Guarda un PDF recibido como flujo (ej. MultipartFile en la API REST) validando extension,
     * cabecera %PDF-, tamano maximo y calculando SHA-256 durante el streaming.
     */
    ArchivoAlmacenado guardar(InputStream contenido, String nombreOriginal, long tamanoDeclarado, String subcarpeta);

    /** Abre un flujo de lectura para servir el PDF almacenado. */
    InputStream abrirLectura(String rutaRelativa);

    /** Ruta absoluta de un documento ya guardado (para abrirlo localmente). */
    Path resolver(String rutaRelativa);

    boolean existe(String rutaRelativa);

    /** Borra un archivo; si no existe no hace nada. */
    void eliminar(String rutaRelativa);

    /** Borra una subcarpeta completa (ej. al eliminar una propiedad). */
    void eliminarCarpeta(String subcarpeta);
}
