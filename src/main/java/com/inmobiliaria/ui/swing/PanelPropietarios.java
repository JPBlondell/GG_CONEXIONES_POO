package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.service.CambiosPersona;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.PropietarioService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Gestion de propietarios naturales y juridicos, busqueda global en catalogo, actas e inmuebles. */
public class PanelPropietarios extends JPanel {

    private final PropietarioService propietarios;
    private final ExpedienteService expedientes;

    private final JTextField txtBuscar = TemaUI.campoTexto(22);
    private boolean modoBusquedaGlobal = false;

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"ID", "Tipo", "Nombre / Razon social", "Documento / RIF", "Telefono", "Extra / Actas", "Docs OK"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JTextArea areaDetalle = TemaUI.areaTexto(6, 40);

    public PanelPropietarios(PropietarioService propietarios, ExpedienteService expedientes) {
        this.propietarios = propietarios;
        this.expedientes = expedientes;

        setLayout(new BorderLayout(0, 14));
        setBackground(TemaUI.FONDO_APP);

        // Header
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(TemaUI.FONDO_APP);
        JPanel titulos = TemaUI.encabezadoSeccion("Propietarios",
                "Gestione personas naturales y juridicas, sus actas constitutivas e inmuebles.");

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setBackground(TemaUI.FONDO_APP);
        JButton btnEditar = TemaUI.botonSecundario("Editar datos");
        btnEditar.addActionListener(e -> dialogoEditar());
        JButton btnActas = TemaUI.botonSecundario("Cargar actas (Juridica)");
        btnActas.addActionListener(e -> dialogoCargarActa());
        JButton btnEliminar = TemaUI.botonPeligro("Eliminar");
        btnEliminar.addActionListener(e -> eliminarSeleccionado());
        JButton btnNuevo = TemaUI.botonAcento("+ Registrar propietario");
        btnNuevo.addActionListener(e -> dialogoRegistrar());

        botones.add(btnEditar);
        botones.add(btnActas);
        botones.add(btnEliminar);
        botones.add(btnNuevo);

        header.add(titulos, BorderLayout.WEST);
        header.add(botones, BorderLayout.EAST);

        // Tabla y buscador en catalogo global
        JPanel cardTabla = TemaUI.tarjeta(true);
        cardTabla.setLayout(new BorderLayout(0, 10));

        JPanel barraBusqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barraBusqueda.setOpaque(false);
        barraBusqueda.add(TemaUI.etiquetaCampo("Buscar en catalogo global:"));
        barraBusqueda.add(txtBuscar);
        JButton btnBuscar = TemaUI.botonSecundario("Buscar");
        btnBuscar.addActionListener(e -> {
            modoBusquedaGlobal = true;
            refrescar();
        });
        JButton btnMis = TemaUI.botonSecundario("Ver mis propietarios");
        btnMis.addActionListener(e -> {
            txtBuscar.setText("");
            modoBusquedaGlobal = false;
            refrescar();
        });
        txtBuscar.addActionListener(e -> {
            modoBusquedaGlobal = true;
            refrescar();
        });
        barraBusqueda.add(btnBuscar);
        barraBusqueda.add(btnMis);

        cardTabla.add(barraBusqueda, BorderLayout.NORTH);
        cardTabla.add(TemaUI.scrollTabla(tabla), BorderLayout.CENTER);
        tabla.getColumnModel().getColumn(0).setMaxWidth(55);
        tabla.getColumnModel().getColumn(6).setCellRenderer(TemaUI.rendererEstado());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalleSeleccionado();
            }
        });

        // Ficha de inmuebles y actas
        JPanel cardDetalle = TemaUI.tarjeta();
        cardDetalle.setLayout(new BorderLayout(0, 8));
        cardDetalle.add(TemaUI.subtitulo("Catalogo de inmuebles y estado documental del propietario"), BorderLayout.NORTH);
        areaDetalle.setEditable(false);
        areaDetalle.setBackground(TemaUI.FILA_CEBRA);
        JScrollPane sp = new JScrollPane(areaDetalle);
        sp.setBorder(BorderFactory.createLineBorder(TemaUI.BORDE, 1));
        sp.setPreferredSize(new Dimension(0, 135));
        cardDetalle.add(sp, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(cardTabla, BorderLayout.CENTER);
        add(cardDetalle, BorderLayout.SOUTH);
    }

    public void refrescar() {
        List<Persona> lista = modoBusquedaGlobal
                ? propietarios.buscar(txtBuscar.getText())
                : propietarios.listarMisPropietarios();
        modelo.setRowCount(0);
        for (Persona p : lista) {
            String extra;
            if (p instanceof PersonaNatural n) {
                extra = "RIF: " + n.getRif();
            } else {
                PersonaJuridica j = (PersonaJuridica) p;
                extra = "Rep.: " + j.getNombreRepresentanteLegal()
                        + " | Actas: " + estadoDocCorto(j.getActaConjuntiva()) + " / " + estadoDocCorto(j.getActaAsambleas());
            }
            modelo.addRow(new Object[]{
                    p.getIdPersona(),
                    p.getTipoPersona(),
                    p.getNombreCompleto(),
                    p.getDocIdentidad(),
                    p.getNroTelefono(),
                    extra,
                    p.verificarDocumentosCompletos() ? "COMPLETO" : "PENDIENTE"
            });
        }
        if (modelo.getRowCount() > 0) {
            tabla.setRowSelectionInterval(0, 0);
        } else {
            areaDetalle.setText("No se encontraron propietarios.");
        }
    }

    private String estadoDocCorto(DocumentoPdf d) {
        if (!d.tieneArchivo()) return "Sin archivo";
        return d.getEstado() + (d.estaVencido() ? " (Vencido)" : "");
    }

    private Persona seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            DialogosUI.error(this, "Seleccione primero un propietario.");
            return null;
        }
        return propietarios.obtener((String) modelo.getValueAt(fila, 0));
    }

    private void mostrarDetalleSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        try {
            Persona p = propietarios.obtener((String) modelo.getValueAt(fila, 0));
            StringBuilder sb = new StringBuilder();
            sb.append("Propietario #").append(p.getIdPersona()).append(" - ").append(p.getNombreCompleto())
              .append(" (").append(p.getTipoPersona()).append(") ");
            if (p instanceof PersonaJuridica j) {
                sb.append("  * Acta Conjuntiva: ").append(estadoDocCorto(j.getActaConjuntiva()))
                  .append(j.getActaConjuntiva().getFechaVencimiento().isBlank() ? "" : " (Vence: " + j.getActaConjuntiva().getFechaVencimiento() + ")")
                  .append(" ");
                sb.append("  * Acta de Asambleas: ").append(estadoDocCorto(j.getActaAsambleas()))
                  .append(j.getActaAsambleas().getFechaVencimiento().isBlank() ? "" : " (Vence: " + j.getActaAsambleas().getFechaVencimiento() + ")")
                  .append(" ");
            }
            Set<Propiedad> inmuebles = p.consultarInmueblesAsociados();
            sb.append("Inmuebles asociados (").append(inmuebles.size()).append("): ");
            if (inmuebles.isEmpty()) {
                sb.append("  (sin inmuebles asociados)");
            } else {
                for (Propiedad pr : inmuebles) {
                    sb.append("  - ").append(pr.resumen()).append(" ");
                }
            }
            areaDetalle.setText(sb.toString());
            areaDetalle.setCaretPosition(0);
        } catch (RuntimeException ignored) {
        }
    }

    private void dialogoRegistrar() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Registrar Propietario", true);
        dlg.setLayout(new BorderLayout(0, 10));
        dlg.getContentPane().setBackground(Color.WHITE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> cmbTipo = TemaUI.combo(new String[]{"Natural", "Juridica"});
        JTextField txtDoc = TemaUI.campoTexto(18);
        JTextField txtTel = TemaUI.campoTexto(18);

        addFila(form, gbc, 0, "Tipo de persona *", cmbTipo);
        addFila(form, gbc, 1, "Cedula / RIF empresa *", txtDoc);
        addFila(form, gbc, 2, "Telefono *", txtTel);

        CardLayout cards = new CardLayout();
        JPanel pEspecifico = new JPanel(cards);
        pEspecifico.setBackground(Color.WHITE);

        // Natural
        JTextField txtNombres = TemaUI.campoTexto(18);
        JTextField txtApellidos = TemaUI.campoTexto(18);
        JTextField txtRif = TemaUI.campoTexto(18);
        JPanel pNat = new JPanel(new GridBagLayout());
        pNat.setBackground(Color.WHITE);
        GridBagConstraints gSub = new GridBagConstraints();
        gSub.fill = GridBagConstraints.HORIZONTAL;
        addFila(pNat, gSub, 0, "Nombres *", txtNombres);
        addFila(pNat, gSub, 1, "Apellidos *", txtApellidos);
        addFila(pNat, gSub, 2, "RIF personal *", txtRif);

        // Juridica
        JTextField txtEmpresa = TemaUI.campoTexto(18);
        JTextField txtRep = TemaUI.campoTexto(18);
        JPanel pJur = new JPanel(new GridBagLayout());
        pJur.setBackground(Color.WHITE);
        addFila(pJur, gSub, 0, "Nombre empresa *", txtEmpresa);
        addFila(pJur, gSub, 1, "Representante legal *", txtRep);

        pEspecifico.add(pNat, "Natural");
        pEspecifico.add(pJur, "Juridica");
        cmbTipo.addActionListener(e -> {
            cards.show(pEspecifico, (String) cmbTipo.getSelectedItem());
            dlg.pack();
        });

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = TemaUI.margen(6, 0, 0, 0);
        form.add(pEspecifico, gbc);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        pie.setBackground(TemaUI.SECUNDARIO_BG);
        JButton btnCancelar = TemaUI.botonSecundario("Cancelar");
        btnCancelar.addActionListener(e -> dlg.dispose());
        JButton btnGuardar = TemaUI.botonPrimario("Guardar propietario");
        btnGuardar.addActionListener(e -> DialogosUI.ejecutar(dlg, () -> {
            String tipo = (String) cmbTipo.getSelectedItem();
            Persona p = propietarios.nuevoPropietario(tipo);
            p.setDocIdentidad(txtDoc.getText());
            p.setNroTelefono(txtTel.getText());
            if (p instanceof PersonaNatural n) {
                n.setNombres(txtNombres.getText());
                n.setApellidos(txtApellidos.getText());
                n.setRif(txtRif.getText());
            } else if (p instanceof PersonaJuridica j) {
                j.setNombreEmpresa(txtEmpresa.getText());
                j.setNombreRepresentanteLegal(txtRep.getText());
            }
            propietarios.registrar(p);
            dlg.dispose();
            modoBusquedaGlobal = false;
            refrescar();
            DialogosUI.info(this, "Propietario registrado",
                    "Propietario registrado con ID #" + p.getIdPersona() + ".");
        }));
        pie.add(btnCancelar);
        pie.add(btnGuardar);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(pie, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setMinimumSize(new Dimension(440, 320));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void dialogoEditar() {
        Persona p = seleccionado();
        if (p == null) return;

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Editar Propietario #" + p.getIdPersona(), true);
        dlg.setLayout(new BorderLayout(0, 10));
        dlg.getContentPane().setBackground(Color.WHITE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField txtDoc = TemaUI.campoTexto(18);
        txtDoc.setText(p.getDocIdentidad());
        JTextField txtTel = TemaUI.campoTexto(18);
        txtTel.setText(p.getNroTelefono());
        addFila(form, gbc, 0, "Documento / RIF", txtDoc);
        addFila(form, gbc, 1, "Telefono", txtTel);

        JTextField txtNombres = TemaUI.campoTexto(18);
        JTextField txtApellidos = TemaUI.campoTexto(18);
        JTextField txtRif = TemaUI.campoTexto(18);
        JTextField txtEmpresa = TemaUI.campoTexto(18);
        JTextField txtRep = TemaUI.campoTexto(18);

        if (p instanceof PersonaNatural n) {
            txtNombres.setText(n.getNombres());
            txtApellidos.setText(n.getApellidos());
            txtRif.setText(n.getRif());
            addFila(form, gbc, 2, "Nombres", txtNombres);
            addFila(form, gbc, 3, "Apellidos", txtApellidos);
            addFila(form, gbc, 4, "RIF", txtRif);
        } else if (p instanceof PersonaJuridica j) {
            txtEmpresa.setText(j.getNombreEmpresa());
            txtRep.setText(j.getNombreRepresentanteLegal());
            addFila(form, gbc, 2, "Nombre empresa", txtEmpresa);
            addFila(form, gbc, 3, "Representante legal", txtRep);
        }

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        pie.setBackground(TemaUI.SECUNDARIO_BG);
        JButton btnCancelar = TemaUI.botonSecundario("Cancelar");
        btnCancelar.addActionListener(e -> dlg.dispose());
        JButton btnGuardar = TemaUI.botonPrimario("Actualizar");
        btnGuardar.addActionListener(e -> DialogosUI.ejecutar(dlg, () -> {
            CambiosPersona cambios = (p instanceof PersonaNatural)
                    ? new CambiosPersona(txtDoc.getText(), txtTel.getText(),
                            txtNombres.getText(), txtApellidos.getText(), txtRif.getText(), null, null)
                    : new CambiosPersona(txtDoc.getText(), txtTel.getText(),
                            null, null, null, txtEmpresa.getText(), txtRep.getText());
            propietarios.actualizar(p.getIdPersona(), cambios);
            dlg.dispose();
            refrescar();
        }));
        pie.add(btnCancelar);
        pie.add(btnGuardar);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(pie, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void dialogoCargarActa() {
        Persona p = seleccionado();
        if (p == null) return;
        if (!(p instanceof PersonaJuridica j)) {
            DialogosUI.error(this, "Las actas en PDF solo aplican a personas juridicas.");
            return;
        }
        JComboBox<String> cmbActa = TemaUI.combo(new String[]{
                DocumentoPdf.CAT_ACTA_CONJUNTIVA, DocumentoPdf.CAT_ACTA_ASAMBLEAS});
        JTextField txtVenc = TemaUI.campoTexto(14);
        JTextField txtRuta = TemaUI.campoTexto(22);
        txtRuta.setEditable(false);
        final Path[] archivo = new Path[1];

        JButton btnElegir = TemaUI.botonSecundario("Examinar PDF...");
        btnElegir.addActionListener(e -> {
            Path sel = DialogosUI.seleccionarPdf(this, "Seleccionar acta PDF");
            if (sel != null) {
                archivo[0] = sel;
                txtRuta.setText(sel.getFileName().toString());
            }
        });

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        addFila(panel, gbc, 0, "Tipo de acta:", cmbActa);
        addFila(panel, gbc, 1, "Vencimiento (yyyy-MM-dd, opcional):", txtVenc);
        JPanel filaPdf = new JPanel(new BorderLayout(6, 0));
        filaPdf.setBackground(Color.WHITE);
        filaPdf.add(txtRuta, BorderLayout.CENTER);
        filaPdf.add(btnElegir, BorderLayout.EAST);
        addFila(panel, gbc, 2, "Archivo PDF:", filaPdf);

        int res = javax.swing.JOptionPane.showConfirmDialog(this, panel,
                "Cargar acta - " + j.getNombreEmpresa(),
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (res == javax.swing.JOptionPane.OK_OPTION) {
            if (archivo[0] == null) {
                DialogosUI.error(this, "Debe seleccionar un archivo PDF.");
                return;
            }
            if (DialogosUI.ejecutar(this, () ->
                    expedientes.cargarActa(j.getIdPersona(), (String) cmbActa.getSelectedItem(),
                            archivo[0], txtVenc.getText()))) {
                DialogosUI.info(this, "Acta cargada", "Acta registrada en estado POR_PROCESAR.");
                refrescar();
            }
        }
    }

    private void eliminarSeleccionado() {
        Persona p = seleccionado();
        if (p == null) return;
        if (DialogosUI.confirmar(this, "Eliminar propietario", "¿Eliminar permanentemente a " + p.getNombreCompleto() + "? (Solo es posible si no tiene inmuebles asociados)")) {
            if (DialogosUI.ejecutar(this, () -> propietarios.eliminar(p.getIdPersona()))) {
                DialogosUI.info(this, "Eliminado", "Propietario eliminado correctamente.");
                refrescar();
            }
        }
    }

    private void addFila(JPanel p, GridBagConstraints gbc, int fila, String label, JComponent comp) {
        gbc.gridy = fila;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0.4;
        gbc.insets = TemaUI.margen(4, 0, 4, 10);
        p.add(TemaUI.etiquetaCampo(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.6;
        gbc.insets = TemaUI.margen(4, 0, 4, 0);
        p.add(comp, gbc);
    }
}
