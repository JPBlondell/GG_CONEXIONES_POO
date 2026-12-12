package com.inmobiliaria.dominio;

import com.inmobiliaria.seguridad.PasswordHasher;
import com.inmobiliaria.util.Texto;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Asesor inmobiliario. Mantiene en memoria las propiedades que gestiona y los propietarios
 * relacionados con ellas. {@code contrasena} guarda el HASH (nunca texto plano).
 * Los metodos de gestion exigen una sesion iniciada ("Verificar datos del asesor" del UML).
 */
public class Asesor {

    private String idAsesor = "";
    private String nombres = "";
    private String apellidos = "";
    private String contrasena = "";
    private String nroTelefono = "";
    private String correo = "";
    private Set<Propiedad> propiedades = new HashSet<>();
    private Set<Persona> propietarios = new HashSet<>();
    private boolean sesionActiva = false;

    public Asesor() {
    }

    // ---------------------------------------------------------------- autenticacion

    /** Inicia sesion si el correo y la contrasena coinciden con los del asesor. */
    public boolean login(String correo, String contrasenaPlano) {
        boolean ok = this.correo.equalsIgnoreCase(Texto.limpio(correo))
                && PasswordHasher.verificar(contrasenaPlano, contrasena);
        sesionActiva = ok;
        return ok;
    }

    public void logout() {
        sesionActiva = false;
    }

    /** Habilita la sesion tras autenticar un token JWT en una peticion web stateless. */
    public void activarSesion() {
        this.sesionActiva = true;
    }

    public boolean estaAutenticado() {
        return sesionActiva;
    }

    /**
     * Genera una contrasena temporal si el correo corresponde a este asesor y la deja como
     * contrasena actual (cerrando la sesion). Devuelve la temporal en texto plano para notificarla.
     */
    public String reestablecerContrasenia(String correo) {
        if (!this.correo.equalsIgnoreCase(Texto.limpio(correo))) {
            throw new IllegalArgumentException("El correo no corresponde a este asesor");
        }
        String temporal = PasswordHasher.generarTemporal();
        this.contrasena = PasswordHasher.hash(temporal);
        this.sesionActiva = false;
        return temporal;
    }

    /** Cambia la contrasena si la actual es correcta. */
    public boolean cambiarContrasena(String actual, String nueva) {
        exigirSesion();
        if (!PasswordHasher.verificar(actual, contrasena) || Texto.esVacio(nueva)) {
            return false;
        }
        this.contrasena = PasswordHasher.hash(nueva);
        return true;
    }

    // ---------------------------------------------------------------- propiedades

    /** Registra en memoria una propiedad ya persistida (con id) como gestionada por este asesor. */
    public void agregarPropiedad(Propiedad prop) {
        exigirSesion();
        if (prop == null || prop.getIdPropiedad().isBlank()) {
            throw new IllegalArgumentException("La propiedad debe estar registrada (con id) antes de agregarla");
        }
        propiedades.add(prop);
    }

    /** Quita la propiedad de la memoria, incluidos los vinculos con sus propietarios. */
    public void eliminarPropiedad(Propiedad prop) {
        exigirSesion();
        if (prop == null) {
            return;
        }
        propiedades.remove(prop);
        for (Persona p : propietarios) {
            p.quitarInmueble(prop);
        }
    }

    public Optional<Propiedad> buscarPropiedadPorId(String idPropiedad) {
        return propiedades.stream().filter(p -> p.getIdPropiedad().equals(Texto.limpio(idPropiedad))).findFirst();
    }

    // ---------------------------------------------------------------- propietarios

    /**
     * Crea el propietario vacio del tipo indicado ("Natural" o "Juridica", sin importar tildes ni
     * mayusculas). Todavia no esta persistido: use {@link #agregarPropietario} cuando ya tenga id.
     */
    public Persona registrarPropietario(String tipoPersona) {
        exigirSesion();
        switch (Texto.clave(tipoPersona)) {
            case PersonaNatural.TIPO:
                return new PersonaNatural();
            case PersonaJuridica.TIPO:
                return new PersonaJuridica();
            default:
                throw new IllegalArgumentException("Tipo de persona no soportado: " + tipoPersona
                        + " (use Natural o Juridica)");
        }
    }

    /** Agrega a memoria un propietario ya persistido. */
    public void agregarPropietario(Persona persona) {
        exigirSesion();
        if (persona == null || persona.getIdPersona().isBlank()) {
            throw new IllegalArgumentException("El propietario debe estar registrado (con id)");
        }
        propietarios.add(persona);
    }

    public Optional<Persona> buscarPropietarioPorId(String idPersona) {
        return propietarios.stream().filter(p -> p.getIdPersona().equals(Texto.limpio(idPersona))).findFirst();
    }

    /** Vincula en memoria propietario y propiedad (ambos ya persistidos). */
    public void asociarPropietarioAPropiedad(Persona propietario, Propiedad propiedad) {
        exigirSesion();
        if (propietario == null || propiedad == null) {
            throw new IllegalArgumentException("Propietario y propiedad son obligatorios");
        }
        propietarios.add(propietario);
        propiedades.add(propiedad);
        propietario.agregarInmueble(propiedad);
    }

    /** Deshace en memoria el vinculo propietario-propiedad. */
    public void desasociarPropietarioDePropiedad(Persona propietario, Propiedad propiedad) {
        exigirSesion();
        if (propietario != null && propiedad != null) {
            propietario.quitarInmueble(propiedad);
        }
    }

    /** Quita un propietario de la memoria; no se permite si aun tiene inmuebles asociados. */
    public void eliminarPropietario(Persona per) {
        exigirSesion();
        if (per == null) {
            return;
        }
        if (per.tieneInmuebles()) {
            throw new IllegalStateException("El propietario tiene inmuebles asociados; desasocielos antes de eliminarlo");
        }
        propietarios.remove(per);
    }

    // ---------------------------------------------------------------- expediente

    /**
     * Expediente completo = documentos obligatorios de la propiedad vigentes + al menos un
     * propietario asociado y todos sus propietarios con documentos completos.
     */
    public boolean validarExpedienteCompleto(Propiedad propiedad) {
        exigirSesion();
        if (propiedad == null || !propiedad.verificarDocumentosCompletos()) {
            return false;
        }
        boolean hayPropietario = false;
        for (Persona p : propietarios) {
            if (p.getInmueblesAsociados().contains(propiedad)) {
                if (!p.verificarDocumentosCompletos()) {
                    return false;
                }
                hayPropietario = true;
            }
        }
        return hayPropietario;
    }

    private void exigirSesion() {
        if (!sesionActiva) {
            throw new IllegalStateException("El asesor debe iniciar sesion para realizar esta operacion");
        }
    }

    // ---------------------------------------------------------------- getters / setters

    public String getIdAsesor() {
        return idAsesor;
    }

    public void setIdAsesor(String idAsesor) {
        this.idAsesor = Texto.limpio(idAsesor);
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = Texto.limpio(nombres);
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = Texto.limpio(apellidos);
    }

    /** Devuelve el HASH almacenado de la contrasena. */
    public String getContrasena() {
        return contrasena;
    }

    /** Recibe el HASH de la contrasena (use PasswordHasher.hash antes de asignarla). */
    public void setContrasena(String contrasena) {
        this.contrasena = Texto.limpio(contrasena);
    }

    public String getNroTelefono() {
        return nroTelefono;
    }

    public void setNroTelefono(String nroTelefono) {
        this.nroTelefono = Texto.limpio(nroTelefono);
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = Texto.limpio(correo);
    }

    public Set<Propiedad> getPropiedades() {
        return propiedades;
    }

    public void setPropiedades(Set<Propiedad> propiedades) {
        this.propiedades = (propiedades != null) ? propiedades : new HashSet<>();
    }

    public Set<Persona> getPropietarios() {
        return propietarios;
    }

    public void setPropietarios(Set<Persona> propietarios) {
        this.propietarios = (propietarios != null) ? propietarios : new HashSet<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Asesor otro)) {
            return false;
        }
        return !idAsesor.isEmpty() && idAsesor.equals(otro.idAsesor);
    }

    @Override
    public int hashCode() {
        return idAsesor.isEmpty() ? System.identityHashCode(this) : idAsesor.hashCode();
    }
}
