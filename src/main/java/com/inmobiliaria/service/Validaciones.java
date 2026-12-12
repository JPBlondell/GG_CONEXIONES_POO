package com.inmobiliaria.service;

import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.util.Texto;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/** Validaciones de entrada compartidas por los servicios y la capa web. Todas lanzan NegocioException. */
public final class Validaciones {

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^[0-9+()\\-\\s]{7,20}$");

    private Validaciones() {
    }

    public static String requerido(String valor, String campo, int max) {
        String v = Texto.limpio(valor);
        if (v.isEmpty()) {
            throw new NegocioException("El campo '" + campo + "' es obligatorio.");
        }
        if (v.length() > max) {
            throw new NegocioException("El campo '" + campo + "' no puede superar " + max + " caracteres.");
        }
        return v;
    }

    public static String opcional(String valor, String campo, int max) {
        String v = Texto.limpio(valor);
        if (v.length() > max) {
            throw new NegocioException("El campo '" + campo + "' no puede superar " + max + " caracteres.");
        }
        return v;
    }

    public static String correo(String valor) {
        String v = requerido(valor, "correo", 150).toLowerCase();
        if (!CORREO.matcher(v).matches()) {
            throw new NegocioException("El correo no tiene un formato valido.");
        }
        return v;
    }

    public static String telefono(String valor) {
        String v = requerido(valor, "telefono", 20);
        long digitos = v.chars().filter(Character::isDigit).count();
        if (!TELEFONO.matcher(v).matches() || digitos < 7) {
            throw new NegocioException("El telefono no es valido (use 7 a 20 caracteres: digitos, +, -, parentesis).");
        }
        return v;
    }

    public static void contrasena(String valor) {
        if (valor == null || valor.length() < 8) {
            throw new NegocioException("La contrasena debe tener al menos 8 caracteres.");
        }
    }

    /** Numero con hasta 2 decimales, mayor que cero (o >= 0 si permitirCero) y con maximo {@code enteros} digitos enteros. */
    public static BigDecimal decimal(String valor, String campo, int enteros, boolean permitirCero) {
        BigDecimal bd;
        try {
            bd = new BigDecimal(Texto.limpio(valor).replace(',', '.')).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new NegocioException("El campo '" + campo + "' debe ser un numero (ej. 120.50).");
        }
        if (bd.signum() < 0 || (!permitirCero && bd.signum() == 0)) {
            throw new NegocioException("El campo '" + campo + "' debe ser "
                    + (permitirCero ? "mayor o igual a cero." : "mayor que cero."));
        }
        if (bd.precision() - bd.scale() > enteros) {
            throw new NegocioException("El campo '" + campo + "' es demasiado grande.");
        }
        return bd;
    }

    public static int enteroNoNegativo(int valor, String campo, int max) {
        if (valor < 0 || valor > max) {
            throw new NegocioException("El campo '" + campo + "' debe estar entre 0 y " + max + ".");
        }
        return valor;
    }
}
