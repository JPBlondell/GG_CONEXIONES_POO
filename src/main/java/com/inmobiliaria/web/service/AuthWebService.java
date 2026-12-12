package com.inmobiliaria.web.service;

import com.inmobiliaria.dao.AsesorDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.seguridad.PasswordHasher;
import com.inmobiliaria.service.NotificadorCorreo;
import com.inmobiliaria.service.Validaciones;
import com.inmobiliaria.web.dto.WebDtos;
import com.inmobiliaria.web.security.JwtService;
import com.inmobiliaria.web.security.SesionWebAsesor;
import java.util.Optional;

/**
 * Autenticacion stateless para la capa web.
 * Nunca guarda sesion en campos de instancia; emite y valida tokens JWT HS256.
 */
public class AuthWebService {

    private final AsesorDao asesorDao;
    private final NotificadorCorreo notificador;
    private final Transaccion tx;
    private final JwtService jwtService;
    private final SesionWebAsesor sesion;

    public AuthWebService(
            AsesorDao asesorDao,
            NotificadorCorreo notificador,
            Transaccion tx,
            JwtService jwtService,
            SesionWebAsesor sesion) {
        this.asesorDao = asesorDao;
        this.notificador = notificador;
        this.tx = tx;
        this.jwtService = jwtService;
        this.sesion = sesion;
    }

    public WebDtos.AuthResponse registrar(WebDtos.RegistroAsesorRequest req) {
        if (req == null) {
            throw new NegocioException("Los datos del asesor son obligatorios.");
        }
        Asesor a = new Asesor();
        a.setNombres(Validaciones.requerido(req.nombres(), "nombres", 100));
        a.setApellidos(Validaciones.requerido(req.apellidos(), "apellidos", 100));
        a.setCorreo(Validaciones.correo(req.correo()));
        a.setNroTelefono(Validaciones.telefono(req.telefono()));
        Validaciones.contrasena(req.contrasena());
        if (asesorDao.buscarPorCorreo(a.getCorreo()).isPresent()) {
            throw new NegocioException("Ya existe un asesor con ese correo.");
        }
        a.setContrasena(PasswordHasher.hash(req.contrasena()));
        Asesor guardado = tx.ejecutar(() -> asesorDao.insertar(a));
        String token = jwtService.generarToken(guardado);
        return new WebDtos.AuthResponse(token, WebDtos.from(guardado));
    }

    public WebDtos.AuthResponse login(WebDtos.LoginRequest req) {
        if (req == null) {
            throw new NegocioException("Debe indicar correo y contrasena.");
        }
        String correo = req.correo() == null ? "" : req.correo().trim().toLowerCase();
        Optional<Asesor> encontrado = asesorDao.buscarPorCorreo(correo);
        if (encontrado.isEmpty() || !encontrado.get().login(correo, req.contrasena())) {
            throw new NegocioException("Correo o contrasena incorrectos.");
        }
        Asesor a = encontrado.get();
        String token = jwtService.generarToken(a);
        return new WebDtos.AuthResponse(token, WebDtos.from(a));
    }

    public WebDtos.AsesorDto obtenerPerfilActual() {
        return WebDtos.from(sesion.requerirAsesor());
    }

    public void cambiarContrasena(WebDtos.CambiarContrasenaRequest req) {
        if (req == null) {
            throw new NegocioException("Debe indicar la contrasena actual y la nueva.");
        }
        Asesor a = sesion.requerirAsesor();
        Validaciones.contrasena(req.contrasenaNueva());
        String hashAnterior = a.getContrasena();
        if (!a.cambiarContrasena(req.contrasenaActual(), req.contrasenaNueva())) {
            throw new NegocioException("La contrasena actual es incorrecta.");
        }
        try {
            tx.ejecutarSinResultado(() -> asesorDao.actualizarContrasena(a.getIdAsesor(), a.getContrasena()));
        } catch (RuntimeException e) {
            a.setContrasena(hashAnterior);
            throw e;
        }
    }

    /**
     * Genera y envia una contrasena temporal solo si el correo existe.
     * Nunca revela si la cuenta existe ni expone la clave temporal por HTTP.
     */
    public void recuperarContrasena(String correo) {
        String c = Validaciones.correo(correo);
        Optional<Asesor> encontrado = asesorDao.buscarPorCorreo(c);
        if (encontrado.isEmpty()) {
            return;
        }
        Asesor a = encontrado.get();
        String temporal = a.reestablecerContrasenia(c);
        tx.ejecutarSinResultado(() -> asesorDao.actualizarContrasena(a.getIdAsesor(), a.getContrasena()));
        notificador.enviarContrasenaTemporal(a, temporal);
    }
}
