package com.inmobiliaria.service;

/** Cambios a aplicar a un propietario. Un campo en null significa "no modificar". */
public record CambiosPersona(
        String docIdentidad,
        String nroTelefono,
        String nombres,
        String apellidos,
        String rif,
        String nombreEmpresa,
        String nombreRepresentanteLegal) {

    public static CambiosPersona vacio() {
        return new CambiosPersona(null, null, null, null, null, null, null);
    }
}
