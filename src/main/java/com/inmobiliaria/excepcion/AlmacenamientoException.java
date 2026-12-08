package com.inmobiliaria.excepcion;

/** Error tecnico al leer, escribir o borrar archivos de la carpeta de documentos. */
public class AlmacenamientoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AlmacenamientoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
