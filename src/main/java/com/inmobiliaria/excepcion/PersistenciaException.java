package com.inmobiliaria.excepcion;

/** Error tecnico de acceso a datos (conexion, SQL no esperado). */
public class PersistenciaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
