package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Crea la subclase de Propiedad que corresponde al tipo elegido (los «create» del UML). */
public final class PropiedadFactory {

    private PropiedadFactory() {
    }

    public static Propiedad crear(String tipo) {
        switch (Texto.clave(tipo)) {
            case "CASA":
                return new Casa();
            case "APARTAMENTO":
                return new Apartamento();
            case "OFICINA":
                return new Oficina();
            case "TERRENO":
                return new Terreno();
            case "LOCAL_COMERCIAL":
            case "LOCAL":
                return new LocalComercial();
            default:
                throw new IllegalArgumentException("Tipo de propiedad no soportado: " + tipo);
        }
    }
}
