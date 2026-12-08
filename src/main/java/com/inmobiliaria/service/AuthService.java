package com.inmobiliaria.service;

import com.inmobiliaria.dao.AsesorDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.seguridad.PasswordHasher;
import java.util.Optional;

/** Registro, login, recuperacion de contrasena y estado de sesion del asesor (Frag. Sec. Login). */
public class AuthService implements SesionAsesor {

    private final AsesorDao asesorDao;
    private final ContextoAsesor contexto;
    private final NotificadorCorreo notificador;
    private final Transaccion tx;
    private Asesor actual;

    public AuthService(AsesorDao asesorDao, ContextoAsesor contexto, NotificadorCorreo notificador, Transaccion tx) {
        this.asesorDao = asesorDao;
        this.contexto = contexto;
        this.notificador = notificador;
        this.tx = tx;
    }

    public Asesor registrarAsesor(String nombres, String apellidos, String correo, String contrasena,
                                  String telefono) {
        Asesor a = new Asesor();
        a.setNombres(Validaciones.requerido(nombres, "nombres", 100));
        a.setApellidos(Validaciones.requerido(apellidos, "apellidos", 100));
        a.setCorreo(Validaciones.correo(correo));
        a.setNroTelefono(Validaciones.telefono(telefono));
        Validaciones.contrasena(contrasena);
        if (asesorDao.buscarPorCorreo(a.getCorreo()).isPresent()) {
            throw new NegocioException("Ya existe un asesor con ese correo.");
        }
        a.setContrasena(PasswordHasher.hash(contrasena));
        return tx.ejecutar(() -> asesorDao.insertar(a));
    }

    /** Inicia sesion y carga en memoria las propiedades y propietarios del asesor. */
    public Asesor login(String correo, String contrasena) {
        Optional<Asesor> encontrado = asesorDao.buscarPorCorreo(correo == null ? "" : correo.trim().toLowerCase());
        // mismo mensaje si el correo no existe o la clave falla (no revela cuentas existentes)
        if (encontrado.isEmpty() || !encontrado.get().login(correo, contrasena)) {
            throw new NegocioException("Correo o contrasena incorrectos.");
        }
        Asesor a = encontrado.get();
        contexto.cargar(a);
        if (actual != null) {
            actual.logout();
        }
        actual = a;
        return a;
    }

    public void logout() {
        if (actual != null) {
            actual.logout();
            actual = null;
        }
    }

    public boolean estaAutenticado() {
        return actual != null && actual.estaAutenticado();
    }

    @Override
    public Asesor requerirAsesor() {
        if (!estaAutenticado()) {
            throw new NegocioException("Debe iniciar sesion para realizar esta operacion.");
        }
        return actual;
    }

    /** Recarga desde MySQL las colecciones del asesor (util si otro proceso modifico datos). */
    public void recargarContexto() {
        contexto.cargar(requerirAsesor());
    }

    /** Genera una contrasena temporal, la guarda (hash) y la envia por el notificador. */
    public void reestablecerContrasenia(String correo) {
        String c = Validaciones.correo(correo);
        Asesor a = asesorDao.buscarPorCorreo(c)
                .orElseThrow(() -> new NegocioException("No existe un asesor con ese correo."));
        String temporal = a.reestablecerContrasenia(c);
        tx.ejecutarSinResultado(() -> asesorDao.actualizarContrasena(a.getIdAsesor(), a.getContrasena()));
        if (actual != null && actual.equals(a)) {
            logout();
        }
        notificador.enviarContrasenaTemporal(a, temporal);
    }

    public void cambiarContrasena(String contrasenaActual, String nueva) {
        Asesor a = requerirAsesor();
        Validaciones.contrasena(nueva);
        String hashAnterior = a.getContrasena();
        if (!a.cambiarContrasena(contrasenaActual, nueva)) {
            throw new NegocioException("La contrasena actual es incorrecta.");
        }
        try {
            tx.ejecutarSinResultado(() -> asesorDao.actualizarContrasena(a.getIdAsesor(), a.getContrasena()));
        } catch (RuntimeException e) {
            a.setContrasena(hashAnterior); // la base no cambio: mantener la memoria coherente
            throw e;
        }
    }
}
