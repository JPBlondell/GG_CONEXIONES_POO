package com.inmobiliaria;

import com.inmobiliaria.config.AppConfig;
import com.inmobiliaria.dao.jdbc.AsesorDaoJdbc;
import com.inmobiliaria.dao.jdbc.ConexionJdbc;
import com.inmobiliaria.dao.jdbc.DocumentoDaoJdbc;
import com.inmobiliaria.dao.jdbc.PersonaDaoJdbc;
import com.inmobiliaria.dao.jdbc.PropiedadDaoJdbc;
import com.inmobiliaria.excepcion.PersistenciaException;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.AuthService;
import com.inmobiliaria.service.ContextoAsesor;
import com.inmobiliaria.service.ExpedienteEvaluador;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.NotificadorConsola;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import com.inmobiliaria.storage.AlmacenamientoLocal;
import com.inmobiliaria.ui.ConsolaApp;
import com.inmobiliaria.ui.swing.DialogosUI;
import com.inmobiliaria.ui.swing.TemaUI;
import com.inmobiliaria.ui.swing.VentanaPrincipal;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Raiz de composicion: inicia la interfaz grafica Swing (o --consola si se solicita). */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        boolean modoConsola = args != null && java.util.Arrays.asList(args).contains("--consola");
        if (!modoConsola) {
            TemaUI.inicializarLookAndFeel();
        }

        AppConfig config = AppConfig.cargar();
        ConexionJdbc db = new ConexionJdbc(config);
        try {
            db.probarConexion();
        } catch (PersistenciaException e) {
            String msg = e.getMessage() + "Carpeta de PDFs configurada: " + config.storageRoot();
            System.err.println("[ERROR] " + msg);
            if (!modoConsola) {
                JOptionPane.showMessageDialog(null, msg, "Error de conexion a MySQL", JOptionPane.ERROR_MESSAGE);
            }
            System.exit(1);
        }

        AlmacenamientoDocumentos almacenamiento = new AlmacenamientoLocal(config.storageRoot(), config.maxPdfBytes());

        DocumentoDaoJdbc documentoDao = new DocumentoDaoJdbc(db);
        PersonaDaoJdbc personaDao = new PersonaDaoJdbc(db, documentoDao);
        PropiedadDaoJdbc propiedadDao = new PropiedadDaoJdbc(db, documentoDao);
        AsesorDaoJdbc asesorDao = new AsesorDaoJdbc(db);

        ContextoAsesor contexto = new ContextoAsesor(propiedadDao, personaDao);
        ExpedienteEvaluador evaluador = new ExpedienteEvaluador(propiedadDao);

        if (modoConsola) {
            AuthService auth = new AuthService(asesorDao, contexto, new NotificadorConsola(), db);
            PropiedadService propiedades = new PropiedadService(auth, propiedadDao, documentoDao, almacenamiento, db);
            PropietarioService propietarios = new PropietarioService(auth, personaDao, documentoDao, almacenamiento, db);
            AsociacionService asociaciones = new AsociacionService(auth, personaDao, propietarios, evaluador, db);
            ExpedienteService expedientes = new ExpedienteService(auth, documentoDao, personaDao, almacenamiento,
                    evaluador, db);
            System.out.println("Conectado a MySQL. Carpeta de PDFs: " + config.storageRoot());
            new ConsolaApp(auth, propiedades, propietarios, asociaciones, expedientes).ejecutar();
            return;
        }

        SwingUtilities.invokeLater(() -> {
            AuthService auth = new AuthService(asesorDao, contexto, DialogosUI.notificadorDialogo(null), db);
            PropiedadService propiedades = new PropiedadService(auth, propiedadDao, documentoDao, almacenamiento, db);
            PropietarioService propietarios = new PropietarioService(auth, personaDao, documentoDao, almacenamiento, db);
            AsociacionService asociaciones = new AsociacionService(auth, personaDao, propietarios, evaluador, db);
            ExpedienteService expedientes = new ExpedienteService(auth, documentoDao, personaDao, almacenamiento,
                    evaluador, db);

            VentanaPrincipal ventana = new VentanaPrincipal(auth, propiedades, propietarios,
                    asociaciones, expedientes, almacenamiento);
            ventana.setVisible(true);
        });
    }
}
