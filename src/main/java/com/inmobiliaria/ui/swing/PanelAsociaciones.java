package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Asociacion y desasociacion entre propietarios e inmuebles con validacion de participacion (<= 100%). */
public class PanelAsociaciones extends JPanel {

    private final PropiedadService propiedades;
    private final PropietarioService propietarios;
    private final AsociacionService asociaciones;

    private final JComboBox<ItemPropiedad> cmbPropiedad = new JComboBox<>();
    private final JTextField txtFiltroPersona = TemaUI.campoTexto(18);
    private final JComboBox<ItemPersona> cmbPersona = new JComboBox<>();
    private final JTextField txtPorcentaje = TemaUI.campoTexto(8);

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"ID Propietario", "Tipo", "Nombre / Empresa", "Documento / RIF", "Telefono", "Docs OK"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);

    public PanelAsociaciones(PropiedadService propiedades, PropietarioService propietarios,
                             AsociacionService asociaciones) {
        this.propiedades = propiedades;
        this.propietarios = propietarios;
        this.asociaciones = asociaciones;

        setLayout(new BorderLayout(0, 14));
        setBackground(TemaUI.FONDO_APP);

        // Header
        JPanel header = TemaUI.encabezadoSeccion("Asociar Propietarios a Propiedades",
                "Vincule uno o varios propietarios a cada inmueble respetando el limite del 100% de participacion.");

        // Tarjeta de formulario de vinculacion
        JPanel cardForm = TemaUI.tarjeta(true);
        cardForm.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbPropiedad.setFont(TemaUI.FUENTE_CUERPO);
        cmbPropiedad.setBackground(Color.WHITE);
        cmbPropiedad.addActionListener(e -> refrescarTablaAsociados());

        cmbPersona.setFont(TemaUI.FUENTE_CUERPO);
        cmbPersona.setBackground(Color.WHITE);

        txtPorcentaje.setText("100");

        // Fila 0: Propiedad
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.weightx = 0.2;
        gbc.insets = TemaUI.margen(4, 0, 8, 10);
        cardForm.add(TemaUI.etiquetaCampo("1. Inmueble destino:"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 0.8;
        gbc.insets = TemaUI.margen(4, 0, 8, 0);
        cardForm.add(cmbPropiedad, gbc);

        // Fila 1: Filtro de catalogo global
        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0.2;
        gbc.insets = TemaUI.margen(4, 0, 8, 10);
        cardForm.add(TemaUI.etiquetaCampo("2. Buscar propietario:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        gbc.insets = TemaUI.margen(4, 0, 8, 8);
        cardForm.add(txtFiltroPersona, gbc);

        JButton btnBuscarCatalogo = TemaUI.botonSecundario("Filtrar catalogo");
        btnBuscarCatalogo.addActionListener(e -> cargarComboPersonas(true));
        txtFiltroPersona.addActionListener(e -> cargarComboPersonas(true));

        gbc.gridx = 2;
        gbc.weightx = 0.2;
        gbc.insets = TemaUI.margen(4, 0, 8, 8);
        cardForm.add(btnBuscarCatalogo, gbc);

        JButton btnTodos = TemaUI.botonSecundario("Ver todos");
        btnTodos.addActionListener(e -> {
            txtFiltroPersona.setText("");
            cargarComboPersonas(false);
        });
        gbc.gridx = 3;
        gbc.weightx = 0.2;
        gbc.insets = TemaUI.margen(4, 0, 8, 0);
        cardForm.add(btnTodos, gbc);

        // Fila 2: Seleccion de propietario + porcentaje + boton asociar
        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.weightx = 0.2;
        gbc.insets = TemaUI.margen(4, 0, 4, 10);
        cardForm.add(TemaUI.etiquetaCampo("3. Propietario y %:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        gbc.insets = TemaUI.margen(4, 0, 4, 8);
        cardForm.add(cmbPersona, gbc);

        JPanel panelPct = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panelPct.setOpaque(false);
        panelPct.add(txtPorcentaje);
        panelPct.add(TemaUI.textoSecundario("%"));

        gbc.gridx = 2;
        gbc.weightx = 0.2;
        gbc.insets = TemaUI.margen(4, 0, 4, 8);
        cardForm.add(panelPct, gbc);

        JButton btnAsociar = TemaUI.botonAcento("Asociar al inmueble");
        btnAsociar.addActionListener(e -> ejecutarAsociacion());
        gbc.gridx = 3;
        gbc.weightx = 0.2;
        gbc.insets = TemaUI.margen(4, 0, 4, 0);
        cardForm.add(btnAsociar, gbc);

        // Tabla inferior: propietarios actualmente asociados al inmueble elegido
        JPanel cardTabla = TemaUI.tarjeta();
        cardTabla.setLayout(new BorderLayout(0, 10));

        JPanel cabTabla = new JPanel(new BorderLayout());
        cabTabla.setOpaque(false);
        cabTabla.add(TemaUI.subtitulo("Propietarios actualmente asociados a este inmueble"), BorderLayout.WEST);

        JButton btnDesasociar = TemaUI.botonPeligro("Desasociar seleccionado");
        btnDesasociar.addActionListener(e -> ejecutarDesasociacion());
        cabTabla.add(btnDesasociar, BorderLayout.EAST);

        cardTabla.add(cabTabla, BorderLayout.NORTH);
        cardTabla.add(TemaUI.scrollTabla(tabla), BorderLayout.CENTER);
        tabla.getColumnModel().getColumn(0).setMaxWidth(95);
        tabla.getColumnModel().getColumn(5).setCellRenderer(TemaUI.rendererEstado());

        JPanel centro = new JPanel(new BorderLayout(0, 14));
        centro.setBackground(TemaUI.FONDO_APP);
        centro.add(cardForm, BorderLayout.NORTH);
        centro.add(cardTabla, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
    }

    public void refrescar() {
        String idPrevio = cmbPropiedad.getSelectedItem() instanceof ItemPropiedad it ? it.prop.getIdPropiedad() : null;
        cmbPropiedad.removeAllItems();
        List<Propiedad> listaProps = propiedades.listarMisPropiedades();
        int idxSeleccion = 0;
        for (int i = 0; i < listaProps.size(); i++) {
            Propiedad p = listaProps.get(i);
            cmbPropiedad.addItem(new ItemPropiedad(p));
            if (p.getIdPropiedad().equals(idPrevio)) {
                idxSeleccion = i;
            }
        }
        if (cmbPropiedad.getItemCount() > 0) {
            cmbPropiedad.setSelectedIndex(idxSeleccion);
        }
        cargarComboPersonas(!txtFiltroPersona.getText().isBlank());
        refrescarTablaAsociados();
    }

    private void cargarComboPersonas(boolean buscarEnCatalogo) {
        cmbPersona.removeAllItems();
        List<Persona> lista = buscarEnCatalogo
                ? asociaciones.buscarEnCatalogo(txtFiltroPersona.getText())
                : propietarios.listarMisPropietarios();
        for (Persona p : lista) {
            cmbPersona.addItem(new ItemPersona(p));
        }
    }

    private void refrescarTablaAsociados() {
        modelo.setRowCount(0);
        if (!(cmbPropiedad.getSelectedItem() instanceof ItemPropiedad item)) {
            return;
        }
        for (Persona p : asociaciones.propietariosDe(item.prop.getIdPropiedad())) {
            modelo.addRow(new Object[]{
                    p.getIdPersona(),
                    p.getTipoPersona(),
                    p.getNombreCompleto(),
                    p.getDocIdentidad(),
                    p.getNroTelefono(),
                    p.verificarDocumentosCompletos() ? "COMPLETO" : "PENDIENTE"
            });
        }
    }

    private void ejecutarAsociacion() {
        if (!(cmbPropiedad.getSelectedItem() instanceof ItemPropiedad itemProp)) {
            DialogosUI.error(this, "No hay propiedades disponibles para asociar.");
            return;
        }
        if (!(cmbPersona.getSelectedItem() instanceof ItemPersona itemPers)) {
            DialogosUI.error(this, "Seleccione un propietario valido.");
            return;
        }
        DialogosUI.ejecutar(this, () -> {
            BigDecimal pct;
            try {
                pct = new BigDecimal(txtPorcentaje.getText().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                throw new NegocioException("El porcentaje debe ser un numero valido (ej. 50 o 100).");
            }
            asociaciones.asociar(itemPers.persona.getIdPersona(), itemProp.prop.getIdPropiedad(), pct);
            DialogosUI.info(this, "Asociacion exitosa",
                    itemPers.persona.getNombreCompleto() + " asociado a la propiedad #"
                            + itemProp.prop.getIdPropiedad() + ". Estado del expediente: "
                            + itemProp.prop.getEstadoExpediente());
            refrescar();
        });
    }

    private void ejecutarDesasociacion() {
        if (!(cmbPropiedad.getSelectedItem() instanceof ItemPropiedad itemProp)) {
            return;
        }
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            DialogosUI.error(this, "Seleccione un propietario de la tabla inferior para desasociarlo.");
            return;
        }
        String idPersona = (String) modelo.getValueAt(fila, 0);
        String nombre = (String) modelo.getValueAt(fila, 2);
        if (DialogosUI.confirmar(this, "Desasociar propietario",
                "¿Quitar a " + nombre + " de la propiedad #" + itemProp.prop.getIdPropiedad() + "?")) {
            if (DialogosUI.ejecutar(this, () ->
                    asociaciones.desasociar(idPersona, itemProp.prop.getIdPropiedad()))) {
                refrescar();
            }
        }
    }

    private record ItemPropiedad(Propiedad prop) {
        @Override
        public String toString() {
            return "#" + prop.getIdPropiedad() + " - " + prop.getTipoPropiedad()
                    + " (" + prop.getDireccion() + ") [" + prop.getEstadoExpediente() + "]";
        }
    }

    private record ItemPersona(Persona persona) {
        @Override
        public String toString() {
            return "#" + persona.getIdPersona() + " - " + persona.getNombreCompleto()
                    + " (" + persona.getDocIdentidad() + ")";
        }
    }
}
