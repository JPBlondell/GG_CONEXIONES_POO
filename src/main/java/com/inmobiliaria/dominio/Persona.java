package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Superclase de los propietarios (natural o juridica).
 * Igualdad por idPersona: agregue una persona a un Set solo despues de persistirla (cuando ya tiene id).
 */
public abstract class Persona {

    private String idPersona = "";
    private String docIdentidad = "";
    private String nroTelefono = "";
    private Set<Propiedad> inmueblesAsociados = new HashSet<>();

    public Persona() {
    }

    /** "NATURAL" o "JURIDICA" (discriminador usado en la base de datos). */
    public abstract String getTipoPersona();

    /** Nombre para mostrar en listados. */
    public abstract String getNombreCompleto();

    public boolean verificarDocumentosCompletos() {
        return !docIdentidad.isBlank();
    }

    /** Muestra por consola el catalogo de inmuebles de este propietario. */
    public void verCatalogo() {
        System.out.println("Catalogo de " + getNombreCompleto() + " (" + inmueblesAsociados.size() + " inmuebles)");
        if (inmueblesAsociados.isEmpty()) {
            System.out.println("  (sin inmuebles asociados)");
            return;
        }
        for (Propiedad p : inmueblesAsociados) {
            System.out.println("  - " + p.resumen());
        }
    }

    /** Copia de solo lectura de los inmuebles asociados. */
    public Set<Propiedad> consultarInmueblesAsociados() {
        return Collections.unmodifiableSet(new HashSet<>(inmueblesAsociados));
    }

    public boolean tieneInmuebles() {
        return !inmueblesAsociados.isEmpty();
    }

    public void agregarInmueble(Propiedad propiedad) {
        if (propiedad != null) {
            inmueblesAsociados.add(propiedad);
        }
    }

    public boolean quitarInmueble(Propiedad propiedad) {
        return inmueblesAsociados.remove(propiedad);
    }

    public String getIdPersona() {
        return idPersona;
    }

    public void setIdPersona(String idPersona) {
        this.idPersona = Texto.limpio(idPersona);
    }

    public String getDocIdentidad() {
        return docIdentidad;
    }

    public void setDocIdentidad(String docIdentidad) {
        this.docIdentidad = Texto.limpio(docIdentidad);
    }

    public String getNroTelefono() {
        return nroTelefono;
    }

    public void setNroTelefono(String nroTelefono) {
        this.nroTelefono = Texto.limpio(nroTelefono);
    }

    /** Coleccion viva (la usan los cargadores y el Asesor para mantener la relacion). */
    public Set<Propiedad> getInmueblesAsociados() {
        return inmueblesAsociados;
    }

    public void setInmueblesAsociados(Set<Propiedad> inmueblesAsociados) {
        this.inmueblesAsociados = (inmueblesAsociados != null) ? inmueblesAsociados : new HashSet<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Persona otra)) {
            return false;
        }
        return !idPersona.isEmpty() && idPersona.equals(otra.idPersona);
    }

    @Override
    public int hashCode() {
        return idPersona.isEmpty() ? System.identityHashCode(this) : idPersona.hashCode();
    }
}
