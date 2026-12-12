package com.inmobiliaria.web.controller;

import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.web.dto.WebDtos;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Gestion de asociaciones copropietario-inmueble y porcentajes de participacion. */
@RestController
@RequestMapping("/api")
public class AsociacionController {

    private static final BigDecimal CIEN = new BigDecimal("100.00");

    private final PropiedadService propiedadService;
    private final AsociacionService asociacionService;
    private final PersonaDao personaDao;

    public AsociacionController(
            PropiedadService propiedadService,
            AsociacionService asociacionService,
            PersonaDao personaDao) {
        this.propiedadService = propiedadService;
        this.asociacionService = asociacionService;
        this.personaDao = personaDao;
    }

    @GetMapping("/propiedades/{idPropiedad}/propietarios")
    public ResponseEntity<WebDtos.AsociacionesPropiedadDto> propietariosDePropiedad(
            @PathVariable("idPropiedad") String idPropiedad) {
        Propiedad propiedad = propiedadService.obtener(idPropiedad);
        List<Persona> propietarios = asociacionService.propietariosDe(propiedad.getIdPropiedad());
        Map<String, BigDecimal> participaciones = personaDao.participacionesPorPropiedad(propiedad.getIdPropiedad());

        BigDecimal rawAsignado = personaDao.sumarParticipacion(propiedad.getIdPropiedad());
        BigDecimal asignado = (rawAsignado == null ? BigDecimal.ZERO : rawAsignado)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal disponible = CIEN.subtract(asignado).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        List<WebDtos.PropietarioDto> dtos = propietarios.stream()
                .map(p -> WebDtos.from(p, participaciones.get(p.getIdPersona())))
                .toList();

        return ResponseEntity.ok(new WebDtos.AsociacionesPropiedadDto(
                propiedad.getIdPropiedad(),
                asignado,
                disponible,
                dtos));
    }

    @PostMapping("/asociaciones")
    public ResponseEntity<WebDtos.MensajeResponse> asociar(@RequestBody WebDtos.AsociarRequest req) {
        if (req == null) {
            throw new NegocioException("Los datos de la asociacion son obligatorios.");
        }
        asociacionService.asociar(req.idPersona(), req.idPropiedad(), req.porcentaje());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new WebDtos.MensajeResponse("Propietario asociado correctamente a la propiedad."));
    }

    @DeleteMapping("/asociaciones")
    public ResponseEntity<WebDtos.MensajeResponse> desasociar(
            @RequestParam("idPersona") String idPersona,
            @RequestParam("idPropiedad") String idPropiedad) {
        asociacionService.desasociar(idPersona, idPropiedad);
        return ResponseEntity.ok(new WebDtos.MensajeResponse("Propietario desasociado correctamente de la propiedad."));
    }
}
