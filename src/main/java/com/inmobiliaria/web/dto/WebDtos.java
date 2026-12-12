package com.inmobiliaria.web.dto;

import com.inmobiliaria.dominio.Apartamento;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Casa;
import com.inmobiliaria.dominio.DocOpcional;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.LocalComercial;
import com.inmobiliaria.dominio.Oficina;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.dominio.Terreno;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * DTOs inmutables para la API REST. Garantizan que nunca se serialicen entidades de dominio con
 * hashes de contrasena ni rutas absolutas del servidor.
 */
public final class WebDtos {

    private WebDtos() {
    }

    // ------------------------------------------------------------------ Comunes

    public record MensajeResponse(String mensaje) {
    }

    public record ErrorResponse(String error, String detalle) {
    }

    // ------------------------------------------------------------------ Auth

    public record LoginRequest(String correo, String contrasena) {
    }

    public record RegistroAsesorRequest(
            String nombres,
            String apellidos,
            String correo,
            String contrasena,
            String telefono) {
    }

    public record RecuperarContrasenaRequest(String correo) {
    }

    public record CambiarContrasenaRequest(String contrasenaActual, String contrasenaNueva) {
    }

    public record AsesorDto(
            String idAsesor,
            String nombres,
            String apellidos,
            String correo,
            String telefono) {
    }

    public record AuthResponse(String token, AsesorDto asesor) {
    }

    // ------------------------------------------------------------------ Dashboard

    public record DashboardDto(
            int totalPropiedades,
            int expedientesCompletos,
            int expedientesPendientes,
            int totalPropietarios,
            int documentosPorAuditar,
            List<PropiedadResumenDto> propiedadesRecientes) {
    }

    // ------------------------------------------------------------------ Propiedades

    public record PropiedadResumenDto(
            String idPropiedad,
            String tipoPropiedad,
            String tipoOperacion,
            String mts2,
            double precio,
            String direccion,
            String estado,
            String estadoExpediente) {
    }

    public record PropiedadDetalleDto(
            String idPropiedad,
            String tipoPropiedad,
            String tipoOperacion,
            String mts2,
            double precio,
            String direccion,
            String descripcion,
            String estado,
            String estadoExpediente,
            Boolean urbanizacionCerrada,
            String tipoDeCasa,
            String tipoApto,
            String piso,
            String nroApto,
            Integer puestosEstacionamiento,
            Boolean tieneMaletero,
            String tipoEdificacion,
            Boolean controlDeAcceso,
            String varUrbanaTerreno,
            String topografia,
            String ubicacionLocal,
            DocumentoDto docPropiedad,
            DocumentoDto fichaCatastral,
            DocumentoDto impuestoMunicipal,
            List<DocOpcionalDto> documentosOpcionales) {
    }

    public record CrearPropiedadRequest(
            String tipoPropiedad,
            String tipoOperacion,
            String mts2,
            Double precio,
            String direccion,
            String descripcion,
            String estado,
            Boolean urbanizacionCerrada,
            String tipoDeCasa,
            String tipoApto,
            String piso,
            String nroApto,
            Integer puestosEstacionamiento,
            Boolean tieneMaletero,
            String tipoEdificacion,
            Boolean controlDeAcceso,
            String varUrbanaTerreno,
            String topografia,
            String ubicacionLocal) {
    }

    public record CambiarEstadoPropiedadRequest(String estado) {
    }

    // ------------------------------------------------------------------ Propietarios

    public record PropietarioRequest(
            String tipoPersona,
            String docIdentidad,
            String nroTelefono,
            String nombres,
            String apellidos,
            String rif,
            String nombreEmpresa,
            String nombreRepresentanteLegal) {
    }

    public record PropietarioDto(
            String idPersona,
            String tipoPersona,
            String nombreCompleto,
            String docIdentidad,
            String nroTelefono,
            String nombres,
            String apellidos,
            String rif,
            String nombreEmpresa,
            String nombreRepresentanteLegal,
            boolean documentosCompletos,
            Boolean actasVigentes,
            DocumentoDto actaConjuntiva,
            DocumentoDto actaAsambleas,
            List<PropiedadResumenDto> inmueblesAsociados,
            BigDecimal porcentajeParticipacion) {
    }

    // ------------------------------------------------------------------ Asociaciones

    public record AsociarRequest(
            String idPersona,
            String idPropiedad,
            BigDecimal porcentaje) {
    }

    public record AsociacionesPropiedadDto(
            String idPropiedad,
            BigDecimal porcentajeAsignado,
            BigDecimal porcentajeDisponible,
            List<PropietarioDto> propietarios) {
    }

    // ------------------------------------------------------------------ Expedientes / Documentos

    public record DocumentoDto(
            String idDocumento,
            String categoria,
            String nombreOriginal,
            long tamanoBytes,
            String hashSha256,
            String estado,
            String motivoRechazo,
            String fechaSubida,
            String fechaVencimiento,
            boolean cargado,
            boolean vigente,
            boolean vencido) {
    }

    public record DocOpcionalDto(
            String idDoc,
            String nombreDoc,
            DocumentoDto documento) {
    }

    public record ItemExpedienteDetalleDto(
            String ambito,
            String idEntidad,
            String clave,
            String etiqueta,
            String estado,
            boolean cargado,
            boolean vencido,
            DocumentoDto documento) {
    }

    public record ExpedienteDetalleDto(
            PropiedadResumenDto propiedad,
            String estadoExpediente,
            boolean completo,
            List<String> pendientes,
            List<ItemExpedienteDetalleDto> items) {
    }

    public record CambiarEstadoRequest(String estado, String motivo) {
    }

    // ------------------------------------------------------------------ Mappers

    public static AsesorDto from(Asesor a) {
        return new AsesorDto(
                a.getIdAsesor(),
                a.getNombres(),
                a.getApellidos(),
                a.getCorreo(),
                a.getNroTelefono());
    }

    public static PropiedadResumenDto resumen(Propiedad p) {
        return new PropiedadResumenDto(
                p.getIdPropiedad(),
                p.getTipoPropiedad(),
                p.getTipoOperacion(),
                p.getMts2(),
                p.getPrecio(),
                p.getDireccion(),
                p.getEstado(),
                p.getEstadoExpediente());
    }

    public static PropiedadDetalleDto detalle(Propiedad p) {
        Boolean urbanizacionCerrada = null;
        String tipoDeCasa = null;
        String tipoApto = null;
        String piso = null;
        String nroApto = null;
        Integer puestos = null;
        Boolean tieneMaletero = null;
        String tipoEdificacion = null;
        Boolean controlDeAcceso = null;
        String varUrbanaTerreno = null;
        String topografia = null;
        String ubicacionLocal = null;

        if (p instanceof Casa c) {
            urbanizacionCerrada = c.isUrbanizacionCerrada();
            tipoDeCasa = c.getTipoDeCasa();
        } else if (p instanceof Apartamento a) {
            tipoApto = a.getTipoApto();
            piso = a.getPiso();
            nroApto = a.getNroApto();
            puestos = a.getPuestosEstacionamiento();
            tieneMaletero = a.isTieneMaletero();
        } else if (p instanceof Oficina o) {
            tipoEdificacion = o.getTipoEdificacion();
            puestos = o.getPuestosEstacionamiento();
            controlDeAcceso = o.isControlDeAcesso();
        } else if (p instanceof Terreno t) {
            varUrbanaTerreno = t.getVarUrbanaTerreno();
            topografia = t.getTopografia();
        } else if (p instanceof LocalComercial l) {
            ubicacionLocal = l.getUbicacionLocal();
        }

        List<DocOpcionalDto> opcionales = p.getDocumentosOp().values().stream()
                .sorted(Comparator.comparingLong(o -> safeParseLong(o.getIdDoc())))
                .map(WebDtos::from)
                .toList();

        return new PropiedadDetalleDto(
                p.getIdPropiedad(),
                p.getTipoPropiedad(),
                p.getTipoOperacion(),
                p.getMts2(),
                p.getPrecio(),
                p.getDireccion(),
                p.getDescripcion(),
                p.getEstado(),
                p.getEstadoExpediente(),
                urbanizacionCerrada,
                tipoDeCasa,
                tipoApto,
                piso,
                nroApto,
                puestos,
                tieneMaletero,
                tipoEdificacion,
                controlDeAcceso,
                varUrbanaTerreno,
                topografia,
                ubicacionLocal,
                from(p.getDocPropiedad()),
                from(p.getFichaCatastral()),
                from(p.getImpuestoMunicipal()),
                opcionales);
    }

    public static PropietarioDto from(Persona p) {
        return from(p, null);
    }

    public static PropietarioDto from(Persona p, BigDecimal porcentajeParticipacion) {
        String nombres = null;
        String apellidos = null;
        String rif = null;
        String nombreEmpresa = null;
        String nombreRepresentanteLegal = null;
        Boolean actasVigentes = null;
        DocumentoDto actaConjuntiva = null;
        DocumentoDto actaAsambleas = null;

        if (p instanceof PersonaNatural n) {
            nombres = n.getNombres();
            apellidos = n.getApellidos();
            rif = n.getRif();
        } else if (p instanceof PersonaJuridica j) {
            nombreEmpresa = j.getNombreEmpresa();
            nombreRepresentanteLegal = j.getNombreRepresentanteLegal();
            actasVigentes = j.verificarActasVigentes();
            actaConjuntiva = from(j.getActaConjuntiva());
            actaAsambleas = from(j.getActaAsambleas());
        }

        List<PropiedadResumenDto> inmuebles = p.consultarInmueblesAsociados().stream()
                .sorted(Comparator.comparingLong(pr -> safeParseLong(pr.getIdPropiedad())))
                .map(WebDtos::resumen)
                .toList();

        return new PropietarioDto(
                p.getIdPersona(),
                p.getTipoPersona(),
                p.getNombreCompleto(),
                p.getDocIdentidad(),
                p.getNroTelefono(),
                nombres,
                apellidos,
                rif,
                nombreEmpresa,
                nombreRepresentanteLegal,
                p.verificarDocumentosCompletos(),
                actasVigentes,
                actaConjuntiva,
                actaAsambleas,
                inmuebles,
                porcentajeParticipacion);
    }

    public static DocumentoDto from(DocumentoPdf d) {
        if (d == null) {
            return new DocumentoDto("", "", "", 0L, "", DocumentoPdf.ESTADO_POR_PROCESAR, "", "", "",
                    false, false, false);
        }
        return new DocumentoDto(
                d.getIdDocumento(),
                d.getCategoria(),
                d.getNombreOriginal(),
                d.getTamanoBytes(),
                d.getHashSha256(),
                d.getEstado(),
                d.getMotivoRechazo(),
                d.getFechaSubida(),
                d.getFechaVencimiento(),
                d.tieneArchivo(),
                d.estaVigente(),
                d.estaVencido());
    }

    public static DocOpcionalDto from(DocOpcional op) {
        return new DocOpcionalDto(op.getIdDoc(), op.getNombreDoc(), from(op.getDocumento()));
    }

    private static long safeParseLong(String id) {
        try {
            return Long.parseLong(id);
        } catch (RuntimeException e) {
            return Long.MAX_VALUE;
        }
    }
}
