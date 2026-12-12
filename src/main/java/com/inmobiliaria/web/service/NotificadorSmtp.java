package com.inmobiliaria.web.service;

import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.service.NotificadorCorreo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Envio real de recuperacion de contrasena por SMTP via Spring JavaMailSender.
 * Si spring.mail.host no esta configurado (ej. entorno local sin SMTP), evita fallar el arranque
 * y deja un aviso en el log del servidor sin exponer la contrasena por HTTP.
 */
public class NotificadorSmtp implements NotificadorCorreo {

    private static final Logger LOG = LoggerFactory.getLogger(NotificadorSmtp.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;
    private final String fromAddress;

    public NotificadorSmtp(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            String mailHost,
            String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost == null ? "" : mailHost.trim();
        this.fromAddress = (fromAddress == null || fromAddress.isBlank())
                ? "no-reply@ggconexiones.com"
                : fromAddress.trim();
    }

    @Override
    public void enviarContrasenaTemporal(Asesor asesor, String contrasenaTemporal) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (mailHost.isEmpty() || sender == null) {
            LOG.warn("SMTP no configurado (INMOBILIARIA_MAIL_HOST vacio). "
                    + "Se genero una contrasena temporal para {}, pero no se envio correo electronico.",
                    asesor.getCorreo());
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromAddress);
            msg.setTo(asesor.getCorreo());
            msg.setSubject("GG Conexiones - Recuperacion de contrasena");
            msg.setText("Hola " + asesor.getNombres() + ",\n\n"
                    + "Se solicito restablecer la contrasena de su cuenta en GG Conexiones.\n"
                    + "Su contrasena temporal es: " + contrasenaTemporal + "\n\n"
                    + "Por seguridad, inicie sesion y cambie su contrasena desde el menu lateral.\n\n"
                    + "Equipo GG Conexiones");
            sender.send(msg);
            LOG.info("Correo de recuperacion enviado a {}", asesor.getCorreo());
        } catch (RuntimeException e) {
            LOG.error("Error al enviar correo SMTP a {}: {}", asesor.getCorreo(), e.getMessage());
        }
    }
}
