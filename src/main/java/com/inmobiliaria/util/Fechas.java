package com.inmobiliaria.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Formato unico de fechas usado en el dominio (texto) y en la base de datos. */
public final class Fechas {

    public static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Fechas() {
    }

    public static String ahora() {
        return LocalDateTime.now().format(FECHA_HORA);
    }
}
