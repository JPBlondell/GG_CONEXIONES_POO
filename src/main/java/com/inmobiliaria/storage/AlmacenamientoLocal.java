package com.inmobiliaria.storage;

import com.inmobiliaria.excepcion.AlmacenamientoException;
import com.inmobiliaria.excepcion.NegocioException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Guarda los PDFs en una carpeta local o volumen persistente. Cambiar la raiz es solo configuracion. */
public class AlmacenamientoLocal implements AlmacenamientoDocumentos {

    private static final Pattern SUBCARPETA_VALIDA = Pattern.compile("[A-Za-z0-9_\\-]+(/[A-Za-z0-9_\\-]+)*");
    private static final int TAMANO_BUFFER = 8192;

    private final Path raiz;
    private final long maxBytes;

    public AlmacenamientoLocal(Path raiz, long maxBytes) {
        this.raiz = raiz.toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        try {
            Files.createDirectories(this.raiz);
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo crear la carpeta de documentos: " + this.raiz, e);
        }
    }

    @Override
    public ArchivoAlmacenado guardar(Path origen, String subcarpeta) {
        validarOrigen(origen);
        Path carpeta = validarYResolverSubcarpeta(subcarpeta);
        String nombre = UUID.randomUUID() + ".pdf";
        Path destino = carpeta.resolve(nombre);
        try {
            Files.createDirectories(carpeta);
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            long bytes;
            try (InputStream in = new DigestInputStream(Files.newInputStream(origen), sha);
                 OutputStream out = Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW)) {
                bytes = in.transferTo(out);
            }
            return new ArchivoAlmacenado(subcarpeta + "/" + nombre, nombre,
                    origen.getFileName().toString(), bytes, HexFormat.of().formatHex(sha.digest()));
        } catch (IOException e) {
            borrarSilencioso(destino);
            throw new AlmacenamientoException("No se pudo guardar el PDF", e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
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
        Path carpeta = validarYResolverSubcarpeta(subcarpeta);
        String nombre = UUID.randomUUID() + ".pdf";
        Path destino = carpeta.resolve(nombre);
        try {
            Files.createDirectories(carpeta);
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
            try (OutputStream out = Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW)) {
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
            return new ArchivoAlmacenado(subcarpeta + "/" + nombre, nombre,
                    nombreLimpio, total, HexFormat.of().formatHex(sha.digest()));
        } catch (NegocioException e) {
            borrarSilencioso(destino);
            throw e;
        } catch (IOException e) {
            borrarSilencioso(destino);
            throw new AlmacenamientoException("No se pudo guardar el PDF", e);
        } catch (NoSuchAlgorithmException e) {
            borrarSilencioso(destino);
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    @Override
    public InputStream abrirLectura(String rutaRelativa) {
        Path p = resolver(rutaRelativa);
        if (!Files.isRegularFile(p)) {
            throw new NegocioException("El archivo PDF no se encuentra disponible en el servidor.");
        }
        try {
            return Files.newInputStream(p, StandardOpenOption.READ);
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo leer el archivo " + rutaRelativa, e);
        }
    }

    @Override
    public Path resolver(String rutaRelativa) {
        if (rutaRelativa == null || rutaRelativa.isBlank()) {
            throw new IllegalArgumentException("Ruta relativa vacia");
        }
        Path p = raiz.resolve(rutaRelativa).normalize();
        if (!p.startsWith(raiz)) {
            throw new IllegalArgumentException("Ruta fuera de la carpeta de documentos");
        }
        return p;
    }

    @Override
    public boolean existe(String rutaRelativa) {
        return Files.isRegularFile(resolver(rutaRelativa));
    }

    @Override
    public void eliminar(String rutaRelativa) {
        try {
            Files.deleteIfExists(resolver(rutaRelativa));
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo borrar " + rutaRelativa, e);
        }
    }

    @Override
    public void eliminarCarpeta(String subcarpeta) {
        if (subcarpeta == null || !SUBCARPETA_VALIDA.matcher(subcarpeta).matches()) {
            throw new IllegalArgumentException("Subcarpeta no valida: " + subcarpeta);
        }
        Path carpeta = resolver(subcarpeta);
        if (!Files.isDirectory(carpeta)) {
            return;
        }
        try (Stream<Path> recorrido = Files.walk(carpeta)) {
            recorrido.sorted(Comparator.reverseOrder()).forEach(AlmacenamientoLocal::borrarSilencioso);
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo borrar la carpeta " + subcarpeta, e);
        }
    }

    private Path validarYResolverSubcarpeta(String subcarpeta) {
        if (subcarpeta == null || !SUBCARPETA_VALIDA.matcher(subcarpeta).matches()) {
            throw new IllegalArgumentException("Subcarpeta no valida: " + subcarpeta);
        }
        Path carpeta = raiz.resolve(subcarpeta).normalize();
        if (!carpeta.startsWith(raiz)) {
            throw new IllegalArgumentException("Subcarpeta fuera de la raiz: " + subcarpeta);
        }
        return carpeta;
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

    private void validarOrigen(Path origen) {
        if (origen == null || !Files.isRegularFile(origen)) {
            throw new NegocioException("El archivo indicado no existe.");
        }
        String nombre = origen.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!nombre.endsWith(".pdf")) {
            throw new NegocioException("Solo se aceptan archivos con extension .pdf");
        }
        try {
            long tam = Files.size(origen);
            if (tam == 0) {
                throw new NegocioException("El archivo PDF esta vacio.");
            }
            if (tam > maxBytes) {
                throw new NegocioException("El PDF supera el tamano maximo permitido ("
                        + (maxBytes / (1024 * 1024)) + " MB).");
            }
            byte[] cabecera = new byte[5];
            try (InputStream in = Files.newInputStream(origen)) {
                int leidos = in.readNBytes(cabecera, 0, 5);
                if (leidos < 5 || !"%PDF-".equals(new String(cabecera, StandardCharsets.ISO_8859_1))) {
                    throw new NegocioException("El archivo no parece ser un PDF valido (cabecera incorrecta).");
                }
            }
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo leer el archivo " + origen, e);
        }
    }

    private static void borrarSilencioso(Path p) {
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignorado) {
            // limpieza de mejor esfuerzo
        }
    }
}
