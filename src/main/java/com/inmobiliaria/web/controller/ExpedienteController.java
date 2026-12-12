package com.inmobiliaria.web.controller;

import com.inmobiliaria.dominio.DocOpcional;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.excepcion.AlmacenamientoException;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.ItemExpediente;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.service.ResultadoValidacion;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import com.inmobiliaria.web.dto.WebDtos;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Gestion documental de expedientes, carga multipart de PDFs, auditoria de estados y streaming
 * autorizado de archivos PDF (anti-IDOR).
 */
@RestController
@RequestMapping("/api")
public class ExpedienteController {

    private final ExpedienteService expedienteService;
    private final PropiedadService propiedadService;
    private final PropietarioService propietarioService;
    private final AlmacenamientoDocumentos almacenamiento;

    public ExpedienteController(
            ExpedienteService expedienteService,
            PropiedadService propiedadService,
            PropietarioService propietarioService,
            AlmacenamientoDocumentos almacenamiento) {
        this.expedienteService = expedienteService;
        this.propiedadService = propiedadService;
        this.propietarioService = propietarioService;
        this.almacenamiento = almacenamiento;
    }

    @GetMapping("/expedientes/{idPropiedad}")
    public ResponseEntity<WebDtos.ExpedienteDetalleDto> obtenerExpediente(
            @PathVariable("idPropiedad") String idPropiedad) {
        return ResponseEntity.ok(construirDetalle(idPropiedad));
    }

    @PostMapping("/expedientes/{idPropiedad}/validar")
    public ResponseEntity<WebDtos.ExpedienteDetalleDto> validarExpediente(
            @PathVariable("idPropiedad") String idPropiedad) {
        return ResponseEntity.ok(construirDetalle(idPropiedad));
    }

    @PostMapping(value = "/expedientes/{idPropiedad}/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<WebDtos.DocumentoDto> cargarDocumentoPropiedad(
            @PathVariable("idPropiedad") String idPropiedad,
            @RequestParam("categoria") String categoria,
            @RequestParam("archivo") MultipartFile archivo) {
        validarArchivoPresente(archivo);
        try (InputStream in = archivo.getInputStream()) {
            DocumentoPdf doc = expedienteService.cargarDocumentoPropiedad(
                    idPropiedad, categoria, in, archivo.getOriginalFilename(), archivo.getSize());
            return ResponseEntity.status(HttpStatus.CREATED).body(WebDtos.from(doc));
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo leer el archivo PDF recibido.", e);
        }
    }

    @PostMapping(value = "/expedientes/{idPropiedad}/opcionales", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<WebDtos.DocOpcionalDto> agregarDocumentoOpcional(
            @PathVariable("idPropiedad") String idPropiedad,
            @RequestParam("nombreDoc") String nombreDoc,
            @RequestParam("archivo") MultipartFile archivo) {
        validarArchivoPresente(archivo);
        try (InputStream in = archivo.getInputStream()) {
            DocOpcional opcional = expedienteService.agregarDocumentoOpcional(
                    idPropiedad, nombreDoc, in, archivo.getOriginalFilename(), archivo.getSize());
            return ResponseEntity.status(HttpStatus.CREATED).body(WebDtos.from(opcional));
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo leer el archivo PDF recibido.", e);
        }
    }

    @PostMapping(value = "/propietarios/{idPersona}/actas", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<WebDtos.DocumentoDto> cargarActa(
            @PathVariable("idPersona") String idPersona,
            @RequestParam("categoria") String categoria,
            @RequestParam(name = "vencimiento", required = false) String vencimiento,
            @RequestParam("archivo") MultipartFile archivo) {
        validarArchivoPresente(archivo);
        try (InputStream in = archivo.getInputStream()) {
            DocumentoPdf doc = expedienteService.cargarActa(
                    idPersona, categoria, in, archivo.getOriginalFilename(), archivo.getSize(), vencimiento);
            return ResponseEntity.status(HttpStatus.CREATED).body(WebDtos.from(doc));
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo leer el archivo PDF recibido.", e);
        }
    }

    @PatchMapping("/expedientes/{idPropiedad}/documentos/{clave}/estado")
    public ResponseEntity<WebDtos.ExpedienteDetalleDto> cambiarEstadoDocumento(
            @PathVariable("idPropiedad") String idPropiedad,
            @PathVariable("clave") String clave,
            @RequestBody WebDtos.CambiarEstadoRequest req) {
        if (req == null) {
            throw new NegocioException("Debe indicar el nuevo estado del documento.");
        }
        expedienteService.cambiarEstadoDocumento(idPropiedad, clave, req.estado(), req.motivo());
        return ResponseEntity.ok(construirDetalle(idPropiedad));
    }

    @PatchMapping("/propietarios/{idPersona}/actas/{categoria}/estado")
    public ResponseEntity<WebDtos.MensajeResponse> cambiarEstadoActa(
            @PathVariable("idPersona") String idPersona,
            @PathVariable("categoria") String categoria,
            @RequestBody WebDtos.CambiarEstadoRequest req) {
        if (req == null) {
            throw new NegocioException("Debe indicar el nuevo estado del acta.");
        }
        expedienteService.cambiarEstadoActa(idPersona, categoria, req.estado(), req.motivo());
        return ResponseEntity.ok(new WebDtos.MensajeResponse("Estado del acta actualizado correctamente."));
    }

    @GetMapping("/documentos/{idDocumento}/archivo")
    public ResponseEntity<Resource> descargarArchivo(@PathVariable("idDocumento") String idDocumento) {
        DocumentoPdf doc = expedienteService.obtenerDocumentoAutorizado(idDocumento);
        if (!doc.tieneArchivo()) {
            throw new NegocioException("El documento solicitado no tiene un archivo PDF cargado.");
        }
        InputStream stream = almacenamiento.abrirLectura(doc.getRutaArchivo());
        String nombreSeguro = sanitizarNombreDescarga(doc.getNombreOriginal());
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(nombreSeguro, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore().cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(stream));
    }

    private WebDtos.ExpedienteDetalleDto construirDetalle(String idPropiedad) {
        ResultadoValidacion validacion = expedienteService.validarExpediente(idPropiedad);
        Propiedad prop = propiedadService.obtener(idPropiedad);
        List<ItemExpediente> items = expedienteService.listarItems(prop.getIdPropiedad());

        List<WebDtos.ItemExpedienteDetalleDto> detalleItems = new ArrayList<>(items.size());
        for (ItemExpediente item : items) {
            DocumentoPdf doc = resolverDocumento(prop, item);
            detalleItems.add(new WebDtos.ItemExpedienteDetalleDto(
                    item.ambito(),
                    item.idEntidad(),
                    item.clave(),
                    item.etiqueta(),
                    item.estado(),
                    item.cargado(),
                    item.vencido(),
                    WebDtos.from(doc)));
        }

        return new WebDtos.ExpedienteDetalleDto(
                WebDtos.resumen(prop),
                validacion.estado(),
                validacion.completo(),
                validacion.pendientes(),
                detalleItems);
    }

    private DocumentoPdf resolverDocumento(Propiedad prop, ItemExpediente item) {
        if (ItemExpediente.AMBITO_PROPIEDAD.equals(item.ambito())) {
            return prop.obtenerDocumento(item.clave()).orElse(null);
        }
        if (ItemExpediente.AMBITO_PERSONA.equals(item.ambito())) {
            Persona p = propietarioService.obtener(item.idEntidad());
            if (p instanceof PersonaJuridica j) {
                return DocumentoPdf.CAT_ACTA_CONJUNTIVA.equals(item.clave())
                        ? j.getActaConjuntiva()
                        : j.getActaAsambleas();
            }
        }
        return null;
    }

    private static void validarArchivoPresente(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new NegocioException("Debe adjuntar un archivo PDF valido.");
        }
    }

    private static String sanitizarNombreDescarga(String nombreOriginal) {
        if (nombreOriginal == null || nombreOriginal.isBlank()) {
            return "documento.pdf";
        }
        String soloNombre = nombreOriginal.replace('\\', '/');
        int idx = soloNombre.lastIndexOf('/');
        if (idx >= 0) {
            soloNombre = soloNombre.substring(idx + 1);
        }
        String limpio = soloNombre
                .replaceAll("[\\r\\n\"\\\\/]+", "_")
                .replaceAll("[\\p{Cntrl}]", "")
                .trim();
        if (limpio.isEmpty()) {
            return "documento.pdf";
        }
        if (!limpio.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            limpio = limpio + ".pdf";
        }
        return limpio;
    }
}
