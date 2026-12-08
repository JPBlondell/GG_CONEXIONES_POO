package com.inmobiliaria.excepcion;

/** Violacion de una regla de negocio o dato invalido; su mensaje es apto para mostrarse al usuario. */
public class NegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NegocioException(String mensaje) {
        super(mensaje);
    }

    public NegocioException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
