package com.inmobiliaria.service;

import com.inmobiliaria.dominio.Asesor;

/** Canal de aviso al asesor. Hoy imprime en consola; mañana puede ser SMTP sin tocar la logica. */
public interface NotificadorCorreo {

    void enviarContrasenaTemporal(Asesor asesor, String contrasenaTemporal);
}
