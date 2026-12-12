package com.inmobiliaria.web.security;

import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.service.SesionAsesor;

/**
 * Sesion stateless por peticion HTTP usando ThreadLocal.
 * {@link JwtAuthFilter} establece el asesor al inicio de cada request autenticado y siempre lo
 * limpia en un bloque finally para evitar fugas entre hilos del pool de Tomcat.
 */
public class SesionWebAsesor implements SesionAsesor {

    private final ThreadLocal<Asesor> actual = new ThreadLocal<>();

    public void establecer(Asesor asesor) {
        actual.set(asesor);
    }

    public void limpiar() {
        actual.remove();
    }

    @Override
    public Asesor requerirAsesor() {
        Asesor a = actual.get();
        if (a == null || !a.estaAutenticado()) {
            throw new NegocioException("Debe iniciar sesion para realizar esta operacion.");
        }
        return a;
    }
}
