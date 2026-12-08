package com.inmobiliaria.service;

import com.inmobiliaria.dominio.Asesor;

/** Simula el envio de correo mostrando el mensaje por consola (entorno local, sin SMTP). */
public class NotificadorConsola implements NotificadorCorreo {

    @Override
    public void enviarContrasenaTemporal(Asesor asesor, String contrasenaTemporal) {
        System.out.println("[CORREO SIMULADO] Para: " + asesor.getCorreo());
        System.out.println("[CORREO SIMULADO] Su contrasena temporal es: " + contrasenaTemporal
                + "  (cambiela despues de iniciar sesion)");
    }
}
