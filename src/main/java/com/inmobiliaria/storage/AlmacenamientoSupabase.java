package com.inmobiliaria.storage;

import com.inmobiliaria.excepcion.AlmacenamientoException;
import com.inmobiliaria.excepcion.NegocioException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementacion de {@link AlmacenamientoDocumentos} sobre Supabase Storage (bucket privado).
 * Usa solo java.net.http.HttpClient del JDK 17, validando extension .pdf, cabecera %PDF-,
 * tamano maximo y hash SHA-256 antes de subir al bucket.
 */
public class AlmacenamientoSupabase implements AlmacenamientoDocumentos {

    private static final Pattern SUBCARPETA_VALIDA = Pattern.compile("[A-Za-z0-9_\\-]+(/[A-Za-z0-9_\\-]+)*");
    private static final Pattern RUTA_VALIDA = Pattern.compile("[A-Za-z0-9_.\\-]+(/[A-Za-z0-9_.\\-]+)*");
    private static final Pattern NOMBRE_JSON = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");
    private static final int TAMANO_BUFFER = 8192;

    private final String baseUrl;
    private final String serviceKey;
    private final String bucket;
    private final long maxBytes;
    private final HttpClient http;

    public AlmacenamientoSupabase(String supabaseUrl, String serviceKey, String bucket, long maxBytes) {
        if (supabaseUrl == null || supabaseUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "INMOBILIARIA_SUPABASE_URL es obligatorio cuando INMOBILIARIA_STORAGE_TYPE=supabase.");
        }
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalArgumentException(
                    "INMOBILIARIA_SUPABASE_SERVICE_KEY es obligatorio cuando INMOBILIARIA_STORAGE_TYPE=supabase.");
        }
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("INMOBILIARIA_SUPABASE_BUCKET es obligatorio.");
        }
        String urlLimpia = supabaseUrl.trim();
        while (urlLimpia.endsWith("/")) {
            urlLimpia = urlLimpia.substring(0, urlLimpia.length() - 1);
        }
        this.baseUrl = urlLimpia;
        this.serviceKey = serviceKey.trim();
        this.bucket = bucket.trim();
        this.maxBytes = maxBytes;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public ArchivoAlmacenado guardar(Path origen, String subcarpeta) {
        if (origen == null || !Files.isRegularFile(origen)) {
            throw new NegocioException("El archivo indicado no existe.");
        }
        try {
            long tam = Files.size(origen);
            try (InputStream in = Files.newInputStream(origen)) {
                return guardar(in, origen.getFileName().toString(), tam, subcarpeta);
            }
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo leer el archivo " + origen, e);
        }
    }

    @Override
    public ArchivoAlmacenado guardar(InputStream contenido, String nombreOriginal, long tamanoDeclarado,
                                     String subcarpeta) {
        if (contenido == null) {
            throw new NegocioException("El archivo PDF es obligatorio.");
        }
        String nombreLimpio = limpiarNombreOriginal(nombreOriginal);
        if (!nombreLimpio.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new NegocioException("Solo se aceptan archivos con extension .pdf");
        }
        if (tamanoDeclarado == 0) {
            throw new NegocioException("El archivo PDF esta vacio.");
        }
        if (tamanoDeclarado > maxBytes) {
            throw new NegocioException("El PDF supera el tamano maximo permitido ("
                    + (maxBytes / (1024 * 1024)) + " MB).");
        }
        validarSubcarpeta(subcarpeta);

        String nombreAlmacenado = UUID.randomUUID() + ".pdf";
        String rutaRelativa = subcarpeta + "/" + nombreAlmacenado;
        Path temporal = null;
        try {
            temporal = Files.createTempFile("gg-pdf-", ".pdf");
            MessageDigest sha = MessageDigest.getInstance("SHA-256");

            byte[] cabecera = new byte[5];
            int leidosCabecera = contenido.readNBytes(cabecera, 0, 5);
            if (leidosCabecera == 0) {
                throw new NegocioException("El archivo PDF esta vacio.");
            }
            if (leidosCabecera < 5 || !"%PDF-".equals(new String(cabecera, StandardCharsets.ISO_8859_1))) {
                throw new NegocioException("El archivo no parece ser un PDF valido (cabecera incorrecta).");
            }

            long total = leidosCabecera;
            sha.update(cabecera, 0, leidosCabecera);
            try (OutputStream out = Files.newOutputStream(temporal, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                out.write(cabecera, 0, leidosCabecera);
                byte[] buf = new byte[TAMANO_BUFFER];
                int n;
                while ((n = contenido.read(buf)) != -1) {
                    total += n;
                    if (total > maxBytes) {
                        throw new NegocioException("El PDF supera el tamano maximo permitido ("
                                + (maxBytes / (1024 * 1024)) + " MB).");
                    }
                    sha.update(buf, 0, n);
                    out.write(buf, 0, n);
                }
            }

            subirASupabase(temporal, rutaRelativa);

            return new ArchivoAlmacenado(
                    rutaRelativa,
                    nombreAlmacenado,
                    nombreLimpio,
                    total,
                    HexFormat.of().formatHex(sha.digest()));
        } catch (NegocioException | AlmacenamientoException e) {
            throw e;
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo procesar o subir el PDF a Supabase Storage", e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        } finally {
            borrarSilencioso(temporal);
        }
    }

    @Override
    public InputStream abrirLectura(String rutaRelativa) {
        String ruta = validarRutaRelativa(rutaRelativa);
        HttpRequest req = requestBase(urlObjeto(ruta))
                .GET()
                .timeout(Duration.ofSeconds(60))
                .build();
        try {
            HttpResponse<InputStream> resp = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
            int status = resp.statusCode();
            if (status == 200) {
                return resp.body();
            }
            String detalle = leerYcerrar(resp.body());
            if (status == 404 || (status == 400 && detalle.toLowerCase(Locale.ROOT).contains("not_found"))) {
                throw new NegocioException("El archivo PDF no se encuentra disponible en Supabase Storage.");
            }
            throw new AlmacenamientoException(
                    "Error al descargar PDF desde Supabase Storage (HTTP " + status + "): " + detalle, null);
        } catch (NegocioException | AlmacenamientoException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AlmacenamientoException("Descarga interrumpida desde Supabase Storage", e);
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo conectar con Supabase Storage para leer el PDF", e);
        }
    }

    @Override
    public Path resolver(String rutaRelativa) {
        throw new UnsupportedOperationException(
                "AlmacenamientoSupabase no usa rutas locales en disco; utilice abrirLectura().");
    }

    @Override
    public boolean existe(String rutaRelativa) {
        String ruta = validarRutaRelativa(rutaRelativa);
        HttpRequest req = requestBase(urlObjeto(ruta))
                .method("HEAD", HttpRequest.BodyPublishers.noBody())
                .timeout(Duration.ofSeconds(15))
                .build();
        try {
            HttpResponse<Void> resp = http.send(req, HttpResponse.BodyHandlers.discarding());
            return resp.statusCode() == 200;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AlmacenamientoException("Verificacion interrumpida en Supabase Storage", e);
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo verificar existencia en Supabase Storage", e);
        }
    }

    @Override
    public void eliminar(String rutaRelativa) {
        if (rutaRelativa == null || rutaRelativa.isBlank()) {
            return;
        }
        String ruta = validarRutaRelativa(rutaRelativa);
        eliminarLista(List.of(ruta));
    }

    @Override
    public void eliminarCarpeta(String subcarpeta) {
        validarSubcarpeta(subcarpeta);
        List<String> rutas = listarObjetos(subcarpeta);
        if (!rutas.isEmpty()) {
            eliminarLista(rutas);
        }
    }

    // ------------------------------------------------------------------ llamadas HTTP a Supabase Storage

    private void subirASupabase(Path archivoTemporal, String rutaRelativa) throws IOException {
        HttpRequest req = requestBase(urlObjeto(rutaRelativa))
                .header("Content-Type", "application/pdf")
                .header("x-upsert", "false")
                .timeout(Duration.ofSeconds(90))
                .POST(HttpRequest.BodyPublishers.ofFile(archivoTemporal))
                .build();
        try {
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new AlmacenamientoException(
                        "Error al subir PDF a Supabase Storage (HTTP " + resp.statusCode() + "): " + resp.body(), null);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AlmacenamientoException("Subida interrumpida hacia Supabase Storage", e);
        }
    }

    private List<String> listarObjetos(String subcarpeta) {
        String url = baseUrl + "/storage/v1/object/list/" + codificarSegmento(bucket);
        List<String> rutas = new ArrayList<>();
        int limit = 1000;
        int offset = 0;

        while (true) {
            String body = "{\"prefix\":\"" + escaparJson(subcarpeta)
                    + "\",\"limit\":" + limit + ",\"offset\":" + offset + "}";
            HttpRequest req = requestBase(url)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            try {
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() == 404) {
                    break;
                }
                if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                    throw new AlmacenamientoException(
                            "Error listando carpeta en Supabase Storage (HTTP " + resp.statusCode() + "): " + resp.body(), null);
                }
                List<String> encontrados = extraerNombres(resp.body());
                for (String nombre : encontrados) {
                    if (!nombre.isBlank() && !nombre.equals(".emptyFolderPlaceholder")) {
                        rutas.add(subcarpeta + "/" + nombre);
                    }
                }
                if (encontrados.size() < limit) {
                    break;
                }
                offset += limit;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AlmacenamientoException("Listado interrumpido en Supabase Storage", e);
            } catch (IOException e) {
                throw new AlmacenamientoException("No se pudo listar carpeta en Supabase Storage", e);
            }
        }
        return rutas;
    }

    private void eliminarLista(List<String> rutas) {
        String url = baseUrl + "/storage/v1/object/" + codificarSegmento(bucket);
        StringBuilder json = new StringBuilder("{\"prefixes\":[");
        for (int i = 0; i < rutas.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append('"').append(escaparJson(rutas.get(i))).append('"');
        }
        json.append("]}");

        HttpRequest req = requestBase(url)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .method("DELETE", HttpRequest.BodyPublishers.ofString(json.toString(), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() == 404) {
                return;
            }
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new AlmacenamientoException(
                        "Error al eliminar objeto(s) en Supabase Storage (HTTP " + resp.statusCode() + "): " + resp.body(), null);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AlmacenamientoException("Eliminacion interrumpida en Supabase Storage", e);
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo conectar con Supabase Storage para eliminar", e);
        }
    }

    private HttpRequest.Builder requestBase(String url) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "Bearer " + serviceKey)
                .header("apikey", serviceKey);
    }

    private String urlObjeto(String rutaRelativa) {
        StringBuilder sb = new StringBuilder(baseUrl)
                .append("/storage/v1/object/")
                .append(codificarSegmento(bucket));
        for (String seg : rutaRelativa.split("/")) {
            sb.append('/').append(codificarSegmento(seg));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ validaciones y helpers

    private static void validarSubcarpeta(String subcarpeta) {
        if (subcarpeta == null || !SUBCARPETA_VALIDA.matcher(subcarpeta).matches()) {
            throw new IllegalArgumentException("Subcarpeta no valida: " + subcarpeta);
        }
    }

    private static String validarRutaRelativa(String rutaRelativa) {
        if (rutaRelativa == null || rutaRelativa.isBlank()) {
            throw new IllegalArgumentException("Ruta relativa vacia");
        }
        String limpia = rutaRelativa.trim();
        if (limpia.contains("..") || !RUTA_VALIDA.matcher(limpia).matches()) {
            throw new IllegalArgumentException("Ruta relativa no valida: " + rutaRelativa);
        }
        return limpia;
    }

    private static String limpiarNombreOriginal(String nombreOriginal) {
        if (nombreOriginal == null || nombreOriginal.isBlank()) {
            return "";
        }
        String soloNombre = nombreOriginal.replace('\\', '/');
        int idx = soloNombre.lastIndexOf('/');
        if (idx >= 0) {
            soloNombre = soloNombre.substring(idx + 1);
        }
        return soloNombre.trim();
    }

    private static String codificarSegmento(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String escaparJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static List<String> extraerNombres(String json) {
        List<String> nombres = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return nombres;
        }
        Matcher m = NOMBRE_JSON.matcher(json);
        while (m.find()) {
            nombres.add(m.group(1));
        }
        return nombres;
    }

    private static String leerYcerrar(InputStream in) {
        if (in == null) {
            return "";
        }
        try (InputStream s = in) {
            return new String(s.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ignorado) {
            return "";
        }
    }

    private static void borrarSilencioso(Path p) {
        if (p == null) {
            return;
        }
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignorado) {
            // limpieza de mejor esfuerzo
        }
    }
}
