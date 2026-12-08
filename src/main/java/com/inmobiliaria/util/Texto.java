package com.inmobiliaria.util;

import java.text.Normalizer;
import java.util.Locale;

/** Utilidades de texto compartidas por dominio y servicios. */
public final class Texto {

    private Texto() {
    }

    public static boolean esVacio(String s) {
        return s == null || s.isBlank();
    }

    /** Devuelve el texto sin espacios en los extremos; null pasa a cadena vacia. */
    public static String limpio(String s) {
        return s == null ? "" : s.trim();
    }

    /**
     * Normaliza a una clave canonica: sin tildes, mayusculas y con "_" en lugar de espacios o guiones.
     * Ej.: "por procesar" -> POR_PROCESAR, "Jurídica" -> JURIDICA.
     */
    public static String clave(String s) {
        if (s == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return sinTildes.toUpperCase(Locale.ROOT).replaceAll("[\\s\\-]+", "_");
    }
}
