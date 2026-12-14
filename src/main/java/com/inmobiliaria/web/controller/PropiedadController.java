package com.inmobiliaria.web.controller;

import com.inmobiliaria.dominio.Apartamento;
import com.inmobiliaria.dominio.Casa;
import com.inmobiliaria.dominio.LocalComercial;
import com.inmobiliaria.dominio.Oficina;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.dominio.PropiedadFactory;
import com.inmobiliaria.dominio.Terreno;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.service.CambiosPropiedad;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.util.Texto;
import com.inmobiliaria.web.dto.WebDtos;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Gestion CRUD y filtrado de propiedades gestionadas por el asesor autenticado. */
@RestController
@RequestMapping("/api/propiedades")
public class PropiedadController {

    private final PropiedadService propiedadService;

    public PropiedadController(PropiedadService propiedadService) {
        this.propiedadService = propiedadService;
    }

    @GetMapping
    public ResponseEntity<List<WebDtos.PropiedadResumenDto>> listar(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "tipo", required = false) String tipo,
            @RequestParam(name = "operacion", required = false) String operacion,
            @RequestParam(name = "estado", required = false) String estado) {
        String filtroTexto = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String filtroTipo = normalizarTipoFiltro(tipo);
        String filtroOperacion = Texto.clave(operacion);
        String filtroEstado = Texto.clave(estado);

        List<WebDtos.PropiedadResumenDto> resultado = propiedadService.listarMisPropiedades().stream()
                .filter(p -> filtroTipo.isEmpty() || filtroTipo.equals(p.getTipoPropiedad()))
                .filter(p -> filtroOperacion.isEmpty() || filtroOperacion.equals(p.getTipoOperacion()))
                .filter(p -> filtroEstado.isEmpty() || filtroEstado.equals(p.getEstado()))
                .filter(p -> filtroTexto.isEmpty() || coincideTexto(p, filtroTexto))
                .map(WebDtos::resumen)
                .toList();

        return ResponseEntity.ok(resultado);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WebDtos.PropiedadDetalleDto> obtener(@PathVariable("id") String id) {
        return ResponseEntity.ok(WebDtos.detalle(propiedadService.obtener(id)));
    }

    @PostMapping
    public ResponseEntity<WebDtos.PropiedadDetalleDto> crear(@RequestBody WebDtos.CrearPropiedadRequest req) {
        if (req == null) {
            throw new NegocioException("Los datos de la propiedad son obligatorios.");
        }
        Propiedad propiedad;
        try {
            propiedad = PropiedadFactory.crear(req.tipoPropiedad());
        } catch (IllegalArgumentException e) {
            throw new NegocioException(e.getMessage());
        }

        if (req.precio() == null) {
            throw new NegocioException("El precio es obligatorio.");
        }

        propiedad.setTipoOperacion(req.tipoOperacion());
        propiedad.setMts2(req.mts2());
        propiedad.setPrecio(req.precio());
        propiedad.setDireccion(req.direccion());
        propiedad.setDescripcion(req.descripcion());
        if (!Texto.esVacio(req.estado())) {
            propiedad.setEstado(req.estado());
        }

        if (propiedad instanceof Casa casa) {
            casa.setUrbanizacionCerrada(Boolean.TRUE.equals(req.urbanizacionCerrada()));
            casa.setTipoDeCasa(req.tipoDeCasa());
        } else if (propiedad instanceof Apartamento apto) {
            apto.setTipoApto(req.tipoApto());
            apto.setPiso(req.piso());
            apto.setNroApto(req.nroApto());
            apto.setPuestosEstacionamiento(req.puestosEstacionamiento() == null ? 0 : req.puestosEstacionamiento());
            apto.setTieneMaletero(Boolean.TRUE.equals(req.tieneMaletero()));
        } else if (propiedad instanceof Oficina oficina) {
            oficina.setTipoEdificacion(req.tipoEdificacion());
            oficina.setPuestosEstacionamiento(req.puestosEstacionamiento() == null ? 0 : req.puestosEstacionamiento());
            oficina.setControlDeAcesso(Boolean.TRUE.equals(req.controlDeAcceso()));
        } else if (propiedad instanceof Terreno terreno) {
            terreno.setVarUrbanaTerreno(req.varUrbanaTerreno());
            terreno.setTopografia(req.topografia());
        } else if (propiedad instanceof LocalComercial local) {
            local.setUbicacionLocal(req.ubicacionLocal());
        }

        Propiedad creada = propiedadService.registrar(propiedad);
        return ResponseEntity.status(HttpStatus.CREATED).body(WebDtos.detalle(creada));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WebDtos.PropiedadDetalleDto> actualizar(
            @PathVariable("id") String id,
            @RequestBody WebDtos.CrearPropiedadRequest req) {
        if (req == null) {
            throw new NegocioException("Los datos a actualizar son obligatorios.");
        }
        CambiosPropiedad cambios = new CambiosPropiedad(
                req.tipoPropiedad(),
                req.tipoOperacion(),
                req.mts2(),
                req.precio(),
                req.direccion(),
                req.descripcion(),
                req.estado(),
                req.urbanizacionCerrada(),
                req.tipoDeCasa(),
                req.tipoApto(),
                req.piso(),
                req.nroApto(),
                req.puestosEstacionamiento(),
                req.tieneMaletero(),
                req.tipoEdificacion(),
                req.controlDeAcceso(),
                req.varUrbanaTerreno(),
                req.topografia(),
                req.ubicacionLocal());
        Propiedad actualizada = propiedadService.actualizar(id, cambios);
        return ResponseEntity.ok(WebDtos.detalle(actualizada));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<WebDtos.PropiedadDetalleDto> cambiarEstado(
            @PathVariable("id") String id,
            @RequestBody WebDtos.CambiarEstadoPropiedadRequest req) {
        if (req == null || Texto.esVacio(req.estado())) {
            throw new NegocioException("Debe indicar el nuevo estado de la propiedad.");
        }
        propiedadService.cambiarEstado(id, req.estado());
        return ResponseEntity.ok(WebDtos.detalle(propiedadService.obtener(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<WebDtos.MensajeResponse> eliminar(@PathVariable("id") String id) {
        propiedadService.eliminar(id);
        return ResponseEntity.ok(new WebDtos.MensajeResponse("Propiedad eliminada correctamente."));
    }

    private static String normalizarTipoFiltro(String tipo) {
        String clave = Texto.clave(tipo);
        return "LOCAL".equals(clave) ? "LOCAL_COMERCIAL" : clave;
    }

    private static boolean coincideTexto(Propiedad p, String q) {
        return contiene(p.getIdPropiedad(), q)
                || contiene(p.getDireccion(), q)
                || contiene(p.getDescripcion(), q)
                || contiene(p.getTipoPropiedad(), q)
                || contiene(p.getTipoOperacion(), q)
                || contiene(p.getEstado(), q)
                || contiene(p.getEstadoExpediente(), q);
    }

    private static boolean contiene(String valor, String q) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(q);
    }
}
