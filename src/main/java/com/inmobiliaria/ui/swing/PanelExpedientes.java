package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.ItemExpediente;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.service.ResultadoValidacion;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Control documental, carga de PDFs, auditoria y validacion de expedientes.
 * Reemplaza con claridad visual los flujos de ExpedienteService.
 */
public class PanelExpedientes extends JPanel {

    private final PropiedadService propiedades;
    private final PropietarioService propietarios;
    private final AsociacionService asociaciones;
    private final ExpedienteService expedientes;
    private final AlmacenamientoDocumentos almacenamiento;

    private final JComboBox<ItemProp> cmbPropiedad = new JComboBox<>();
    private final JLabel badgeExpediente = TemaUI.badge("PENDIENTE", new Color(254, 243, 199), TemaUI.ADVERTENCIA);

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Ambito", "Documento", "Archivo cargado", "Estado", "Vencimiento"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private List<ItemExpediente> itemsActuales = List.of();
    private final JTextArea areaDiagnostico = TemaUI.areaTexto(5, 40);

    public PanelExpedientes(PropiedadService propiedades, PropietarioService propietarios,
                            AsociacionService asociaciones, ExpedienteService expedientes,
                            AlmacenamientoDocumentos almacenamiento) {
        this.propiedades = propiedades;
        this.propietarios = propietarios;
        this.asociaciones = asociaciones;
        this.expedientes = expedientes;
        this.almacenamiento = almacenamiento;

        setLayout(new BorderLayout(0, 14));
        setBackground(TemaUI.FONDO_APP);

        // Header + selector de propiedad + badge de estado
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(TemaUI.FONDO_APP);

        JPanel izq = TemaUI.encabezadoSeccion("Expedientes y Auditoria Documental",
                "Cargue documentos PDF, audite su estatus y valide la completitud del expediente.");

        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        der.setBackground(TemaUI.FONDO_APP);
        cmbPropiedad.setFont(TemaUI.FUENTE_CUERPO);
        cmbPropiedad.setBackground(Color.WHITE);
        cmbPropiedad.addActionListener(e -> cargarExpedienteActual());
        der.add(TemaUI.etiquetaCampo("Propiedad:"));
        der.add(cmbPropiedad);
        der.add(badgeExpediente);

        header.add(izq, BorderLayout.WEST);
        header.add(der, BorderLayout.EAST);

        // Barra de acciones documentales (UX: agrupadas por tarea)
        JPanel cardTabla = TemaUI.tarjeta(true);
        cardTabla.setLayout(new BorderLayout(0, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);

        JButton btnCargarOblig = TemaUI.botonPrimario("Cargar obligatorio");
        btnCargarOblig.addActionListener(e -> accionCargarObligatorio());

        JButton btnCargarOpc = TemaUI.botonSecundario("+ Doc. opcional");
        btnCargarOpc.addActionListener(e -> accionCargarOpcional());

        JButton btnCargarActa = TemaUI.botonSecundario("Cargar acta juridica");
        btnCargarActa.addActionListener(e -> accionCargarActa());

        JButton btnVerPdf = TemaUI.botonSecundario("Abrir PDF");
        btnVerPdf.addActionListener(e -> accionAbrirPdfSeleccionado());

        JButton btnAuditar = TemaUI.botonPrimario("Auditar seleccionado");
        btnAuditar.addActionListener(e -> accionAuditarSeleccionado());

        JButton btnValidar = TemaUI.botonExito("Validar expediente");
        btnValidar.addActionListener(e -> accionValidarExpediente());

        toolbar.add(btnCargarOblig);
        toolbar.add(btnCargarOpc);
        toolbar.add(btnCargarActa);
        toolbar.add(Box.createHorizontalStrut(8));
        toolbar.add(btnVerPdf);
        toolbar.add(btnAuditar);
        toolbar.add(btnValidar);

        cardTabla.add(toolbar, BorderLayout.NORTH);
        cardTabla.add(TemaUI.scrollTabla(tabla), BorderLayout.CENTER);
        tabla.getColumnModel().getColumn(0).setMaxWidth(95);
        tabla.getColumnModel().getColumn(3).setCellRenderer(TemaUI.rendererEstado());

        // Panel inferior: Diagnostico de validacion / pendientes
        JPanel cardDiag = TemaUI.tarjeta();
        cardDiag.setLayout(new BorderLayout(0, 8));
        cardDiag.add(TemaUI.subtitulo("Resultado de validacion y requisitos pendientes"), BorderLayout.NORTH);
        areaDiagnostico.setEditable(false);
        areaDiagnostico.setBackground(TemaUI.FILA_CEBRA);
        JScrollPane sp = new JScrollPane(areaDiagnostico);
        sp.setBorder(BorderFactory.createLineBorder(TemaUI.BORDE, 1));
        cardDiag.add(sp, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(cardTabla, BorderLayout.CENTER);
        add(cardDiag, BorderLayout.SOUTH);
    }

    public void seleccionarPropiedad(String idPropiedad) {
        refrescar();
        for (int i = 0; i < cmbPropiedad.getItemCount(); i++) {
            if (cmbPropiedad.getItemAt(i).prop.getIdPropiedad().equals(idPropiedad)) {
                cmbPropiedad.setSelectedIndex(i);
                break;
            }
        }
    }

    public void refrescar() {
        String idPrevio = cmbPropiedad.getSelectedItem() instanceof ItemProp it ? it.prop.getIdPropiedad() : null;
        cmbPropiedad.removeAllItems();
        List<Propiedad> lista = propiedades.listarMisPropiedades();
        int idx = 0;
        for (int i = 0; i < lista.size(); i++) {
            Propiedad p = lista.get(i);
            cmbPropiedad.addItem(new ItemProp(p));
            if (p.getIdPropiedad().equals(idPrevio)) {
                idx = i;
            }
        }
        if (cmbPropiedad.getItemCount() > 0) {
            cmbPropiedad.setSelectedIndex(idx);
        } else {
            modelo.setRowCount(0);
            areaDiagnostico.setText("No tiene propiedades registradas. Cree una propiedad primero.");
        }
        cargarExpedienteActual();
    }

    private Propiedad propActual() {
        if (cmbPropiedad.getSelectedItem() instanceof ItemProp it) {
            return propiedades.obtener(it.prop.getIdPropiedad());
        }
        return null;
    }

    private void cargarExpedienteActual() {
        modelo.setRowCount(0);
        Propiedad p = propActual();
        if (p == null) {
            return;
        }
        String id = p.getIdPropiedad();
        TemaUI.actualizarBadgeEstado(badgeExpediente, expedientes.consultarEstatusExpediente(id));

        itemsActuales = expedientes.listarItems(id);
        for (ItemExpediente item : itemsActuales) {
            DocumentoPdf doc = resolverDocumento(p, item);
            String archivo = (doc != null && doc.tieneArchivo()) ? doc.getNombreOriginal() : "(Sin archivo)";
            String estado = !item.cargado() ? "NO CARGADO" : item.estado() + (item.vencido() ? " (VENCIDO)" : "");
            String venc = (doc != null && !doc.getFechaVencimiento().isBlank()) ? doc.getFechaVencimiento() : "N/A";
            modelo.addRow(new Object[]{item.ambito(), item.etiqueta(), archivo, estado, venc});
        }

        ResultadoValidacion val = expedientes.validarExpediente(id);
        TemaUI.actualizarBadgeEstado(badgeExpediente, val.estado());
        if (val.completo()) {
            areaDiagnostico.setText("EXPEDIENTE COMPLETO: Todos los documentos obligatorios, propietarios y actas cumplen con los requisitos.");
        } else {
            StringBuilder sb = new StringBuilder("EXPEDIENTE PENDIENTE. Requisitos faltantes: ");
            for (String pend : val.pendientes()) {
                sb.append("  - ").append(pend).append(" ");
            }
            areaDiagnostico.setText(sb.toString());
        }
        areaDiagnostico.setCaretPosition(0);
    }

    private DocumentoPdf resolverDocumento(Propiedad p, ItemExpediente item) {
        if (ItemExpediente.AMBITO_PROPIEDAD.equals(item.ambito())) {
            return p.obtenerDocumento(item.clave()).orElse(null);
        }
        Persona per = propietarios.obtener(item.idEntidad());
        if (per instanceof PersonaJuridica j) {
            return DocumentoPdf.CAT_ACTA_CONJUNTIVA.equals(item.clave())
                    ? j.getActaConjuntiva() : j.getActaAsambleas();
        }
        return null;
    }

    private void accionCargarObligatorio() {
        Propiedad p = propActual();
        if (p == null) return;

        String[] cats = {
                DocumentoPdf.CAT_DOC_PROPIEDAD,
                DocumentoPdf.CAT_FICHA_CATASTRAL,
                DocumentoPdf.CAT_IMPUESTO_MUNICIPAL
        };
        JComboBox<String> cmbCat = TemaUI.combo(cats);
        // Preseleccionar si hay una fila obligatoria seleccionada
        int fila = tabla.getSelectedRow();
        if (fila >= 0 && fila < 3) {
            cmbCat.setSelectedIndex(fila);
        }

        int res = JOptionPane.showConfirmDialog(this, cmbCat,
                "Seleccione el documento obligatorio a cargar",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String cat = (String) cmbCat.getSelectedItem();
        Path pdf = DialogosUI.seleccionarPdf(this, "Seleccionar PDF - " + cat);
        if (pdf != null) {
            if (DialogosUI.ejecutar(this, () -> expedientes.cargarDocumentoPropiedad(p.getIdPropiedad(), cat, pdf))) {
                DialogosUI.info(this, "Cargado", "Documento cargado en estado POR_PROCESAR.");
                cargarExpedienteActual();
            }
        }
    }

    private void accionCargarOpcional() {
        Propiedad p = propActual();
        if (p == null) return;

        JTextField txtNombre = TemaUI.campoTexto(22);
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 6));
        panel.setBackground(Color.WHITE);
        panel.add(TemaUI.etiquetaCampo("Nombre descriptivo del documento opcional:"));
        panel.add(txtNombre);

        int res = JOptionPane.showConfirmDialog(this, panel, "Nuevo documento opcional",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        Path pdf = DialogosUI.seleccionarPdf(this, "Seleccionar PDF opcional");
        if (pdf != null) {
            if (DialogosUI.ejecutar(this, () ->
                    expedientes.agregarDocumentoOpcional(p.getIdPropiedad(), txtNombre.getText(), pdf))) {
                DialogosUI.info(this, "Agregado", "Documento opcional agregado al expediente.");
                cargarExpedienteActual();
            }
        }
    }

    private void accionCargarActa() {
        Propiedad p = propActual();
        if (p == null) return;

        List<PersonaJuridica> juridicas = asociaciones.propietariosDe(p.getIdPropiedad()).stream()
                .filter(per -> per instanceof PersonaJuridica)
                .map(per -> (PersonaJuridica) per)
                .toList();
        if (juridicas.isEmpty()) {
            DialogosUI.error(this, "Esta propiedad no tiene propietarios de tipo Persona Juridica asociados.");
            return;
        }
        JComboBox<PersonaJuridica> cmbEmp = new JComboBox<>(juridicas.toArray(new PersonaJuridica[0]));
        cmbEmp.setRenderer((list, val, index, isSelected, cellHasFocus) ->
                new JLabel(val == null ? "" : val.getNombreEmpresa() + " (" + val.getDocIdentidad() + ")"));

        JComboBox<String> cmbActa = TemaUI.combo(new String[]{
                DocumentoPdf.CAT_ACTA_CONJUNTIVA, DocumentoPdf.CAT_ACTA_ASAMBLEAS});
        JTextField txtVenc = TemaUI.campoTexto(12);

        JPanel panel = new JPanel(new GridLayout(6, 1, 0, 4));
        panel.setBackground(Color.WHITE);
        panel.add(TemaUI.etiquetaCampo("Empresa (Persona Juridica):"));
        panel.add(cmbEmp);
        panel.add(TemaUI.etiquetaCampo("Tipo de acta:"));
        panel.add(cmbActa);
        panel.add(TemaUI.etiquetaCampo("Fecha de vencimiento yyyy-MM-dd (opcional):"));
        panel.add(txtVenc);

        int res = JOptionPane.showConfirmDialog(this, panel, "Cargar acta de Persona Juridica",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        PersonaJuridica sel = (PersonaJuridica) cmbEmp.getSelectedItem();
        if (sel == null) return;

        Path pdf = DialogosUI.seleccionarPdf(this, "Seleccionar PDF del acta");
        if (pdf != null) {
            if (DialogosUI.ejecutar(this, () ->
                    expedientes.cargarActa(sel.getIdPersona(), (String) cmbActa.getSelectedItem(), pdf, txtVenc.getText()))) {
                DialogosUI.info(this, "Acta cargada", "Acta cargada correctamente.");
                cargarExpedienteActual();
            }
        }
    }

    private void accionAbrirPdfSeleccionado() {
        Propiedad p = propActual();
        int fila = tabla.getSelectedRow();
        if (p == null || fila < 0) {
            DialogosUI.error(this, "Seleccione un documento de la tabla.");
            return;
        }
        ItemExpediente item = itemsActuales.get(fila);
        DocumentoPdf doc = resolverDocumento(p, item);
        if (doc == null || !doc.tieneArchivo()) {
            DialogosUI.error(this, "Este documento aun no tiene un archivo PDF cargado.");
            return;
        }
        Path rutaAbs = almacenamiento.resolver(doc.getRutaArchivo());
        DialogosUI.abrirPdfNativo(this, rutaAbs);
    }

    private void accionAuditarSeleccionado() {
        Propiedad p = propActual();
        int fila = tabla.getSelectedRow();
        if (p == null || fila < 0) {
            DialogosUI.error(this, "Seleccione un documento de la tabla para auditar.");
            return;
        }
        ItemExpediente item = itemsActuales.get(fila);
        if (!item.cargado()) {
            DialogosUI.error(this, "No se puede auditar un documento que aun no ha sido cargado.");
            return;
        }
        String[] estados = {
                DocumentoPdf.ESTADO_PROCESADO,
                DocumentoPdf.ESTADO_EN_PROCESO,
                DocumentoPdf.ESTADO_POR_PROCESAR,
                DocumentoPdf.ESTADO_RECHAZADO
        };
        JComboBox<String> cmbEstado = TemaUI.combo(estados);
        cmbEstado.setSelectedItem(item.estado());
        JTextField txtMotivo = TemaUI.campoTexto(22);

        JPanel panel = new JPanel(new GridLayout(4, 1, 0, 6));
        panel.setBackground(Color.WHITE);
        panel.add(TemaUI.etiquetaCampo("Nuevo estatus para: " + item.etiqueta()));
        panel.add(cmbEstado);
        panel.add(TemaUI.etiquetaCampo("Motivo (obligatorio si se rechaza):"));
        panel.add(txtMotivo);

        int res = JOptionPane.showConfirmDialog(this, panel, "Auditoria Documental",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String nuevo = (String) cmbEstado.getSelectedItem();
        String motivo = txtMotivo.getText();
        boolean ok = DialogosUI.ejecutar(this, () -> {
            if (ItemExpediente.AMBITO_PROPIEDAD.equals(item.ambito())) {
                expedientes.cambiarEstadoDocumento(p.getIdPropiedad(), item.clave(), nuevo, motivo);
            } else {
                expedientes.cambiarEstadoActa(item.idEntidad(), item.clave(), nuevo, motivo);
            }
        });
        if (ok) {
            cargarExpedienteActual();
        }
    }

    private void accionValidarExpediente() {
        Propiedad p = propActual();
        if (p == null) return;
        DialogosUI.ejecutar(this, () -> {
            ResultadoValidacion r = expedientes.validarExpediente(p.getIdPropiedad());
            cargarExpedienteActual();
            if (r.completo()) {
                DialogosUI.info(this, "Expediente COMPLETO",
                        "La propiedad #" + p.getIdPropiedad() + " tiene su expediente COMPLETO y vigente.");
            } else {
                DialogosUI.info(this, "Expediente PENDIENTE",
                        "El expediente sigue PENDIENTE. Revise el detalle de requisitos en la parte inferior.");
            }
        });
    }

    private record ItemProp(Propiedad prop) {
        @Override
        public String toString() {
            return "#" + prop.getIdPropiedad() + " - " + prop.getTipoPropiedad() + " (" + prop.getDireccion() + ")";
        }
    }
}
