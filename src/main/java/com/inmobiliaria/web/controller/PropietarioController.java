package com.inmobiliaria.web.controller;

import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.service.CambiosPersona;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.web.dto.WebDtos;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Gestion CRUD y busqueda global en catalogo de propietarios (personas naturales y juridicas). */
@RestController
@RequestMapping("/api/propietarios")
public class PropietarioController {

    private final PropietarioService propietarioService;

    public PropietarioController(PropietarioService propietarioService) {
        this.propietarioService = propietarioService;
    }

    @GetMapping
    public ResponseEntity<List<WebDtos.PropietarioDto>> listarMisPropietarios() {
        List<WebDtos.PropietarioDto> lista = propietarioService.listarMisPropietarios().stream()
                .map(WebDtos::from)
                .toList();
        return ResponseEntity.ok(lista);
    }

    @GetMapping("/catalogo")
    public ResponseEntity<List<WebDtos.PropietarioDto>> buscarEnCatalogo(
            @RequestParam(name = "q", defaultValue = "") String q) {
        List<WebDtos.PropietarioDto> lista = propietarioService.buscar(q).stream()
                .map(WebDtos::from)
                .toList();
        return ResponseEntity.ok(lista);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WebDtos.PropietarioDto> obtener(@PathVariable("id") String id) {
        return ResponseEntity.ok(WebDtos.from(propietarioService.obtener(id)));
    }

    @PostMapping
    public ResponseEntity<WebDtos.PropietarioDto> crear(@RequestBody WebDtos.PropietarioRequest req) {
        if (req == null) {
            throw new NegocioException("Los datos del propietario son obligatorios.");
        }
        Persona persona = propietarioService.nuevoPropietario(req.tipoPersona());
        persona.setDocIdentidad(req.docIdentidad());
        persona.setNroTelefono(req.nroTelefono());
        if (persona instanceof PersonaNatural natural) {
            natural.setNombres(req.nombres());
            natural.setApellidos(req.apellidos());
            natural.setRif(req.rif());
        } else if (persona instanceof PersonaJuridica juridica) {
            juridica.setNombreEmpresa(req.nombreEmpresa());
            juridica.setNombreRepresentanteLegal(req.nombreRepresentanteLegal());
        }
        Persona creada = propietarioService.registrar(persona);
        return ResponseEntity.status(HttpStatus.CREATED).body(WebDtos.from(creada));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WebDtos.PropietarioDto> actualizar(
            @PathVariable("id") String id,
            @RequestBody WebDtos.PropietarioRequest req) {
        if (req == null) {
            throw new NegocioException("Los datos a actualizar son obligatorios.");
        }
        CambiosPersona cambios = new CambiosPersona(
                req.docIdentidad(),
                req.nroTelefono(),
                req.nombres(),
                req.apellidos(),
                req.rif(),
                req.nombreEmpresa(),
                req.nombreRepresentanteLegal());
        Persona actualizada = propietarioService.actualizar(id, cambios);
        return ResponseEntity.ok(WebDtos.from(actualizada));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<WebDtos.MensajeResponse> eliminar(@PathVariable("id") String id) {
        propietarioService.eliminar(id);
        return ResponseEntity.ok(new WebDtos.MensajeResponse("Propietario eliminado correctamente."));
    }
}
