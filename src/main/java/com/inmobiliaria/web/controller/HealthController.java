package com.inmobiliaria.web.controller;

import com.inmobiliaria.dao.jdbc.ConexionJdbc;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Verificacion del estado del servidor y conexion a la base de datos. */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final ConexionJdbc db;

    public HealthController(ConexionJdbc db) {
        this.db = db;
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> estado() {
        try {
            db.probarConexion();
            return ResponseEntity.ok(Map.of("estado", "OK", "baseDatos", "CONECTADA"));
        } catch (RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("estado", "DEGRADADO", "baseDatos", "DESCONECTADA"));
        }
    }
}
