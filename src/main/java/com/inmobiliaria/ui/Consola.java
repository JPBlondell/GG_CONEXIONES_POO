package com.inmobiliaria.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/** Entrada/salida por consola con lecturas validadas. Sin logica de negocio. */
class Consola {

    private final BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    private final PrintStream out = System.out;

    void titulo(String texto) {
        out.println();
        out.println("=== " + texto + " ===");
    }

    void linea(String texto) {
        out.println(texto);
    }

    void ok(String texto) {
        out.println("[OK] " + texto);
    }

    void error(String texto) {
        out.println("[ERROR] " + texto);
    }

    /** Devuelve null si se cierra la entrada (Ctrl+D). */
    String leer(String pregunta) {
        out.print(pregunta + ": ");
        out.flush();
        try {
            String l = in.readLine();
            if (l == null) {
                throw new EntradaCerradaException();
            }
            return l.trim();
        } catch (IOException e) {
            throw new EntradaCerradaException();
        }
    }

    /** Lee una contrasena sin mostrarla si hay consola interactiva. */
    String leerClave(String pregunta) {
        java.io.Console c = System.console();
        if (c != null) {
            char[] ch = c.readPassword("%s: ", pregunta);
            if (ch == null) {
                throw new EntradaCerradaException();
            }
            return new String(ch);
        }
        return leer(pregunta);
    }

    int leerEntero(String pregunta, int min, int max) {
        while (true) {
            String t = leer(pregunta);
            try {
                int v = Integer.parseInt(t);
                if (v >= min && v <= max) {
                    return v;
                }
            } catch (NumberFormatException ignorado) {
                // se vuelve a pedir
            }
            error("Ingrese un numero entre " + min + " y " + max + ".");
        }
    }

    boolean confirmar(String pregunta) {
        while (true) {
            String t = leer(pregunta + " (s/n)").toLowerCase();
            if (t.equals("s") || t.equals("si") || t.equals("sí")) {
                return true;
            }
            if (t.equals("n") || t.equals("no")) {
                return false;
            }
        }
    }

    /** Muestra opciones numeradas y devuelve la posicion elegida (0-based). */
    int elegir(String pregunta, List<String> opciones) {
        for (int i = 0; i < opciones.size(); i++) {
            out.println("  " + (i + 1) + ") " + opciones.get(i));
        }
        return leerEntero(pregunta, 1, opciones.size()) - 1;
    }

    /** Lee una ruta de archivo (acepta comillas, p. ej. al arrastrar un archivo a la terminal). Vacio = omitir. */
    Path leerRuta(String pregunta) {
        String t = leer(pregunta + " (Enter para omitir)");
        if (t.isEmpty()) {
            return null;
        }
        if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
            t = t.substring(1, t.length() - 1);
        }
        return Paths.get(t);
    }

    static class EntradaCerradaException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
