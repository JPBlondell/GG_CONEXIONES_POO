package com.inmobiliaria.web.controller;

import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.ItemExpediente;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.web.dto.WebDtos;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Indicadores ejecutivos (KPIs) y propiedades recientes del asesor autenticado. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private static final int MAX_RECIENTES = 10;

    private final PropiedadService propiedadService;
    private final PropietarioService propietarioService;
    private final ExpedienteService expedienteService;

    public DashboardController(
            PropiedadService propiedadService,
            PropietarioService propietarioService,
            ExpedienteService expedienteService) {
        this.propiedadService = propiedadService;
        this.propietarioService = propietarioService;
        this.expedienteService = expedienteService;
    }

    @GetMapping
    public ResponseEntity<WebDtos.DashboardDto> resumen() {
        List<Propiedad> propiedades = propiedadService.listarMisPropiedades();
        List<Persona> propietarios = propietarioService.listarMisPropietarios();

        int totalPropiedades = propiedades.size();
        int expedientesCompletos = (int) propiedades.stream()
                .filter(p -> Propiedad.EXPEDIENTE_COMPLETO.equals(p.getEstadoExpediente()))
                .count();
        int expedientesPendientes = totalPropiedades - expedientesCompletos;
        int totalPropietarios = propietarios.size();

        Set<String> docsPorAuditarUnicos = new HashSet<>();
        for (Propiedad p : propiedades) {
            for (ItemExpediente item : expedienteService.documentosPorAuditar(p.getIdPropiedad())) {
                docsPorAuditarUnicos.add(item.ambito() + ":" + item.idEntidad() + ":" + item.clave());
            }
        }

        List<WebDtos.PropiedadResumenDto> recientes = propiedades.stream()
                .sorted(Comparator.comparingLong((Propiedad p) -> parseId(p.getIdPropiedad())).reversed())
                .limit(MAX_RECIENTES)
                .map(WebDtos::resumen)
                .toList();

        return ResponseEntity.ok(new WebDtos.DashboardDto(
                totalPropiedades,
                expedientesCompletos,
                expedientesPendientes,
                totalPropietarios,
                docsPorAuditarUnicos.size(),
                recientes));
    }

    private static long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (RuntimeException e) {
            return 0L;
        }
    }
}
