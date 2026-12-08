package com.inmobiliaria.storage;

/** Resultado de guardar un PDF: datos para registrar en la base de datos. */
public record ArchivoAlmacenado(
        String rutaRelativa,
        String nombreAlmacenado,
        String nombreOriginal,
        long tamanoBytes,
        String hashSha256) {
}
