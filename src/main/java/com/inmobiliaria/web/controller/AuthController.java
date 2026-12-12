package com.inmobiliaria.web.controller;

import com.inmobiliaria.web.dto.WebDtos;
import com.inmobiliaria.web.service.AuthWebService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints REST de autenticacion stateless (JWT HS256) y gestion de cuenta del asesor. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String MSG_RECUPERACION_NEUTRA =
            "Si el correo esta registrado, recibira instrucciones para restablecer su contrasena.";

    private final AuthWebService authWebService;

    public AuthController(AuthWebService authWebService) {
        this.authWebService = authWebService;
    }

    @PostMapping("/registro")
    public ResponseEntity<WebDtos.AuthResponse> registrar(@RequestBody WebDtos.RegistroAsesorRequest request) {
        WebDtos.AuthResponse respuesta = authWebService.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @PostMapping("/login")
    public ResponseEntity<WebDtos.AuthResponse> login(@RequestBody WebDtos.LoginRequest request) {
        return ResponseEntity.ok(authWebService.login(request));
    }

    @PostMapping("/recuperar-contrasena")
    public ResponseEntity<WebDtos.MensajeResponse> recuperarContrasena(
            @RequestBody WebDtos.RecuperarContrasenaRequest request) {
        authWebService.recuperarContrasena(request == null ? null : request.correo());
        return ResponseEntity.ok(new WebDtos.MensajeResponse(MSG_RECUPERACION_NEUTRA));
    }

    @GetMapping("/me")
    public ResponseEntity<WebDtos.AsesorDto> perfilActual() {
        return ResponseEntity.ok(authWebService.obtenerPerfilActual());
    }

    @RequestMapping(value = "/cambiar-contrasena", method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<WebDtos.MensajeResponse> cambiarContrasena(
            @RequestBody WebDtos.CambiarContrasenaRequest request) {
        authWebService.cambiarContrasena(request);
        return ResponseEntity.ok(new WebDtos.MensajeResponse("Contrasena actualizada correctamente."));
    }
}
