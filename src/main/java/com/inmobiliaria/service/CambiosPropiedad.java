package com.inmobiliaria.service;

/** Cambios a aplicar a una propiedad. Un campo en null significa "no modificar". */
public record CambiosPropiedad(
        String tipoPropiedad,
        String tipoOperacion,
        String mts2,
        Double precio,
        String direccion,
        String descripcion,
        String estado,
        Boolean urbanizacionCerrada,
        String tipoDeCasa,
        String tipoApto,
        String piso,
        String nroApto,
        Integer puestosEstacionamiento,
        Boolean tieneMaletero,
        String tipoEdificacion,
        Boolean controlDeAcceso,
        String varUrbanaTerreno,
        String topografia,
        String ubicacionLocal) {

    public static CambiosPropiedad vacio() {
        return new CambiosPropiedad(
                null, null, null, null, null, null, null,
                null, null, null, null, null, null, null,
                null, null, null, null, null);
    }
}
