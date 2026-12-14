package com.inmobiliaria.pruebas;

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
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.excepcion.PersistenciaException;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.AuthService;
import com.inmobiliaria.service.CambiosPersona;
import com.inmobiliaria.service.CambiosPropiedad;
import com.inmobiliaria.service.ContextoAsesor;
import com.inmobiliaria.service.ExpedienteEvaluador;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.ItemExpediente;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.service.ResultadoValidacion;
import com.inmobiliaria.storage.AlmacenamientoLocal;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Prueba funcional de punta a punta SIN MySQL: servicios y dominio reales + almacenamiento de PDFs
 * real en una carpeta temporal + DAOs en memoria que imitan restricciones de la base.
 * Uso: java -cp <clases> com.inmobiliaria.pruebas.PruebaFuncional
 */
public final class PruebaFuncional {

    private static int ok = 0;
    private static final List<String> fallos = new ArrayList<>();

    private PruebaFuncional() {
    }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("inmobiliaria-prueba");
        Path raiz = tmp.resolve("storage");
        Path pdfs = Files.createDirectories(tmp.resolve("origen"));

        DaosEnMemoria mem = new DaosEnMemoria();
        AlmacenamientoLocal almacenamiento = new AlmacenamientoLocal(raiz, 1024 * 1024);
        String[] ultimaTemporal = new String[1];
        ContextoAsesor contexto = new ContextoAsesor(mem.propiedadDao, mem.personaDao);
        AuthService auth = new AuthService(mem.asesorDao, contexto,
                (asesor, temporal) -> ultimaTemporal[0] = temporal, mem.transaccion);
        ExpedienteEvaluador evaluador = new ExpedienteEvaluador(mem.propiedadDao);
        PropiedadService propiedades = new PropiedadService(auth, mem.propiedadDao, mem.documentoDao, almacenamiento, mem.transaccion);
        PropietarioService propietarios = new PropietarioService(auth, mem.personaDao, mem.documentoDao, almacenamiento, mem.transaccion);
        AsociacionService asociaciones = new AsociacionService(auth, mem.personaDao, propietarios, evaluador, mem.transaccion);
        ExpedienteService expedientes = new ExpedienteService(auth, mem.documentoDao, mem.personaDao, almacenamiento, evaluador, mem.transaccion);

        Path pdfValido = pdf(pdfs, "valido.pdf", "%PDF-1.4\n1 0 obj<<>>endobj\n%%EOF\n");

        // ---------------------------------------------------------------- 1. sesion y seguridad
        System.out.println("\n-- Sesion y seguridad");
        lanza("sin sesion no se pueden listar propiedades", NegocioException.class, propiedades::listarMisPropiedades);
        lanza("contrasena corta rechazada", NegocioException.class,
                () -> auth.registrarAsesor("Ana", "Perez", "ana@mail.com", "corta", "0414-1234567"));
        lanza("correo invalido rechazado", NegocioException.class,
                () -> auth.registrarAsesor("Ana", "Perez", "no-es-correo", "ClaveSegura1", "0414-1234567"));
        Asesor ana = auth.registrarAsesor("Ana", "Perez", "Ana@Mail.com", "ClaveSegura1", "0414-1234567");
        check("asesor registrado con id", !ana.getIdAsesor().isBlank());
        check("la contrasena se guarda como hash PBKDF2", ana.getContrasena().startsWith("pbkdf2$")
                && !ana.getContrasena().contains("ClaveSegura1"));
        lanza("correo duplicado rechazado", NegocioException.class,
                () -> auth.registrarAsesor("Otra", "Persona", "ana@mail.com", "ClaveSegura1", "0414-1234567"));
        lanza("login con clave incorrecta falla", NegocioException.class, () -> auth.login("ana@mail.com", "mala"));
        lanza("login con correo inexistente falla (mismo error)", NegocioException.class, () -> auth.login("x@y.com", "ClaveSegura1"));
        Asesor sesion = auth.login("ANA@mail.com", "ClaveSegura1");
        check("login correcto deja la sesion activa", auth.estaAutenticado() && sesion.estaAutenticado());
        lanza("reestablecer con correo inexistente falla", NegocioException.class, () -> auth.reestablecerContrasenia("nadie@mail.com"));
        auth.reestablecerContrasenia("ana@mail.com");
        check("reestablecer genera temporal y cierra la sesion", ultimaTemporal[0] != null && !auth.estaAutenticado());
        lanza("la clave anterior ya no sirve", NegocioException.class, () -> auth.login("ana@mail.com", "ClaveSegura1"));
        auth.login("ana@mail.com", ultimaTemporal[0]);
        lanza("cambiar contrasena con la actual incorrecta falla", NegocioException.class, () -> auth.cambiarContrasena("xxxx", "NuevaClave99"));
        auth.cambiarContrasena(ultimaTemporal[0], "NuevaClave99");
        auth.logout();
        sesion = auth.login("ana@mail.com", "NuevaClave99");
        check("login con la contrasena nueva", auth.estaAutenticado());
        lanza("el dominio exige sesion (Asesor sin login)", IllegalStateException.class,
                () -> new Asesor().agregarPropiedad(new Casa()));

        // ---------------------------------------------------------------- 2. propiedades
        System.out.println("\n-- Propiedades");
        Casa casa = new Casa();
        llenar(casa, "venta", "250,50", 120000);
        casa.setTipoDeCasa("quinta");
        casa.setUrbanizacionCerrada(true);
        propiedades.registrar(casa);
        check("casa registrada (id, operacion normalizada, mts2 normalizado)", !casa.getIdPropiedad().isBlank()
                && casa.getTipoOperacion().equals("VENTA") && casa.getMts2().equals("250.5"));
        check("la casa nueva queda con expediente PENDIENTE", casa.getEstadoExpediente().equals("PENDIENTE"));

        Apartamento apto = new Apartamento();
        llenar(apto, "Alquiler", "85", 900);
        apto.setTipoApto("duplex");
        apto.setPiso("5");
        apto.setNroApto("5-B");
        apto.setPuestosEstacionamiento(2);
        propiedades.registrar(apto);
        Oficina ofi = new Oficina();
        llenar(ofi, "venta", "60", 80000);
        ofi.setTipoEdificacion("torre");
        propiedades.registrar(ofi);
        Terreno ter = new Terreno();
        llenar(ter, "venta", "1000", 50000);
        ter.setVarUrbanaTerreno("R3");
        ter.setTopografia("plano");
        propiedades.registrar(ter);
        LocalComercial loc = new LocalComercial();
        llenar(loc, "alquiler", "40", 700);
        loc.setUbicacionLocal("planta baja C.C. Sol");
        propiedades.registrar(loc);
        check("las 5 propiedades quedan en la coleccion del asesor", propiedades.listarMisPropiedades().size() == 5
                && sesion.getPropiedades().size() == 5);

        Casa mala = new Casa();
        llenar(mala, "regalo", "100", 1);
        mala.setTipoDeCasa("x");
        lanza("tipo de operacion invalido rechazado", NegocioException.class, () -> propiedades.registrar(mala));
        Casa sinTipo = new Casa();
        llenar(sinTipo, "venta", "100", 1);
        lanza("casa sin tipoDeCasa rechazada", NegocioException.class, () -> propiedades.registrar(sinTipo));
        Casa mtsMalos = new Casa();
        llenar(mtsMalos, "venta", "abc", 1);
        mtsMalos.setTipoDeCasa("x");
        lanza("metros cuadrados no numericos rechazados", NegocioException.class, () -> propiedades.registrar(mtsMalos));
        Casa negativa = new Casa();
        llenar(negativa, "venta", "100", -5);
        negativa.setTipoDeCasa("x");
        lanza("precio negativo rechazado", NegocioException.class, () -> propiedades.registrar(negativa));
        check("las propiedades invalidas no se guardaron", propiedades.listarMisPropiedades().size() == 5);
        propiedades.cambiarEstado(casa.getIdPropiedad(), "disponible");
        check("cambiar estado de la propiedad", casa.getEstado().equals("DISPONIBLE")
                && mem.propiedades.get(casa.getIdPropiedad()).getEstado().equals("DISPONIBLE"));
        lanza("estado invalido rechazado", NegocioException.class, () -> propiedades.cambiarEstado(casa.getIdPropiedad(), "inexistente"));

        // Edicion de propiedades (datos generales, especificos, validacion y cambio de tipo)
        propiedades.actualizar(casa.getIdPropiedad(), new CambiosPropiedad(
                null, "alquiler", "265,75", 135000.0, "Av. Libertador #12", "Casa remodelada", "RESERVADA",
                false, "Townhouse", null, null, null, null, null, null, null, null, null, null));
        Casa casaEnBase = (Casa) mem.propiedades.get(casa.getIdPropiedad());
        check("actualizar datos generales y especificos de propiedad (memoria y base)",
                casa.getTipoOperacion().equals("ALQUILER") && casa.getMts2().equals("265.75")
                        && casa.getPrecio() == 135000.0 && casa.getDireccion().equals("Av. Libertador #12")
                        && casa.getDescripcion().equals("Casa remodelada") && casa.getEstado().equals("RESERVADA")
                        && casa.getTipoDeCasa().equals("Townhouse") && !casa.isUrbanizacionCerrada()
                        && casaEnBase.getDireccion().equals("Av. Libertador #12")
                        && casaEnBase.getTipoDeCasa().equals("Townhouse") && !casaEnBase.isUrbanizacionCerrada());
        lanza("actualizacion invalida de propiedad rechazada", NegocioException.class,
                () -> propiedades.actualizar(casa.getIdPropiedad(), new CambiosPropiedad(
                        null, null, "no-num", null, null, null, null,
                        null, null, null, null, null, null, null, null, null, null, null, null)));
        check("la actualizacion invalida no altero la propiedad", casa.getMts2().equals("265.75"));

        Propiedad locConvertido = propiedades.actualizar(loc.getIdPropiedad(), new CambiosPropiedad(
                "OFICINA", "VENTA", "45", 55000.0, "Torre Centro Piso 3", "Oficina remodelada", "DISPONIBLE",
                null, null, null, null, null, 2, null, "Torre Empresarial", true, null, null, null));
        check("cambiar tipo de propiedad en edicion actualiza memoria y base",
                locConvertido instanceof Oficina ofiNueva
                        && ofiNueva.getTipoEdificacion().equals("Torre Empresarial")
                        && ofiNueva.getPuestosEstacionamiento() == 2 && ofiNueva.isControlDeAcesso()
                        && mem.propiedades.get(loc.getIdPropiedad()) instanceof Oficina
                        && propiedades.listarMisPropiedades().size() == 5);
        // Devolver casa a VENTA/DISPONIBLE para continuar el flujo
        propiedades.actualizar(casa.getIdPropiedad(), new CambiosPropiedad(
                null, "VENTA", null, null, null, null, "DISPONIBLE",
                null, null, null, null, null, null, null, null, null, null, null, null));

        // ---------------------------------------------------------------- 3. propietarios
        System.out.println("\n-- Propietarios");
        Persona pn = propietarios.nuevoPropietario("natural");
        check("registrarPropietario('natural') crea PersonaNatural", pn instanceof PersonaNatural);
        lanza("tipo de persona invalido rechazado", NegocioException.class, () -> propietarios.nuevoPropietario("robot"));
        PersonaNatural juan = (PersonaNatural) pn;
        juan.setNombres("Juan");
        juan.setApellidos("Gomez");
        juan.setRif("V-12345678-0");
        juan.setDocIdentidad("12345678");
        juan.setNroTelefono("abc");
        lanza("telefono invalido rechazado", NegocioException.class, () -> propietarios.registrar(juan));
        juan.setNroTelefono("0412-5551234");
        propietarios.registrar(juan);
        check("propietario natural registrado y en memoria", !juan.getIdPersona().isBlank() && sesion.getPropietarios().contains(juan));

        PersonaNatural dup = (PersonaNatural) propietarios.nuevoPropietario("Natural");
        dup.setNombres("Otro");
        dup.setApellidos("Tipo");
        dup.setRif("V-99999999-9");
        dup.setDocIdentidad("12345678");
        dup.setNroTelefono("0412-5551234");
        lanza("documento de identidad duplicado rechazado", NegocioException.class, () -> propietarios.registrar(dup));

        PersonaJuridica empresa = (PersonaJuridica) propietarios.nuevoPropietario("Jurídica");
        empresa.setNombreEmpresa("Inversiones Sol C.A.");
        empresa.setNombreRepresentanteLegal("Maria Lopez");
        empresa.setDocIdentidad("J-30111222-3");
        empresa.setNroTelefono("0212-5559999");
        propietarios.registrar(empresa);
        check("propietario juridico registrado", !empresa.getIdPersona().isBlank());

        propietarios.actualizar(juan.getIdPersona(), new CambiosPersona(null, "0414-7778888", null, null, null, null, null));
        check("actualizar telefono (memoria y base)", juan.getNroTelefono().equals("0414-7778888")
                && mem.personas.get(juan.getIdPersona()).getNroTelefono().equals("0414-7778888"));
        lanza("actualizacion invalida rechazada", NegocioException.class,
                () -> propietarios.actualizar(juan.getIdPersona(), new CambiosPersona(null, "x", null, null, null, null, null)));
        check("la actualizacion invalida no altero el objeto", juan.getNroTelefono().equals("0414-7778888"));
        check("catalogo: busqueda por nombre y empresa", propietarios.buscar("gomez").size() == 1
                && propietarios.buscar("sol c.a").size() == 1);

        // ---------------------------------------------------------------- 4. asociacion
        System.out.println("\n-- Asociacion propietario-propiedad");
        String idCasa = casa.getIdPropiedad();
        asociaciones.asociar(juan.getIdPersona(), idCasa, new BigDecimal("60"));
        asociaciones.asociar(empresa.getIdPersona(), idCasa, new BigDecimal("40"));
        check("asociacion reflejada en base y en memoria", mem.asociaciones.get(juan.getIdPersona()).containsKey(idCasa)
                && juan.getInmueblesAsociados().contains(casa) && empresa.getInmueblesAsociados().contains(casa));
        lanza("asociar dos veces el mismo propietario falla", NegocioException.class,
                () -> asociaciones.asociar(juan.getIdPersona(), idCasa, new BigDecimal("1")));
        PersonaNatural ter3 = nueva(propietarios, "33333333", "V-33333333-3", "Tercero");
        lanza("participacion total > 100% rechazada", NegocioException.class,
                () -> asociaciones.asociar(ter3.getIdPersona(), idCasa, new BigDecimal("10")));
        lanza("no se puede asociar a una propiedad ajena/inexistente", NegocioException.class,
                () -> asociaciones.asociar(ter3.getIdPersona(), "9999", new BigDecimal("10")));
        check("con documentos faltantes el expediente sigue PENDIENTE", expedientes.consultarEstatusExpediente(idCasa).equals("PENDIENTE"));

        // ---------------------------------------------------------------- 5. documentos
        System.out.println("\n-- Carga de PDFs");
        Path txt = pdfs.resolve("nota.txt");
        Files.writeString(txt, "no soy pdf");
        Path falso = pdf(pdfs, "falso.pdf", "esto no es un pdf real");
        Path vacio = pdf(pdfs, "vacio.pdf", "");
        Path grande = pdfs.resolve("grande.pdf");
        Files.write(grande, ("%PDF-1.4" + "x".repeat(2 * 1024 * 1024)).getBytes(StandardCharsets.ISO_8859_1));
        lanza("extension distinta de .pdf rechazada", NegocioException.class,
                () -> expedientes.cargarDocumentoPropiedad(idCasa, "DOC_PROPIEDAD", txt));
        lanza("archivo con extension .pdf pero cabecera falsa rechazado", NegocioException.class,
                () -> expedientes.cargarDocumentoPropiedad(idCasa, "DOC_PROPIEDAD", falso));
        lanza("PDF vacio rechazado", NegocioException.class, () -> expedientes.cargarDocumentoPropiedad(idCasa, "DOC_PROPIEDAD", vacio));
        lanza("PDF sobre el tamano maximo rechazado", NegocioException.class,
                () -> expedientes.cargarDocumentoPropiedad(idCasa, "DOC_PROPIEDAD", grande));
        lanza("categoria desconocida rechazada", NegocioException.class,
                () -> expedientes.cargarDocumentoPropiedad(idCasa, "OTRA", pdfValido));
        lanza("archivo inexistente rechazado", NegocioException.class,
                () -> expedientes.cargarDocumentoPropiedad(idCasa, "DOC_PROPIEDAD", pdfs.resolve("no-existe.pdf")));
        check("los rechazos no dejaron archivos en la carpeta", contarArchivos(raiz) == 0);
        lanza("subcarpeta con '..' rechazada (path traversal)", IllegalArgumentException.class,
                () -> almacenamiento.guardar(pdfValido, "../fuera"));

        DocumentoPdf dp = expedientes.cargarDocumentoPropiedad(idCasa, "DOC_PROPIEDAD", pdfValido);
        expedientes.cargarDocumentoPropiedad(idCasa, "ficha catastral", pdfValido);
        expedientes.cargarDocumentoPropiedad(idCasa, "IMPUESTO_MUNICIPAL", pdfValido);
        check("3 PDFs guardados con nombre UUID dentro de propiedades/{id}", contarArchivos(raiz.resolve("propiedades").resolve(idCasa)) == 3
                && dp.getRutaArchivo().startsWith("propiedades/" + idCasa + "/") && dp.getNombreArchivo().endsWith(".pdf")
                && dp.getHashSha256().length() == 64);
        check("el PDF original no se movio ni se modifico", Files.exists(pdfValido));
        check("documentos nuevos quedan POR_PROCESAR", casa.getDocPropiedad().getEstado().equals("POR_PROCESAR")
                && !casa.verificarDocumentosCompletos());

        // ---------------------------------------------------------------- 6. fallo de BD -> sin huerfanos
        System.out.println("\n-- Consistencia archivo/base de datos");
        int antes = contarArchivos(raiz);
        mem.fallarProximoRegistroDocumento = true;
        lanza("si falla la base de datos se propaga el error", PersistenciaException.class,
                () -> expedientes.cargarDocumentoPropiedad(idCasa, "FICHA_CATASTRAL", pdfValido));
        check("y el archivo copiado se borra (sin huerfanos)", contarArchivos(raiz) == antes);

        // ---------------------------------------------------------------- 7. actas y auditoria
        System.out.println("\n-- Actas de persona juridica y auditoria documental");
        lanza("acta con fecha de vencimiento pasada rechazada", NegocioException.class,
                () -> expedientes.cargarActa(empresa.getIdPersona(), "ACTA_CONJUNTIVA", pdfValido, "2020-01-01"));
        lanza("fecha de vencimiento mal formada rechazada", NegocioException.class,
                () -> expedientes.cargarActa(empresa.getIdPersona(), "ACTA_CONJUNTIVA", pdfValido, "31/12/2030"));
        lanza("actas solo para personas juridicas", NegocioException.class,
                () -> expedientes.cargarActa(juan.getIdPersona(), "ACTA_CONJUNTIVA", pdfValido, ""));
        String futuro = LocalDate.now().plusYears(1).toString();
        expedientes.cargarActa(empresa.getIdPersona(), "ACTA_CONJUNTIVA", pdfValido, futuro);
        expedientes.cargarActa(empresa.getIdPersona(), "ACTA_ASAMBLEAS", pdfValido, "");
        check("actas guardadas en personas/{id}", contarArchivos(raiz.resolve("personas").resolve(empresa.getIdPersona())) == 2);

        DocOpcional opc = expedientes.agregarDocumentoOpcional(idCasa, "Planos", pdfValido);
        check("documento opcional agregado a la coleccion documentosOp", casa.getDocumentosOp().containsKey(opc.getIdDoc())
                && opc.getEstado().equals("POR_PROCESAR"));

        List<ItemExpediente> porAuditar = expedientes.documentosPorAuditar(idCasa);
        check("por auditar: 3 obligatorios + 1 opcional + 2 actas = 6", porAuditar.size() == 6);

        ResultadoValidacion r1 = expedientes.validarExpediente(idCasa);
        check("validar con documentos sin procesar => PENDIENTE y lista que falta", !r1.completo() && !r1.pendientes().isEmpty());

        // Loop de auditoria como en el diagrama: por procesar -> en proceso -> procesado
        for (ItemExpediente it : expedientes.documentosPorAuditar(idCasa)) {
            cambiar(expedientes, idCasa, it, "en proceso");
        }
        check("todos pasaron a EN_PROCESO", expedientes.documentosPorAuditar(idCasa).stream().allMatch(i -> i.estado().equals("EN_PROCESO")));
        check("y EN_PROCESO todavia no cuenta como valido", !expedientes.validarExpediente(idCasa).completo());
        lanza("estado inexistente rechazado", NegocioException.class,
                () -> expedientes.cambiarEstadoDocumento(idCasa, "DOC_PROPIEDAD", "casi listo", ""));
        // se procesa todo salvo el acta de asambleas -> sigue pendiente
        for (ItemExpediente it : expedientes.documentosPorAuditar(idCasa)) {
            if (!it.clave().equals("ACTA_ASAMBLEAS")) {
                cambiar(expedientes, idCasa, it, "procesado");
            }
        }
        ResultadoValidacion r2 = expedientes.validarExpediente(idCasa);
        check("falta un acta por procesar => PENDIENTE y lo indica", !r2.completo()
                && r2.pendientes().stream().anyMatch(s -> s.contains("Acta de asambleas")));
        expedientes.cambiarEstadoActa(empresa.getIdPersona(), "ACTA_ASAMBLEAS", "procesado", "");
        check("al procesar la ultima acta el expediente pasa a COMPLETO automaticamente",
                expedientes.consultarEstatusExpediente(idCasa).equals("COMPLETO")
                        && mem.propiedades.get(idCasa).getEstadoExpediente().equals("COMPLETO"));
        check("no quedan documentos por auditar", expedientes.documentosPorAuditar(idCasa).isEmpty());
        check("Asesor.validarExpedienteCompleto coincide con el estado registrado", sesion.validarExpedienteCompleto(casa));
        check("persona juridica: verificarActasVigentes()", empresa.verificarActasVigentes());

        System.out.println("\n-- Persistencia: recargar todo desde la 'base' reproduce el mismo estado");
        auth.recargarContexto();
        Propiedad casaRec = sesion.buscarPropiedadPorId(idCasa).orElseThrow();
        check("tras recargar: expediente COMPLETO y 3 documentos procesados", casaRec.getEstadoExpediente().equals("COMPLETO")
                && casaRec.verificarDocumentosCompletos() && casaRec != casa);
        check("tras recargar: opcional y estado se conservan", casaRec.getDocumentosOp().get(opc.getIdDoc()).getEstado().equals("PROCESADO"));
        PersonaJuridica empresaRec = (PersonaJuridica) sesion.buscarPropietarioPorId(empresa.getIdPersona()).orElseThrow();
        check("tras recargar: actas vigentes y vinculo con la casa", empresaRec.verificarActasVigentes()
                && empresaRec.getInmueblesAsociados().contains(casaRec));

        System.out.println("\n-- Rechazo, reemplazo y vencimiento");
        expedientes.cambiarEstadoDocumento(idCasa, "FICHA_CATASTRAL", "rechazado", "ilegible");
        check("rechazar un documento deja el expediente PENDIENTE", expedientes.consultarEstatusExpediente(idCasa).equals("PENDIENTE")
                && sesion.buscarPropiedadPorId(idCasa).orElseThrow().getFichaCatastral().getMotivoRechazo().equals("ilegible"));
        int archivosAntes = contarArchivos(raiz.resolve("propiedades").resolve(idCasa));
        expedientes.cargarDocumentoPropiedad(idCasa, "FICHA_CATASTRAL", pdfValido);
        check("reemplazar conserva la version anterior (historial) y reinicia el estado",
                contarArchivos(raiz.resolve("propiedades").resolve(idCasa)) == archivosAntes + 1
                        && sesion.buscarPropiedadPorId(idCasa).orElseThrow().getFichaCatastral().getEstado().equals("POR_PROCESAR")
                        && mem.filasDocumentos.stream().filter(f -> f.idPropiedad != null && f.idPropiedad.equals(idCasa)
                        && f.doc.getCategoria().equals("FICHA_CATASTRAL") && f.vigente).count() == 1);
        expedientes.cambiarEstadoDocumento(idCasa, "FICHA_CATASTRAL", "procesado", "");
        check("procesar el reemplazo vuelve a dejarlo COMPLETO", expedientes.consultarEstatusExpediente(idCasa).equals("COMPLETO"));
        propiedades.actualizar(idCasa, new CambiosPropiedad(
                null, null, null, 142500.0, "Av. Libertador #12-A", null, null,
                null, null, null, null, null, null, null, null, null, null, null, null));
        check("editar propiedad con expediente COMPLETO conserva estadoExpediente y documentos",
                expedientes.consultarEstatusExpediente(idCasa).equals("COMPLETO")
                        && propiedades.obtener(idCasa).verificarDocumentosCompletos()
                        && propiedades.obtener(idCasa).getPrecio() == 142500.0);
        DocumentoPdf vencido = new DocumentoPdf();
        vencido.setRutaArchivo("x/y.pdf");
        vencido.setEstado("PROCESADO");
        vencido.setFechaVencimiento(LocalDate.now().minusDays(1).toString());
        check("un documento procesado pero vencido NO es vigente", vencido.estaProcesado() && vencido.estaVencido() && !vencido.estaVigente());
        lanza("cambiar estado de un documento no cargado falla", NegocioException.class,
                () -> expedientes.cambiarEstadoDocumento(idCasa, "IMPUESTO_MUNICIPAL_X", "procesado", ""));

        // ---------------------------------------------------------------- 8. segundo asesor
        System.out.println("\n-- Aislamiento entre asesores");
        auth.logout();
        auth.registrarAsesor("Luis", "Diaz", "luis@mail.com", "OtraClave123", "0416-0001111");
        auth.login("luis@mail.com", "OtraClave123");
        lanza("otro asesor no puede editar la propiedad ajena", NegocioException.class,
                () -> propiedades.actualizar(idCasa, CambiosPropiedad.vacio()));
        lanza("otro asesor no puede eliminar la propiedad ajena", NegocioException.class, () -> propiedades.eliminar(idCasa));
        lanza("otro asesor no puede cargar documentos en propiedad ajena", NegocioException.class,
                () -> expedientes.cargarDocumentoPropiedad(idCasa, "DOC_PROPIEDAD", pdfValido));
        check("el catalogo de propietarios si es global", propietarios.buscar("gomez").size() == 1);
        auth.logout();
        sesion = auth.login("ana@mail.com", "NuevaClave99");

        // ---------------------------------------------------------------- 9. eliminar propietario / propiedad
        System.out.println("\n-- Eliminacion con integridad");
        String idJuan = juan.getIdPersona();
        Persona juanActual = propietarios.obtener(idJuan);
        lanza("no se elimina un propietario con inmuebles asociados", NegocioException.class, () -> propietarios.eliminar(idJuan));
        asociaciones.desasociar(idJuan, idCasa);
        check("desasociar actualiza expediente (queda con una sola participacion) y memoria",
                !juanActual.getInmueblesAsociados().contains(sesion.buscarPropiedadPorId(idCasa).orElseThrow())
                        && mem.asociaciones.get(idJuan).isEmpty());
        propietarios.eliminar(idJuan);
        check("propietario sin inmuebles eliminado de base y memoria", !mem.personas.containsKey(idJuan)
                && sesion.buscarPropietarioPorId(idJuan).isEmpty());

        lanza("propietario juridico con inmuebles no se elimina", NegocioException.class,
                () -> propietarios.eliminar(empresa.getIdPersona()));
        Path carpetaCasa = raiz.resolve("propiedades").resolve(idCasa);
        check("antes de borrar existe la carpeta de PDFs de la casa", Files.isDirectory(carpetaCasa));
        propiedades.eliminar(idCasa);
        check("propiedad eliminada de base, memoria y disco (sus PDFs)", !mem.propiedades.containsKey(idCasa)
                && sesion.buscarPropiedadPorId(idCasa).isEmpty() && !Files.exists(carpetaCasa)
                && mem.filasDocumentos.stream().noneMatch(f -> idCasa.equals(f.idPropiedad)));
        check("la persona juridica ya no tiene inmuebles", sesion.buscarPropietarioPorId(empresa.getIdPersona()).orElseThrow()
                .getInmueblesAsociados().isEmpty());
        Path carpetaEmpresa = raiz.resolve("personas").resolve(empresa.getIdPersona());
        propietarios.eliminar(empresa.getIdPersona());
        check("persona juridica eliminada junto con sus actas (filas y archivos)", !mem.personas.containsKey(empresa.getIdPersona())
                && !Files.exists(carpetaEmpresa) && mem.filasDocumentos.stream().noneMatch(f -> f.idPersona != null));
        propiedades.eliminar(apto.getIdPropiedad());
        propiedades.eliminar(ofi.getIdPropiedad());
        propiedades.eliminar(ter.getIdPropiedad());
        propiedades.eliminar(loc.getIdPropiedad());
        check("eliminar propiedades de los 5 tipos funciona", propiedades.listarMisPropiedades().isEmpty() && mem.propiedades.isEmpty());

        // ---------------------------------------------------------------- resumen
        borrarRecursivo(tmp);
        System.out.println("\n==============================================");
        System.out.println("Verificaciones correctas: " + ok);
        System.out.println("Verificaciones fallidas : " + fallos.size());
        fallos.forEach(f -> System.out.println("  FALLO: " + f));
        System.exit(fallos.isEmpty() ? 0 : 1);
    }

    // ------------------------------------------------------------------ helpers

    private static void llenar(Propiedad p, String operacion, String mts2, double precio) {
        p.setTipoOperacion(operacion);
        p.setMts2(mts2);
        p.setPrecio(precio);
        p.setDireccion("Av. Principal, sector " + p.getTipoPropiedad());
        p.setDescripcion("Prueba");
    }

    private static PersonaNatural nueva(PropietarioService s, String doc, String rif, String nombre) {
        PersonaNatural n = (PersonaNatural) s.nuevoPropietario("Natural");
        n.setNombres(nombre);
        n.setApellidos("Prueba");
        n.setRif(rif);
        n.setDocIdentidad(doc);
        n.setNroTelefono("0412-1234567");
        s.registrar(n);
        return n;
    }

    private static void cambiar(ExpedienteService e, String idPropiedad, ItemExpediente it, String estado) {
        if (ItemExpediente.AMBITO_PROPIEDAD.equals(it.ambito())) {
            e.cambiarEstadoDocumento(idPropiedad, it.clave(), estado, "");
        } else {
            e.cambiarEstadoActa(it.idEntidad(), it.clave(), estado, "");
        }
    }

    private static Path pdf(Path dir, String nombre, String contenido) throws IOException {
        Path p = dir.resolve(nombre);
        Files.write(p, contenido.getBytes(StandardCharsets.ISO_8859_1));
        return p;
    }

    private static int contarArchivos(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return 0;
        }
        try (Stream<Path> s = Files.walk(dir)) {
            return (int) s.filter(Files::isRegularFile).count();
        }
    }

    private static void borrarRecursivo(Path dir) throws IOException {
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    private static void check(String descripcion, boolean condicion) {
        if (condicion) {
            ok++;
            System.out.println("  ok   " + descripcion);
        } else {
            fallos.add(descripcion);
            System.out.println("  FALLA " + descripcion);
        }
    }

    private static void lanza(String descripcion, Class<? extends Throwable> esperada, Runnable accion) {
        try {
            accion.run();
            fallos.add(descripcion + " (no lanzo excepcion)");
            System.out.println("  FALLA " + descripcion + " (no lanzo excepcion)");
        } catch (Throwable t) {
            if (esperada.isInstance(t)) {
                ok++;
                System.out.println("  ok   " + descripcion);
            } else {
                fallos.add(descripcion + " (lanzo " + t + ")");
                System.out.println("  FALLA " + descripcion + " (lanzo " + t + ")");
            }
        }
    }
}
