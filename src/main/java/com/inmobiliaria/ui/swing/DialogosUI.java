package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.excepcion.AlmacenamientoException;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.excepcion.PersistenciaException;
import com.inmobiliaria.service.NotificadorCorreo;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Utilidades de retroalimentacion visual (UX: feedback inmediato, prevencion de errores y claridad). */
public final class DialogosUI {

    private static File ultimaCarpeta = new File(System.getProperty("user.home"));

    private DialogosUI() {
    }

    public static void info(Component padre, String titulo, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, titulo, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Atencion", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmar(Component padre, String titulo, String mensaje) {
        int res = JOptionPane.showConfirmDialog(padre, mensaje, titulo,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return res == JOptionPane.YES_OPTION;
    }

    /** Ejecuta una accion de servicio capturando excepciones de negocio o tecnicas de forma amigable. */
    public static boolean ejecutar(Component padre, Runnable accion) {
        try {
            accion.run();
            return true;
        } catch (NegocioException e) {
            error(padre, e.getMessage());
        } catch (PersistenciaException | AlmacenamientoException e) {
            error(padre, "Problema tecnico: " + e.getMessage());
        } catch (RuntimeException e) {
            error(padre, "Error inesperado: " + e.getMessage());
        }
        return false;
    }

    /** Abre un JFileChooser filtrado exclusivamente a archivos PDF. */
    public static Path seleccionarPdf(Component padre, String tituloDialogo) {
        JFileChooser chooser = new JFileChooser(ultimaCarpeta);
        chooser.setDialogTitle(tituloDialogo);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("Documentos PDF (*.pdf)", "pdf"));
        if (chooser.showOpenDialog(padre) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            if (f != null) {
                if (f.getParentFile() != null) {
                    ultimaCarpeta = f.getParentFile();
                }
                return f.toPath();
            }
        }
        return null;
    }

    /** Abre un PDF almacenado en el visor nativo del sistema operativo. */
    public static void abrirPdfNativo(Component padre, Path rutaAbsoluta) {
        try {
            if (!Desktop.isDesktopSupported()) {
                error(padre, "El sistema no soporta abrir archivos externos automaticamente. Ruta: " + rutaAbsoluta);
                return;
            }
            Desktop.getDesktop().open(rutaAbsoluta.toFile());
        } catch (IOException | IllegalArgumentException e) {
            error(padre, "No se pudo abrir el PDF: " + e.getMessage() + " Ruta: " + rutaAbsoluta);
        }
    }

    /** Implementacion de NotificadorCorreo que muestra la clave temporal en un dialogo copiable. */
    public static NotificadorCorreo notificadorDialogo(Component padre) {
        return (Asesor asesor, String contrasenaTemporal) -> SwingUtilities.invokeLater(() -> {
            JPanel panel = new JPanel(new BorderLayout(0, 8));
            panel.setBackground(TemaUI.FONDO_TARJETA);
            panel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

            JLabel lbl = new JLabel("<html><b>Correo de recuperacion enviado a:</b> " + asesor.getCorreo()
                    + "<br><br>Su contrasena temporal es (copiela e inicie sesion para cambiarla):</html>");
            lbl.setFont(TemaUI.FUENTE_CUERPO);

            JTextField campoClave = TemaUI.campoTexto(18);
            campoClave.setText(contrasenaTemporal);
            campoClave.setEditable(false);
            campoClave.selectAll();

            panel.add(lbl, BorderLayout.NORTH);
            panel.add(campoClave, BorderLayout.CENTER);
            JOptionPane.showMessageDialog(padre, panel, "Recuperacion de contrasena", JOptionPane.INFORMATION_MESSAGE);
        });
    }
}
