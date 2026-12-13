package com.inmobiliaria.web.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.service.NotificadorCorreo;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Envio de correos por HTTPS (puerto 443) mediante un Webhook (ej. Google Apps Script + Gmail).
 * Ideal para entornos como Railway Free/Trial donde el puerto SMTP 587 esta bloqueado.
 */
public class NotificadorWebhook implements NotificadorCorreo {

    private static final Logger LOG = LoggerFactory.getLogger(NotificadorWebhook.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final String webhookUrl;
    private final String webhookSecret;
    private final ObjectMapper objectMapper;
    private final HttpClient http;

    public NotificadorWebhook(String webhookUrl, String webhookSecret, ObjectMapper objectMapper) {
        this.webhookUrl = webhookUrl == null ? "" : webhookUrl.trim();
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret.trim();
        this.objectMapper = objectMapper;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                // Google Apps Script responde 302 hacia script.googleusercontent.com tras procesar doPost
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public void enviarContrasenaTemporal(Asesor asesor, String contrasenaTemporal) {
        if (webhookUrl.isEmpty() || webhookSecret.isEmpty()) {
            LOG.warn("Webhook de correo incompleto (INMOBILIARIA_MAIL_WEBHOOK_URL o "
                    + "INMOBILIARIA_MAIL_WEBHOOK_SECRET vacio). No se envio correo a {}.",
                    asesor.getCorreo());
            return;
        }
        if (!webhookUrl.startsWith("https://") && !webhookUrl.startsWith("http://")) {
            LOG.error("INMOBILIARIA_MAIL_WEBHOOK_URL invalida: debe iniciar con https://");
            return;
        }

        String nombre = asesor.getNombres() == null || asesor.getNombres().isBlank()
                ? "Asesor"
                : asesor.getNombres().trim();
        String asunto = "GG Conexiones - Recuperacion de contrasena";
        String textoPlano = "Hola " + nombre + ",\n\n"
                + "Se solicito restablecer la contrasena de su cuenta en GG Conexiones.\n"
                + "Su contrasena temporal es: " + contrasenaTemporal + "\n\n"
                + "Por seguridad, inicie sesion y cambie su contrasena desde el menu lateral.\n\n"
                + "Equipo GG Conexiones";
        String html = construirHtml(nombre, contrasenaTemporal);

        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("secret", webhookSecret);
        payload.put("to", asesor.getCorreo());
        payload.put("subject", asunto);
        payload.put("body", textoPlano);
        payload.put("htmlBody", html);

        try {
            String json = objectMapper.writeValueAsString(payload);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(25))
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = resp.statusCode();
            String respBody = resp.body() == null ? "" : resp.body().trim();

            if (status < 200 || status >= 300) {
                LOG.error("Webhook de correo respondio HTTP {} al enviar a {}: {}",
                        status, asesor.getCorreo(), truncar(respBody));
                return;
            }

            if (respBody.startsWith("<")) {
                LOG.error("El webhook devolvio HTML en lugar de JSON al enviar a {}. "
                        + "Verifique que el Google Apps Script este publicado con acceso 'Cualquier persona' (Anyone).",
                        asesor.getCorreo());
                return;
            }

            if (!respBody.isEmpty()) {
                Map<String, Object> resultado = objectMapper.readValue(respBody, MAP_TYPE);
                Object ok = resultado.get("ok");
                if (Boolean.FALSE.equals(ok)) {
                    LOG.error("Webhook de correo rechazo el envio a {}: {}",
                            asesor.getCorreo(), resultado.get("error"));
                    return;
                }
            }

            LOG.info("Correo de recuperacion enviado por webhook HTTPS a {}", asesor.getCorreo());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.error("Envio por webhook interrumpido para {}", asesor.getCorreo());
        } catch (IOException | RuntimeException e) {
            LOG.error("Error al enviar correo por webhook HTTPS a {}: {}", asesor.getCorreo(), e.getMessage());
        }
    }

    private static String construirHtml(String nombre, String contrasenaTemporal) {
        String nombreEsc = escaparHtml(nombre);
        String claveEsc = escaparHtml(contrasenaTemporal);
        return "<div style=\"font-family:Inter,Arial,sans-serif;background:#F5F6F8;padding:24px;\">"
                + "<div style=\"max-width:520px;margin:0 auto;background:#FFFFFF;border:1px solid #DCE1EA;"
                + "border-radius:12px;overflow:hidden;\">"
                + "<div style=\"background:#141E36;padding:20px 24px;border-bottom:4px solid #F59600;\">"
                + "<h2 style=\"margin:0;color:#FFFFFF;font-size:18px;\">GG Conexiones</h2>"
                + "<p style=\"margin:4px 0 0;color:#CBD5E1;font-size:12px;\">Gestion Inmobiliaria y Control Documental</p>"
                + "</div>"
                + "<div style=\"padding:24px;color:#141E36;font-size:14px;line-height:1.6;\">"
                + "<p style=\"margin-top:0;\">Hola <strong>" + nombreEsc + "</strong>,</p>"
                + "<p>Se solicito restablecer la contrasena de su cuenta de asesor. "
                + "Utilice la siguiente contrasena temporal para ingresar:</p>"
                + "<div style=\"margin:18px 0;padding:14px 18px;background:#FFF5E6;border:1px solid #F59600;"
                + "border-radius:8px;text-align:center;font-family:monospace;font-size:20px;font-weight:700;"
                + "letter-spacing:2px;color:#0B2265;\">" + claveEsc + "</div>"
                + "<p style=\"color:#5C6475;font-size:13px;\">Por seguridad, inicie sesion y cambie su contrasena "
                + "desde la opcion <strong>Cambiar contrasena</strong> en el menu lateral.</p>"
                + "<p style=\"margin-bottom:0;color:#5C6475;font-size:12px;\">Si usted no realizo esta solicitud, "
                + "comuniquese con el administrador del sistema.</p>"
                + "</div></div></div>";
    }

    private static String escaparHtml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static String truncar(String s) {
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
