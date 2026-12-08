package com.inmobiliaria.pruebas;

import com.inmobiliaria.dominio.Apartamento;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Casa;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.AuthService;
import com.inmobiliaria.service.ContextoAsesor;
import com.inmobiliaria.service.ExpedienteEvaluador;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.storage.AlmacenamientoLocal;
import com.inmobiliaria.ui.swing.DialogosUI;
import com.inmobiliaria.ui.swing.TemaUI;
import com.inmobiliaria.ui.swing.VentanaPrincipal;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.SwingUtilities;

/**
 * Permite probar toda la interfaz grafica Swing sin instalar MySQL, usando DaosEnMemoria
 * y una carpeta temporal de PDFs, con un asesor y datos de ejemplo precargados.
 */
public final class PruebaVisualSinMySQL {

    private PruebaVisualSinMySQL() {
    }

    public static void main(String[] args) throws Exception {
        TemaUI.inicializarLookAndFeel();
        Path tmp = Files.createTempDirectory("inmobiliaria_ui_demo");
        DaosEnMemoria m = new DaosEnMemoria();
        AlmacenamientoLocal alm = new AlmacenamientoLocal(tmp, 25L * 1024 * 1024);

        ContextoAsesor ctx = new ContextoAsesor(m.propiedadDao, m.personaDao);
        AuthService auth = new AuthService(m.asesorDao, ctx, DialogosUI.notificadorDialogo(null), m.transaccion);
        ExpedienteEvaluador ev = new ExpedienteEvaluador(m.propiedadDao);
        PropiedadService props = new PropiedadService(auth, m.propiedadDao, m.documentoDao, alm, m.transaccion);
        PropietarioService pros = new PropietarioService(auth, m.personaDao, m.documentoDao, alm, m.transaccion);
        AsociacionService asoc = new AsociacionService(auth, m.personaDao, pros, ev, m.transaccion);
        ExpedienteService exp = new ExpedienteService(auth, m.documentoDao, m.personaDao, alm, ev, m.transaccion);

        // Datos iniciales de demostracion
        Asesor demo = auth.registrarAsesor("Maria", "Rodriguez", "asesor@demo.com", "Demo12345", "0414-0000000");
        auth.login(demo.getCorreo(), "Demo12345");

        Casa casa = new Casa();
        casa.setTipoOperacion("VENTA");
        casa.setEstado("DISPONIBLE");
        casa.setMts2("240");
        casa.setPrecio(145000);
        casa.setDireccion("Av. Principal de Los Palos Grandes, Qta. Sol");
        casa.setDescripcion("Quinta remodelada de 2 niveles con jardin.");
        casa.setTipoDeCasa("Quinta");
        casa.setUrbanizacionCerrada(true);
        props.registrar(casa);

        Apartamento apto = new Apartamento();
        apto.setTipoOperacion("ALQUILER");
        apto.setEstado("EN_REVISION");
        apto.setMts2("98");
        apto.setPrecio(850);
        apto.setDireccion("Res. Altamira Plaza, Torre B");
        apto.setTipoApto("Estudio");
        apto.setPiso("4");
        apto.setNroApto("4-B");
        apto.setPuestosEstacionamiento(2);
        apto.setTieneMaletero(true);
        props.registrar(apto);

        PersonaNatural nat = (PersonaNatural) pros.nuevoPropietario("Natural");
        nat.setNombres("Carlos");
        nat.setApellidos("Mendoza");
        nat.setDocIdentidad("V-18456123");
        nat.setRif("V-18456123-0");
        nat.setNroTelefono("0412-5559876");
        pros.registrar(nat);

        PersonaJuridica jur = (PersonaJuridica) pros.nuevoPropietario("Juridica");
        jur.setNombreEmpresa("Inversiones Horizonte C.A.");
        jur.setNombreRepresentanteLegal("Elena Gomez");
        jur.setDocIdentidad("J-30987654-1");
        jur.setNroTelefono("0212-9991122");
        pros.registrar(jur);

        asoc.asociar(nat.getIdPersona(), casa.getIdPropiedad(), null);
        auth.logout();

        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal v = new VentanaPrincipal(auth, props, pros, asoc, exp, alm);
            v.setTitle("InmoControl - Modo Demo (Login: asesor@demo.com / Demo12345)");
            v.setVisible(true);
        });
    }
}
