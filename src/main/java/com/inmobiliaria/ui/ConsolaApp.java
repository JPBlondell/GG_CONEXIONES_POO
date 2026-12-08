package com.inmobiliaria.ui;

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
import com.inmobiliaria.dominio.PropiedadFactory;
import com.inmobiliaria.dominio.Terreno;
import com.inmobiliaria.excepcion.AlmacenamientoException;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.excepcion.PersistenciaException;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.AuthService;
import com.inmobiliaria.service.CambiosPersona;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.ItemExpediente;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.service.ResultadoValidacion;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Prototipo de interfaz por consola para probar las funciones del sistema. No contiene reglas de
 * negocio: solo pide datos, llama a los servicios y muestra resultados o mensajes de error.
 */
public class ConsolaApp {

    private static final List<String> TIPOS = List.of("Casa", "Apartamento", "Oficina", "Terreno", "Local comercial");

    private final AuthService auth;
    private final PropiedadService propiedades;
    private final PropietarioService propietarios;
    private final AsociacionService asociaciones;
    private final ExpedienteService expedientes;
    private final Consola io = new Consola();

    public ConsolaApp(AuthService auth, PropiedadService propiedades, PropietarioService propietarios,
                      AsociacionService asociaciones, ExpedienteService expedientes) {
        this.auth = auth;
        this.propiedades = propiedades;
        this.propietarios = propietarios;
        this.asociaciones = asociaciones;
        this.expedientes = expedientes;
    }

    public void ejecutar() {
        io.titulo("SISTEMA DE GESTION INMOBILIARIA Y CONTROL DOCUMENTAL");
        try {
            boolean seguir = true;
            while (seguir) {
                seguir = auth.estaAutenticado() ? menuPrincipal() : menuInicio();
            }
        } catch (Consola.EntradaCerradaException e) {
            io.linea("\nEntrada cerrada. Hasta luego.");
        }
    }

    /** Ejecuta una accion mostrando los errores de forma amigable en vez de cerrar el programa. */
    private void accion(Runnable r) {
        try {
            r.run();
        } catch (NegocioException e) {
            io.error(e.getMessage());
        } catch (PersistenciaException | AlmacenamientoException e) {
            io.error("Problema tecnico: " + e.getMessage());
        } catch (Consola.EntradaCerradaException e) {
            throw e;
        } catch (RuntimeException e) {
            io.error("Error inesperado: " + e);
        }
    }

    // ================================================================== inicio de sesion

    private boolean menuInicio() {
        io.titulo("INICIO");
        io.linea("  1) Iniciar sesion\n  2) Recuperar contrasena\n  3) Registrar nuevo asesor\n  0) Salir");
        switch (io.leerEntero("Opcion", 0, 3)) {
            case 1 -> accion(() -> {
                Asesor a = auth.login(io.leer("Correo"), io.leerClave("Contrasena"));
                io.ok("Bienvenido, " + a.getNombres() + " " + a.getApellidos() + ". Propiedades: "
                        + a.getPropiedades().size() + ", propietarios: " + a.getPropietarios().size());
            });
            case 2 -> accion(() -> {
                auth.reestablecerContrasenia(io.leer("Correo del asesor"));
                io.ok("Se genero una contrasena temporal (ver el mensaje de correo simulado).");
            });
            case 3 -> accion(() -> {
                Asesor a = auth.registrarAsesor(io.leer("Nombres"), io.leer("Apellidos"), io.leer("Correo"),
                        io.leerClave("Contrasena (min. 8 caracteres)"), io.leer("Telefono"));
                io.ok("Asesor registrado con id " + a.getIdAsesor() + ". Ya puede iniciar sesion.");
            });
            default -> {
                return false;
            }
        }
        return true;
    }

    private boolean menuPrincipal() {
        io.titulo("MENU PRINCIPAL");
        io.linea("  1) Propiedades\n  2) Propietarios\n  3) Asociar propietario a propiedad\n"
                + "  4) Expedientes y auditoria documental\n  5) Cambiar mi contrasena\n"
                + "  6) Recargar mis datos desde la base\n  0) Cerrar sesion");
        switch (io.leerEntero("Opcion", 0, 6)) {
            case 1 -> menuPropiedades();
            case 2 -> menuPropietarios();
            case 3 -> menuAsociacion();
            case 4 -> accion(this::menuExpedientes);
            case 5 -> accion(() -> {
                auth.cambiarContrasena(io.leerClave("Contrasena actual"), io.leerClave("Contrasena nueva"));
                io.ok("Contrasena actualizada.");
            });
            case 6 -> accion(() -> {
                auth.recargarContexto();
                io.ok("Datos recargados.");
            });
            default -> {
                auth.logout();
                io.ok("Sesion cerrada.");
            }
        }
        return true;
    }

    // ================================================================== propiedades

    private void menuPropiedades() {
        while (true) {
            io.titulo("PROPIEDADES");
            io.linea("  1) Registrar propiedad\n  2) Listar mis propiedades\n  3) Ver detalle\n"
                    + "  4) Cambiar estado\n  5) Eliminar propiedad\n  0) Volver");
            switch (io.leerEntero("Opcion", 0, 5)) {
                case 1 -> accion(this::registrarPropiedad);
                case 2 -> accion(this::listarPropiedades);
                case 3 -> accion(() -> detallePropiedad(elegirPropiedad()));
                case 4 -> accion(() -> {
                    Propiedad p = elegirPropiedad();
                    List<String> estados = List.copyOf(new java.util.TreeSet<>(Propiedad.ESTADOS_VALIDOS));
                    propiedades.cambiarEstado(p.getIdPropiedad(), estados.get(io.elegir("Nuevo estado", estados)));
                    io.ok("Estado actualizado.");
                });
                case 5 -> accion(() -> {
                    Propiedad p = elegirPropiedad();
                    if (io.confirmar("Se borrara la propiedad " + p.getIdPropiedad() + " y TODOS sus PDFs. ¿Continuar?")) {
                        propiedades.eliminar(p.getIdPropiedad());
                        io.ok("Propiedad eliminada.");
                    }
                });
                default -> {
                    return;
                }
            }
        }
    }

    private void registrarPropiedad() {
        io.titulo("REGISTRAR PROPIEDAD");
        String tipo = TIPOS.get(io.elegir("Tipo de propiedad", TIPOS));
        Propiedad p = PropiedadFactory.crear(tipo);
        p.setTipoOperacion(io.elegir("Tipo de operacion", List.of("Venta", "Alquiler")) == 0 ? "VENTA" : "ALQUILER");
        List<String> estados = List.copyOf(new java.util.TreeSet<>(Propiedad.ESTADOS_VALIDOS));
        p.setEstado(estados.get(io.elegir("Estado de la propiedad", estados)));
        p.setMts2(io.leer("Metros cuadrados"));
        String precio = io.leer("Precio").replace(',', '.');
        try {
            p.setPrecio(Double.parseDouble(precio));
        } catch (NumberFormatException e) {
            throw new NegocioException("El precio debe ser un numero.");
        }
        p.setDireccion(io.leer("Direccion"));
        p.setDescripcion(io.leer("Descripcion (opcional)"));
        if (p instanceof Casa c) {
            c.setTipoDeCasa(io.leer("Tipo de casa (ej. quinta, townhouse)"));
            c.setUrbanizacionCerrada(io.confirmar("¿Urbanizacion cerrada?"));
        } else if (p instanceof Apartamento a) {
            a.setTipoApto(io.leer("Tipo de apartamento (ej. duplex, estudio)"));
            a.setPiso(io.leer("Piso"));
            a.setNroApto(io.leer("Numero de apartamento"));
            a.setPuestosEstacionamiento(io.leerEntero("Puestos de estacionamiento", 0, 999));
            a.setTieneMaletero(io.confirmar("¿Tiene maletero?"));
        } else if (p instanceof Oficina o) {
            o.setTipoEdificacion(io.leer("Tipo de edificacion"));
            o.setPuestosEstacionamiento(io.leerEntero("Puestos de estacionamiento", 0, 999));
            o.setControlDeAcesso(io.confirmar("¿Tiene control de acceso?"));
        } else if (p instanceof Terreno t) {
            t.setVarUrbanaTerreno(io.leer("Variable urbana"));
            t.setTopografia(io.leer("Topografia"));
        } else if (p instanceof LocalComercial l) {
            l.setUbicacionLocal(io.leer("Ubicacion del local"));
        }
        propiedades.registrar(p);
        io.ok("Propiedad registrada con id " + p.getIdPropiedad() + " (expediente PENDIENTE).");
        if (io.confirmar("¿Cargar ahora sus documentos PDF?")) {
            cargarDocumentosIniciales(p.getIdPropiedad());
        }
    }

    private void cargarDocumentosIniciales(String idPropiedad) {
        String[][] obligatorios = {
                {DocumentoPdf.CAT_DOC_PROPIEDAD, "Documento de propiedad"},
                {DocumentoPdf.CAT_FICHA_CATASTRAL, "Ficha catastral"},
                {DocumentoPdf.CAT_IMPUESTO_MUNICIPAL, "Impuesto municipal"}};
        for (String[] o : obligatorios) {
            Path ruta = io.leerRuta("Ruta del PDF - " + o[1]);
            if (ruta != null) {
                accion(() -> {
                    expedientes.cargarDocumentoPropiedad(idPropiedad, o[0], ruta);
                    io.ok(o[1] + " cargado.");
                });
            }
        }
        while (io.confirmar("¿Agregar un documento opcional?")) {
            accion(() -> {
                String nombre = io.leer("Nombre del documento");
                Path ruta = io.leerRuta("Ruta del PDF");
                if (ruta != null) {
                    expedientes.agregarDocumentoOpcional(idPropiedad, nombre, ruta);
                    io.ok("Documento opcional agregado.");
                }
            });
        }
    }

    private void listarPropiedades() {
        List<Propiedad> lista = propiedades.listarMisPropiedades();
        io.titulo("MIS PROPIEDADES (" + lista.size() + ")");
        lista.forEach(p -> io.linea("  " + p.resumen()));
    }

    private Propiedad elegirPropiedad() {
        listarPropiedades();
        return propiedades.obtener(io.leer("Id de la propiedad"));
    }

    private void detallePropiedad(Propiedad p) {
        io.titulo("DETALLE DE PROPIEDAD " + p.getIdPropiedad());
        io.linea("  " + p.resumen());
        io.linea("  Descripcion: " + (p.getDescripcion().isEmpty() ? "(sin descripcion)" : p.getDescripcion()));
        if (p instanceof Casa c) {
            io.linea("  Tipo de casa: " + c.getTipoDeCasa() + " | urbanizacion cerrada: " + (c.isUrbanizacionCerrada() ? "si" : "no"));
        } else if (p instanceof Apartamento a) {
            io.linea("  " + a.getTipoApto() + " | piso " + a.getPiso() + " | apto " + a.getNroApto()
                    + " | estacionamientos: " + a.getPuestosEstacionamiento() + " | maletero: " + (a.isTieneMaletero() ? "si" : "no"));
        } else if (p instanceof Oficina o) {
            io.linea("  " + o.getTipoEdificacion() + " | estacionamientos: " + o.getPuestosEstacionamiento()
                    + " | control de acceso: " + (o.isControlDeAcesso() ? "si" : "no"));
        } else if (p instanceof Terreno t) {
            io.linea("  Variable urbana: " + t.getVarUrbanaTerreno() + " | topografia: " + t.getTopografia());
        } else if (p instanceof LocalComercial l) {
            io.linea("  Ubicacion: " + l.getUbicacionLocal());
        }
        mostrarItems(p.getIdPropiedad());
        io.linea("  Propietarios:");
        List<Persona> duenos = asociaciones.propietariosDe(p.getIdPropiedad());
        if (duenos.isEmpty()) {
            io.linea("    (ninguno)");
        }
        duenos.forEach(d -> io.linea("    [" + d.getIdPersona() + "] " + d.getNombreCompleto() + " (" + d.getTipoPersona() + ")"));
    }

    // ================================================================== propietarios

    private void menuPropietarios() {
        while (true) {
            io.titulo("PROPIETARIOS");
            io.linea("  1) Registrar propietario\n  2) Buscar en el catalogo\n  3) Listar mis propietarios\n"
                    + "  4) Actualizar datos\n  5) Eliminar propietario\n  6) Ver inmuebles de un propietario\n  0) Volver");
            switch (io.leerEntero("Opcion", 0, 6)) {
                case 1 -> accion(this::registrarPropietario);
                case 2 -> accion(() -> mostrarPersonas(propietarios.buscar(io.leer("Texto a buscar"))));
                case 3 -> accion(() -> mostrarPersonas(propietarios.listarMisPropietarios()));
                case 4 -> accion(this::actualizarPropietario);
                case 5 -> accion(() -> {
                    Persona p = propietarios.obtener(io.leer("Id del propietario"));
                    if (io.confirmar("¿Eliminar a " + p.getNombreCompleto() + "?")) {
                        propietarios.eliminar(p.getIdPersona());
                        io.ok("Propietario eliminado.");
                    }
                });
                case 6 -> accion(() -> propietarios.obtener(io.leer("Id del propietario")).verCatalogo());
                default -> {
                    return;
                }
            }
        }
    }

    private Persona registrarPropietario() {
        io.titulo("REGISTRAR PROPIETARIO");
        String tipo = io.elegir("Tipo de persona", List.of("Natural", "Juridica")) == 0 ? "Natural" : "Juridica";
        Persona p = propietarios.nuevoPropietario(tipo);
        if (p instanceof PersonaNatural n) {
            n.setNombres(io.leer("Nombres"));
            n.setApellidos(io.leer("Apellidos"));
            n.setRif(io.leer("RIF"));
            n.setDocIdentidad(io.leer("Cedula / documento de identidad"));
        } else if (p instanceof PersonaJuridica j) {
            j.setNombreEmpresa(io.leer("Nombre de la empresa"));
            j.setNombreRepresentanteLegal(io.leer("Representante legal"));
            j.setDocIdentidad(io.leer("RIF de la empresa"));
        }
        p.setNroTelefono(io.leer("Telefono de contacto"));
        propietarios.registrar(p);
        io.ok("Propietario registrado con id " + p.getIdPersona() + ".");
        if (p instanceof PersonaJuridica j && io.confirmar("¿Cargar ahora las actas en PDF?")) {
            cargarActas(j.getIdPersona());
        }
        return p;
    }

    private void cargarActas(String idPersona) {
        String[][] actas = {{DocumentoPdf.CAT_ACTA_CONJUNTIVA, "Acta conjuntiva"},
                {DocumentoPdf.CAT_ACTA_ASAMBLEAS, "Acta de asambleas"}};
        for (String[] a : actas) {
            Path ruta = io.leerRuta("Ruta del PDF - " + a[1]);
            if (ruta != null) {
                String venc = io.leer("Fecha de vencimiento yyyy-MM-dd (Enter si no vence)");
                accion(() -> {
                    expedientes.cargarActa(idPersona, a[0], ruta, venc);
                    io.ok(a[1] + " cargada.");
                });
            }
        }
    }

    private void actualizarPropietario() {
        Persona p = propietarios.obtener(io.leer("Id del propietario"));
        io.linea("Deje vacio lo que no quiera cambiar.");
        String doc = io.leer("Documento (" + p.getDocIdentidad() + ")");
        String tel = io.leer("Telefono (" + p.getNroTelefono() + ")");
        CambiosPersona c;
        if (p instanceof PersonaNatural n) {
            c = new CambiosPersona(vacioANull(doc), vacioANull(tel), vacioANull(io.leer("Nombres (" + n.getNombres() + ")")),
                    vacioANull(io.leer("Apellidos (" + n.getApellidos() + ")")), vacioANull(io.leer("RIF (" + n.getRif() + ")")),
                    null, null);
        } else {
            PersonaJuridica j = (PersonaJuridica) p;
            c = new CambiosPersona(vacioANull(doc), vacioANull(tel), null, null, null,
                    vacioANull(io.leer("Empresa (" + j.getNombreEmpresa() + ")")),
                    vacioANull(io.leer("Representante (" + j.getNombreRepresentanteLegal() + ")")));
        }
        propietarios.actualizar(p.getIdPersona(), c);
        io.ok("Datos actualizados.");
    }

    private static String vacioANull(String s) {
        return s.isEmpty() ? null : s;
    }

    private void mostrarPersonas(List<Persona> lista) {
        io.titulo("PROPIETARIOS (" + lista.size() + ")");
        for (Persona p : lista) {
            String extra = p instanceof PersonaNatural n ? "RIF " + n.getRif() : "Rep.: " + ((PersonaJuridica) p).getNombreRepresentanteLegal();
            io.linea("  [" + p.getIdPersona() + "] " + p.getNombreCompleto() + " | " + p.getTipoPersona() + " | doc "
                    + p.getDocIdentidad() + " | tel " + p.getNroTelefono() + " | " + extra);
        }
    }

    // ================================================================== asociacion

    private void menuAsociacion() {
        io.titulo("ASOCIAR PROPIETARIO A PROPIEDAD");
        io.linea("  1) Asociar\n  2) Desasociar\n  0) Volver");
        switch (io.leerEntero("Opcion", 0, 2)) {
            case 1 -> accion(() -> {
                Persona persona = buscarOCrearPropietario();
                Propiedad prop = elegirPropiedad();
                String pct = io.leer("Porcentaje de participacion (Enter = 100)");
                BigDecimal porcentaje = pct.isEmpty() ? new BigDecimal("100") : parsePorcentaje(pct);
                asociaciones.asociar(persona.getIdPersona(), prop.getIdPropiedad(), porcentaje);
                io.ok(persona.getNombreCompleto() + " asociado a la propiedad " + prop.getIdPropiedad()
                        + ". Expediente: " + prop.getEstadoExpediente());
            });
            case 2 -> accion(() -> {
                Propiedad prop = elegirPropiedad();
                mostrarPersonas(asociaciones.propietariosDe(prop.getIdPropiedad()));
                asociaciones.desasociar(io.leer("Id del propietario a desasociar"), prop.getIdPropiedad());
                io.ok("Propietario desasociado.");
            });
            default -> { }
        }
    }

    private Persona buscarOCrearPropietario() {
        while (true) {
            String texto = io.leer("Buscar propietario (documento, nombre, RIF o empresa; Enter = registrar uno nuevo)");
            if (texto.isEmpty()) {
                return registrarPropietario();
            }
            List<Persona> encontrados = asociaciones.buscarEnCatalogo(texto);
            mostrarPersonas(encontrados);
            if (encontrados.isEmpty()) {
                io.linea("No hay resultados. Pruebe otra busqueda o deje vacio para registrarlo.");
                continue;
            }
            String id = io.leer("Id del propietario elegido (Enter = buscar otra vez)");
            if (!id.isEmpty()) {
                return propietarios.obtener(id);
            }
        }
    }

    private BigDecimal parsePorcentaje(String t) {
        try {
            return new BigDecimal(t.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new NegocioException("El porcentaje debe ser un numero.");
        }
    }

    // ================================================================== expedientes

    private void menuExpedientes() {
        Propiedad p = elegirPropiedad();
        String id = p.getIdPropiedad();
        while (true) {
            io.titulo("EXPEDIENTE DE LA PROPIEDAD " + id + " - estatus: " + expedientes.consultarEstatusExpediente(id));
            io.linea("  1) Ver documentos del expediente\n  2) Cargar documento obligatorio\n"
                    + "  3) Agregar documento opcional\n  4) Cargar acta de persona juridica\n"
                    + "  5) Auditoria documental\n  6) Validar expediente\n  0) Volver");
            switch (io.leerEntero("Opcion", 0, 6)) {
                case 1 -> accion(() -> mostrarItems(id));
                case 2 -> accion(() -> {
                    List<String> cats = List.of(DocumentoPdf.CAT_DOC_PROPIEDAD, DocumentoPdf.CAT_FICHA_CATASTRAL,
                            DocumentoPdf.CAT_IMPUESTO_MUNICIPAL);
                    String cat = cats.get(io.elegir("Documento", cats));
                    Path ruta = io.leerRuta("Ruta del PDF");
                    if (ruta != null) {
                        expedientes.cargarDocumentoPropiedad(id, cat, ruta);
                        io.ok("Documento cargado (estado: por procesar).");
                    }
                });
                case 3 -> accion(() -> {
                    String nombre = io.leer("Nombre del documento");
                    Path ruta = io.leerRuta("Ruta del PDF");
                    if (ruta != null) {
                        DocOpcional d = expedientes.agregarDocumentoOpcional(id, nombre, ruta);
                        io.ok("Documento opcional agregado con id " + d.getIdDoc() + ".");
                    }
                });
                case 4 -> accion(() -> {
                    List<Persona> duenos = asociaciones.propietariosDe(id);
                    mostrarPersonas(duenos);
                    cargarActas(io.leer("Id de la persona juridica"));
                });
                case 5 -> accion(() -> auditar(id));
                case 6 -> accion(() -> {
                    ResultadoValidacion r = expedientes.validarExpediente(id);
                    io.ok("Expediente registrado como " + r.estado() + ".");
                    r.pendientes().forEach(x -> io.linea("   - Pendiente: " + x));
                });
                default -> {
                    return;
                }
            }
        }
    }

    private void mostrarItems(String idPropiedad) {
        io.linea("  Documentos:");
        for (ItemExpediente i : expedientes.listarItems(idPropiedad)) {
            String estado = !i.cargado() ? "NO CARGADO" : i.estado() + (i.vencido() ? " (VENCIDO)" : "");
            io.linea("    - " + i.etiqueta() + ": " + estado);
        }
    }

    /** Implementa el loop "mientras existan documentos por auditar" del diagrama de secuencia. */
    private void auditar(String idPropiedad) {
        List<String> estados = List.of(DocumentoPdf.ESTADO_EN_PROCESO, DocumentoPdf.ESTADO_PROCESADO,
                DocumentoPdf.ESTADO_POR_PROCESAR, DocumentoPdf.ESTADO_RECHAZADO);
        while (true) {
            List<ItemExpediente> pendientes = expedientes.documentosPorAuditar(idPropiedad);
            if (pendientes.isEmpty()) {
                io.ok("No quedan documentos por auditar.");
                return;
            }
            io.titulo("DOCUMENTOS POR AUDITAR (" + pendientes.size() + ")");
            List<String> textos = new ArrayList<>();
            pendientes.forEach(i -> textos.add(i.etiqueta() + " [" + i.estado() + "]"));
            for (int k = 0; k < textos.size(); k++) {
                io.linea("  " + (k + 1) + ") " + textos.get(k));
            }
            int n = io.leerEntero("Documento a auditar (0 = terminar)", 0, pendientes.size());
            if (n == 0) {
                return;
            }
            ItemExpediente item = pendientes.get(n - 1);
            String nuevo = estados.get(io.elegir("Nuevo estatus", estados));
            String motivo = DocumentoPdf.ESTADO_RECHAZADO.equals(nuevo) ? io.leer("Motivo del rechazo") : "";
            accion(() -> {
                if (ItemExpediente.AMBITO_PROPIEDAD.equals(item.ambito())) {
                    expedientes.cambiarEstadoDocumento(idPropiedad, item.clave(), nuevo, motivo);
                } else {
                    expedientes.cambiarEstadoActa(item.idEntidad(), item.clave(), nuevo, motivo);
                }
                io.ok("Estatus actualizado.");
            });
        }
    }
}
