package com.inmobiliaria.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Configuracion de la aplicacion. Orden de prioridad (de menor a mayor):
 * application.properties del classpath -> ./config/application.properties -> archivo indicado con
 * -Dinmobiliaria.config -> variables de entorno INMOBILIARIA_*.
 */
public final class AppConfig {

    private final Properties props;

    private AppConfig(Properties props) {
        this.props = props;
    }

    public static AppConfig cargar() {
        Properties p = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (in != null) {
                try (Reader r = new java.io.InputStreamReader(in, StandardCharsets.UTF_8)) {
                    p.load(r);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer application.properties", e);
        }
        superponer(p, Paths.get("config", "application.properties"));
        String externo = System.getProperty("inmobiliaria.config");
        if (externo != null && !externo.isBlank()) {
            superponer(p, Paths.get(externo));
        }
        entorno(p, "INMOBILIARIA_DB_URL", "db.url");
        entorno(p, "INMOBILIARIA_DB_USER", "db.user");
        entorno(p, "INMOBILIARIA_DB_PASSWORD", "db.password");
        entorno(p, "INMOBILIARIA_STORAGE_ROOT", "storage.root");
        return new AppConfig(p);
    }

    /** Para pruebas: configuracion construida a mano. */
    public static AppConfig de(Properties props) {
        return new AppConfig(props);
    }

    private static void superponer(Properties destino, Path archivo) {
        if (Files.isRegularFile(archivo)) {
            try (Reader r = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
                destino.load(r);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer " + archivo, e);
            }
        }
    }

    private static void entorno(Properties destino, String variable, String clave) {
        String v = System.getenv(variable);
        if (v != null && !v.isBlank()) {
            destino.setProperty(clave, v);
        }
    }

    public String dbUrl() {
        return props.getProperty("db.url", "");
    }

    public String dbUser() {
        return props.getProperty("db.user", "");
    }

    public String dbPassword() {
        return props.getProperty("db.password", "");
    }

    /** Ruta absoluta y normalizada de la carpeta raiz de PDFs. */
    public Path storageRoot() {
        return Paths.get(props.getProperty("storage.root", "./storage/documentos_pdf")).toAbsolutePath().normalize();
    }

    public long maxPdfBytes() {
        try {
            return Long.parseLong(props.getProperty("storage.max-bytes", "26214400").trim());
        } catch (NumberFormatException e) {
            return 26_214_400L;
        }
    }
}
