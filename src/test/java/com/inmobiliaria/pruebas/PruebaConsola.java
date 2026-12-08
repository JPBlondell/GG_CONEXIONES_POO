package com.inmobiliaria.pruebas;

import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.AuthService;
import com.inmobiliaria.service.ContextoAsesor;
import com.inmobiliaria.service.ExpedienteEvaluador;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.NotificadorConsola;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.storage.AlmacenamientoLocal;
import com.inmobiliaria.ui.ConsolaApp;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Humo de la interfaz de consola con entrada simulada y DAOs en memoria (ids: asesor=1, casa=2, persona=3). */
public final class PruebaConsola {

    private PruebaConsola() {
    }

    public static void main(String[] args) throws Exception {
        String guion = String.join("\n",
                "3", "Ana", "Perez", "ana@mail.com", "ClaveSegura1", "0414-1234567",   // registrar asesor
                "1", "ana@mail.com", "ClaveSegura1",                                    // login
                "1", "1", "1", "1", "3", "150", "90000", "Calle 1", "", "quinta", "s", "n", // registrar casa
                "2", "0",                                                               // listar, volver
                "2", "1", "1", "Juan", "Gomez", "V-1-0", "12345678", "0412-5551234", "0", // registrar propietario
                "3", "1", "gomez", "3", "2", "",                                        // asociar (100 %)
                "4", "2", "1", "6", "0",                                                // expedientes: ver, validar
                "0",                                                                    // cerrar sesion
                "0") + "\n";                                                            // salir
        System.setIn(new ByteArrayInputStream(guion.getBytes(StandardCharsets.UTF_8)));

        Path tmp = Files.createTempDirectory("consola");
        DaosEnMemoria m = new DaosEnMemoria();
        AlmacenamientoLocal alm = new AlmacenamientoLocal(tmp, 1024 * 1024);
        ContextoAsesor ctx = new ContextoAsesor(m.propiedadDao, m.personaDao);
        AuthService auth = new AuthService(m.asesorDao, ctx, new NotificadorConsola(), m.transaccion);
        ExpedienteEvaluador ev = new ExpedienteEvaluador(m.propiedadDao);
        PropietarioService pro = new PropietarioService(auth, m.personaDao, m.documentoDao, alm, m.transaccion);
        new ConsolaApp(auth,
                new PropiedadService(auth, m.propiedadDao, m.documentoDao, alm, m.transaccion), pro,
                new AsociacionService(auth, m.personaDao, pro, ev, m.transaccion),
                new ExpedienteService(auth, m.documentoDao, m.personaDao, alm, ev, m.transaccion)).ejecutar();
    }
}
