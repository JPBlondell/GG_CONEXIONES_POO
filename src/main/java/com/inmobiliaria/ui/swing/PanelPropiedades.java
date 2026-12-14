package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.Apartamento;
import com.inmobiliaria.dominio.Casa;
import com.inmobiliaria.dominio.LocalComercial;
import com.inmobiliaria.dominio.Oficina;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.dominio.PropiedadFactory;
import com.inmobiliaria.dominio.Terreno;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.CambiosPropiedad;
import com.inmobiliaria.service.PropiedadService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Gestion completa de propiedades: listado, filtro, registro polimorfico, edicion, detalle, estado y eliminacion. */
public class PanelPropiedades extends JPanel {

    private static final String[] TIPOS_UI = {"Casa", "Apartamento", "Oficina", "Terreno", "Local comercial"};

    private final PropiedadService propiedades;
    private final AsociacionService asociaciones;
    private final Consumer<String> abrirExpediente;

    private final JTextField txtFiltro = TemaUI.campoTexto(20);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"ID", "Tipo", "Operacion", "Area (m2)", "Precio", "Direccion", "Estado", "Expediente"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JTextArea areaDetalle = TemaUI.areaTexto(7, 40);

    public PanelPropiedades(PropiedadService propiedades, AsociacionService asociaciones,
                            Consumer<String> abrirExpediente) {
        this.propiedades = propiedades;
        this.asociaciones = asociaciones;
        this.abrirExpediente = abrirExpediente;

        setLayout(new BorderLayout(0, 14));
        setBackground(TemaUI.FONDO_APP);

        // Barra superior
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(TemaUI.FONDO_APP);
        JPanel titulos = TemaUI.encabezadoSeccion("Mis Propiedades",
                "Registre inmuebles, corrija sus datos, actualice su estatus comercial o gestione su expediente.");

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setBackground(TemaUI.FONDO_APP);
        JButton btnNuevo = TemaUI.botonAcento("+ Registrar propiedad");
        btnNuevo.addActionListener(e -> dialogoRegistrar());
        JButton btnEditar = TemaUI.botonSecundario("Editar datos");
        btnEditar.addActionListener(e -> dialogoEditar());
        JButton btnEstado = TemaUI.botonSecundario("Cambiar estado");
        btnEstado.addActionListener(e -> dialogoCambiarEstado());
        JButton btnExp = TemaUI.botonSecundario("Abrir expediente");
        btnExp.addActionListener(e -> {
            Propiedad sel = propiedadSeleccionada();
            if (sel != null) {
                abrirExpediente.accept(sel.getIdPropiedad());
            }
        });
        JButton btnEliminar = TemaUI.botonPeligro("Eliminar");
        btnEliminar.addActionListener(e -> eliminarSeleccionada());

        botones.add(btnEditar);
        botones.add(btnEstado);
        botones.add(btnExp);
        botones.add(btnEliminar);
        botones.add(btnNuevo);

        header.add(titulos, BorderLayout.WEST);
        header.add(botones, BorderLayout.EAST);

        // Panel central con buscador + tabla + ficha de detalle inferior
        JPanel cardTabla = TemaUI.tarjeta(true);
        cardTabla.setLayout(new BorderLayout(0, 10));

        JPanel barraFiltro = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barraFiltro.setOpaque(false);
        barraFiltro.add(TemaUI.etiquetaCampo("Filtrar:"));
        barraFiltro.add(txtFiltro);
        JButton btnFiltrar = TemaUI.botonSecundario("Buscar");
        btnFiltrar.addActionListener(e -> refrescar());
        JButton btnLimpiar = TemaUI.botonSecundario("Ver todas");
        btnLimpiar.addActionListener(e -> {
            txtFiltro.setText("");
            refrescar();
        });
        txtFiltro.addActionListener(e -> refrescar());
        barraFiltro.add(btnFiltrar);
        barraFiltro.add(btnLimpiar);

        cardTabla.add(barraFiltro, BorderLayout.NORTH);
        cardTabla.add(TemaUI.scrollTabla(tabla), BorderLayout.CENTER);
        tabla.getColumnModel().getColumn(0).setMaxWidth(55);
        tabla.getColumnModel().getColumn(6).setCellRenderer(TemaUI.rendererEstado());
        tabla.getColumnModel().getColumn(7).setCellRenderer(TemaUI.rendererEstado());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalleSeleccionada();
            }
        });

        // Ficha de detalle de la propiedad seleccionada
        JPanel cardDetalle = TemaUI.tarjeta();
        cardDetalle.setLayout(new BorderLayout(0, 8));
        cardDetalle.add(TemaUI.subtitulo("Ficha tecnica y propietarios asociados"), BorderLayout.NORTH);
        areaDetalle.setEditable(false);
        areaDetalle.setBackground(TemaUI.FILA_CEBRA);
        areaDetalle.setText("Seleccione una propiedad en la tabla para inspeccionar sus caracteristicas.");
        JScrollPane spDetalle = new JScrollPane(areaDetalle);
        spDetalle.setBorder(BorderFactory.createLineBorder(TemaUI.BORDE, 1));
        spDetalle.setPreferredSize(new Dimension(0, 145));
        cardDetalle.add(spDetalle, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(cardTabla, BorderLayout.CENTER);
        add(cardDetalle, BorderLayout.SOUTH);
    }

    public void refrescar() {
        String filtro = txtFiltro.getText().trim().toLowerCase();
        modelo.setRowCount(0);
        for (Propiedad p : propiedades.listarMisPropiedades()) {
            String textoBusqueda = (p.getIdPropiedad() + " " + p.getTipoPropiedad() + " "
                    + p.getTipoOperacion() + " " + p.getDireccion() + " " + p.getEstado()).toLowerCase();
            if (!filtro.isEmpty() && !textoBusqueda.contains(filtro)) {
                continue;
            }
            modelo.addRow(new Object[]{
                    p.getIdPropiedad(),
                    p.getTipoPropiedad(),
                    p.getTipoOperacion(),
                    p.getMts2(),
                    String.format("%.2f", p.getPrecio()),
                    p.getDireccion(),
                    p.getEstado(),
                    p.getEstadoExpediente()
            });
        }
        if (modelo.getRowCount() > 0) {
            tabla.setRowSelectionInterval(0, 0);
        } else {
            areaDetalle.setText("No hay propiedades que coincidan con la busqueda.");
        }
    }

    private Propiedad propiedadSeleccionada() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            DialogosUI.error(this, "Seleccione primero una propiedad de la lista.");
            return null;
        }
        String id = (String) modelo.getValueAt(fila, 0);
        return propiedades.obtener(id);
    }

    private void mostrarDetalleSeleccionada() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }
        String id = (String) modelo.getValueAt(fila, 0);
        try {
            Propiedad p = propiedades.obtener(id);
            StringBuilder sb = new StringBuilder();
            sb.append("ID #").append(p.getIdPropiedad()).append(" | ").append(p.getTipoPropiedad())
              .append(" en ").append(p.getTipoOperacion())
              .append(" | Area: ").append(p.getMts2()).append(" m2")
              .append(" | Precio: ").append(String.format("%.2f", p.getPrecio())).append(" ");
            sb.append("Direccion: ").append(p.getDireccion()).append(" ");
            if (!p.getDescripcion().isBlank()) {
                sb.append("Descripcion: ").append(p.getDescripcion()).append(" ");
            }
            if (p instanceof Casa c) {
                sb.append("Detalle Casa -> Tipo: ").append(c.getTipoDeCasa())
                  .append(" | Urbanizacion cerrada: ").append(c.isUrbanizacionCerrada() ? "Si" : "No").append(" ");
            } else if (p instanceof Apartamento a) {
                sb.append("Detalle Apartamento -> Tipo: ").append(a.getTipoApto())
                  .append(" | Piso: ").append(a.getPiso()).append(" | Apto: ").append(a.getNroApto())
                  .append(" | Estacionamientos: ").append(a.getPuestosEstacionamiento())
                  .append(" | Maletero: ").append(a.isTieneMaletero() ? "Si" : "No").append(" ");
            } else if (p instanceof Oficina o) {
                sb.append("Detalle Oficina -> Edificacion: ").append(o.getTipoEdificacion())
                  .append(" | Estacionamientos: ").append(o.getPuestosEstacionamiento())
                  .append(" | Control de acceso: ").append(o.isControlDeAcesso() ? "Si" : "No").append(" ");
            } else if (p instanceof Terreno t) {
                sb.append("Detalle Terreno -> Variable urbana: ").append(t.getVarUrbanaTerreno())
                  .append(" | Topografia: ").append(t.getTopografia()).append(" ");
            } else if (p instanceof LocalComercial l) {
                sb.append("Detalle Local -> Ubicacion: ").append(l.getUbicacionLocal()).append(" ");
            }
            List<Persona> duenos = asociaciones.propietariosDe(p.getIdPropiedad());
            sb.append("Propietarios asociados (").append(duenos.size()).append("): ");
            if (duenos.isEmpty()) {
                sb.append("Ninguno aun");
            } else {
                for (int i = 0; i < duenos.size(); i++) {
                    Persona d = duenos.get(i);
                    if (i > 0) sb.append(", ");
                    sb.append(d.getNombreCompleto()).append(" [").append(d.getDocIdentidad()).append("]");
                }
            }
            areaDetalle.setText(sb.toString());
            areaDetalle.setCaretPosition(0);
        } catch (RuntimeException ignored) {
        }
    }

    private void dialogoCambiarEstado() {
        Propiedad p = propiedadSeleccionada();
        if (p == null) {
            return;
        }
        String[] estados = new TreeSet<>(Propiedad.ESTADOS_VALIDOS).toArray(new String[0]);
        JComboBox<String> combo = TemaUI.combo(estados);
        combo.setSelectedItem(p.getEstado());
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        panel.setBackground(Color.WHITE);
        panel.add(TemaUI.etiquetaCampo("Nuevo estado:"));
        panel.add(combo);

        int res = javax.swing.JOptionPane.showConfirmDialog(this, panel,
                "Cambiar estado - Propiedad #" + p.getIdPropiedad(),
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (res == javax.swing.JOptionPane.OK_OPTION) {
            String nuevo = (String) combo.getSelectedItem();
            if (DialogosUI.ejecutar(this, () -> propiedades.cambiarEstado(p.getIdPropiedad(), nuevo))) {
                refrescar();
            }
        }
    }

    private void eliminarSeleccionada() {
        Propiedad p = propiedadSeleccionada();
        if (p == null) {
            return;
        }
        if (DialogosUI.confirmar(this, "Eliminar propiedad",
                "Se eliminara permanentemente la propiedad #" + p.getIdPropiedad()
                        + " (" + p.getDireccion() + ") y TODOS sus documentos PDF. ¿Desea continuar?")) {
            if (DialogosUI.ejecutar(this, () -> propiedades.eliminar(p.getIdPropiedad()))) {
                DialogosUI.info(this, "Eliminada", "Propiedad eliminada correctamente.");
                refrescar();
            }
        }
    }

    private void dialogoRegistrar() {
        dialogoFormulario(null);
    }

    private void dialogoEditar() {
        Propiedad existente = propiedadSeleccionada();
        if (existente == null) {
            return;
        }
        dialogoFormulario(existente);
    }

    private static String tipoUiDe(String tipoPropiedad) {
        return switch (tipoPropiedad) {
            case "CASA" -> "Casa";
            case "APARTAMENTO" -> "Apartamento";
            case "OFICINA" -> "Oficina";
            case "TERRENO" -> "Terreno";
            case "LOCAL_COMERCIAL" -> "Local comercial";
            default -> "Casa";
        };
    }

    private void dialogoFormulario(Propiedad existente) {
        boolean esEdicion = existente != null;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner,
                esEdicion ? "Editar Propiedad #" + existente.getIdPropiedad() : "Registrar Nueva Propiedad",
                true);
        dlg.setLayout(new BorderLayout(0, 12));
        dlg.getContentPane().setBackground(Color.WHITE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> cmbTipo = TemaUI.combo(TIPOS_UI);
        JComboBox<String> cmbOperacion = TemaUI.combo(new String[]{"VENTA", "ALQUILER"});
        String[] estados = new TreeSet<>(Propiedad.ESTADOS_VALIDOS).toArray(new String[0]);
        JComboBox<String> cmbEstado = TemaUI.combo(estados);
        cmbEstado.setSelectedItem(Propiedad.ESTADO_EN_REVISION);

        JTextField txtMts2 = TemaUI.campoTexto(15);
        JTextField txtPrecio = TemaUI.campoTexto(15);
        JTextField txtDireccion = TemaUI.campoTexto(24);
        JTextField txtDescripcion = TemaUI.campoTexto(24);

        int r = 0;
        addCampo(form, gbc, r++, "Tipo de inmueble *", cmbTipo);
        addCampo(form, gbc, r++, "Tipo de operacion *", cmbOperacion);
        addCampo(form, gbc, r++, esEdicion ? "Estado *" : "Estado inicial *", cmbEstado);
        addCampo(form, gbc, r++, "Superficie (m2) *", txtMts2);
        addCampo(form, gbc, r++, "Precio *", txtPrecio);
        addCampo(form, gbc, r++, "Direccion *", txtDireccion);
        addCampo(form, gbc, r++, "Descripcion", txtDescripcion);

        // Subformulario dinamico segun subclase de Propiedad
        CardLayout cardTipo = new CardLayout();
        JPanel panelEspecifico = new JPanel(cardTipo);
        panelEspecifico.setBackground(TemaUI.FILA_CEBRA);
        panelEspecifico.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Datos especificos del tipo de inmueble"),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        // Casa
        JTextField txtTipoCasa = TemaUI.campoTexto(18);
        JCheckBox chkUrbCerrada = new JCheckBox("Urbanizacion cerrada");
        chkUrbCerrada.setBackground(TemaUI.FILA_CEBRA);
        JPanel pCasa = new JPanel(new GridBagLayout());
        pCasa.setBackground(TemaUI.FILA_CEBRA);
        GridBagConstraints gSub = new GridBagConstraints();
        gSub.fill = GridBagConstraints.HORIZONTAL;
        addCampo(pCasa, gSub, 0, "Tipo de casa *", txtTipoCasa);
        addCampo(pCasa, gSub, 1, "Seguridad", chkUrbCerrada);

        // Apartamento
        JTextField txtTipoApto = TemaUI.campoTexto(18);
        JTextField txtPiso = TemaUI.campoTexto(10);
        JTextField txtNroApto = TemaUI.campoTexto(10);
        JSpinner spEstApto = new JSpinner(new SpinnerNumberModel(0, 0, 999, 1));
        JCheckBox chkMaletero = new JCheckBox("Incluye maletero");
        chkMaletero.setBackground(TemaUI.FILA_CEBRA);
        JPanel pApto = new JPanel(new GridBagLayout());
        pApto.setBackground(TemaUI.FILA_CEBRA);
        addCampo(pApto, gSub, 0, "Tipo apartamento *", txtTipoApto);
        addCampo(pApto, gSub, 1, "Piso *", txtPiso);
        addCampo(pApto, gSub, 2, "Nro. apartamento *", txtNroApto);
        addCampo(pApto, gSub, 3, "Estacionamientos", spEstApto);
        addCampo(pApto, gSub, 4, "Extras", chkMaletero);

        // Oficina
        JTextField txtTipoEdif = TemaUI.campoTexto(18);
        JSpinner spEstOfi = new JSpinner(new SpinnerNumberModel(0, 0, 999, 1));
        JCheckBox chkControlAcceso = new JCheckBox("Control de acceso");
        chkControlAcceso.setBackground(TemaUI.FILA_CEBRA);
        JPanel pOfi = new JPanel(new GridBagLayout());
        pOfi.setBackground(TemaUI.FILA_CEBRA);
        addCampo(pOfi, gSub, 0, "Tipo edificacion *", txtTipoEdif);
        addCampo(pOfi, gSub, 1, "Estacionamientos", spEstOfi);
        addCampo(pOfi, gSub, 2, "Seguridad", chkControlAcceso);

        // Terreno
        JTextField txtVarUrbana = TemaUI.campoTexto(18);
        JTextField txtTopografia = TemaUI.campoTexto(18);
        JPanel pTerreno = new JPanel(new GridBagLayout());
        pTerreno.setBackground(TemaUI.FILA_CEBRA);
        addCampo(pTerreno, gSub, 0, "Variable urbana *", txtVarUrbana);
        addCampo(pTerreno, gSub, 1, "Topografia *", txtTopografia);

        // Local comercial
        JTextField txtUbicacionLocal = TemaUI.campoTexto(18);
        JPanel pLocal = new JPanel(new GridBagLayout());
        pLocal.setBackground(TemaUI.FILA_CEBRA);
        addCampo(pLocal, gSub, 0, "Ubicacion del local *", txtUbicacionLocal);

        panelEspecifico.add(pCasa, "Casa");
        panelEspecifico.add(pApto, "Apartamento");
        panelEspecifico.add(pOfi, "Oficina");
        panelEspecifico.add(pTerreno, "Terreno");
        panelEspecifico.add(pLocal, "Local comercial");

        cmbTipo.addActionListener(e -> {
            cardTipo.show(panelEspecifico, (String) cmbTipo.getSelectedItem());
            dlg.pack();
        });

        if (esEdicion) {
            String tipoUi = tipoUiDe(existente.getTipoPropiedad());
            cmbTipo.setSelectedItem(tipoUi);
            cardTipo.show(panelEspecifico, tipoUi);
            cmbOperacion.setSelectedItem(existente.getTipoOperacion());
            cmbEstado.setSelectedItem(existente.getEstado());
            txtMts2.setText(existente.getMts2());
            txtPrecio.setText(java.math.BigDecimal.valueOf(existente.getPrecio()).stripTrailingZeros().toPlainString());
            txtDireccion.setText(existente.getDireccion());
            txtDescripcion.setText(existente.getDescripcion());

            if (existente instanceof Casa c) {
                txtTipoCasa.setText(c.getTipoDeCasa());
                chkUrbCerrada.setSelected(c.isUrbanizacionCerrada());
            } else if (existente instanceof Apartamento a) {
                txtTipoApto.setText(a.getTipoApto());
                txtPiso.setText(a.getPiso());
                txtNroApto.setText(a.getNroApto());
                spEstApto.setValue(a.getPuestosEstacionamiento());
                chkMaletero.setSelected(a.isTieneMaletero());
            } else if (existente instanceof Oficina o) {
                txtTipoEdif.setText(o.getTipoEdificacion());
                spEstOfi.setValue(o.getPuestosEstacionamiento());
                chkControlAcceso.setSelected(o.isControlDeAcesso());
            } else if (existente instanceof Terreno t) {
                txtVarUrbana.setText(t.getVarUrbanaTerreno());
                txtTopografia.setText(t.getTopografia());
            } else if (existente instanceof LocalComercial l) {
                txtUbicacionLocal.setText(l.getUbicacionLocal());
            }
        }

        gbc.gridx = 0;
        gbc.gridy = r;
        gbc.gridwidth = 2;
        gbc.insets = TemaUI.margen(10, 0, 4, 0);
        form.add(panelEspecifico, gbc);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        pie.setBackground(TemaUI.SECUNDARIO_BG);
        JButton btnCancelar = TemaUI.botonSecundario("Cancelar");
        btnCancelar.addActionListener(e -> dlg.dispose());
        JButton btnGuardar = TemaUI.botonPrimario(esEdicion ? "Guardar cambios" : "Guardar propiedad");
        btnGuardar.addActionListener(e -> {
            DialogosUI.ejecutar(dlg, () -> {
                String tipoSel = (String) cmbTipo.getSelectedItem();
                double precioVal;
                try {
                    precioVal = Double.parseDouble(txtPrecio.getText().trim().replace(',', '.'));
                } catch (NumberFormatException ex) {
                    throw new NegocioException("El precio debe ser un numero valido.");
                }

                if (esEdicion) {
                    Propiedad plantilla = PropiedadFactory.crear(tipoSel);
                    String tipoCanonico = plantilla.getTipoPropiedad();
                    CambiosPropiedad cambios = new CambiosPropiedad(
                            tipoCanonico,
                            (String) cmbOperacion.getSelectedItem(),
                            txtMts2.getText(),
                            precioVal,
                            txtDireccion.getText(),
                            txtDescripcion.getText(),
                            (String) cmbEstado.getSelectedItem(),
                            "CASA".equals(tipoCanonico) ? chkUrbCerrada.isSelected() : null,
                            "CASA".equals(tipoCanonico) ? txtTipoCasa.getText() : null,
                            "APARTAMENTO".equals(tipoCanonico) ? txtTipoApto.getText() : null,
                            "APARTAMENTO".equals(tipoCanonico) ? txtPiso.getText() : null,
                            "APARTAMENTO".equals(tipoCanonico) ? txtNroApto.getText() : null,
                            "APARTAMENTO".equals(tipoCanonico)
                                    ? (Integer) spEstApto.getValue()
                                    : ("OFICINA".equals(tipoCanonico) ? (Integer) spEstOfi.getValue() : null),
                            "APARTAMENTO".equals(tipoCanonico) ? chkMaletero.isSelected() : null,
                            "OFICINA".equals(tipoCanonico) ? txtTipoEdif.getText() : null,
                            "OFICINA".equals(tipoCanonico) ? chkControlAcceso.isSelected() : null,
                            "TERRENO".equals(tipoCanonico) ? txtVarUrbana.getText() : null,
                            "TERRENO".equals(tipoCanonico) ? txtTopografia.getText() : null,
                            "LOCAL_COMERCIAL".equals(tipoCanonico) ? txtUbicacionLocal.getText() : null);
                    propiedades.actualizar(existente.getIdPropiedad(), cambios);
                    dlg.dispose();
                    refrescar();
                    DialogosUI.info(this, "Actualizada",
                            "Propiedad #" + existente.getIdPropiedad() + " actualizada correctamente.");
                } else {
                    Propiedad p = PropiedadFactory.crear(tipoSel);
                    p.setTipoOperacion((String) cmbOperacion.getSelectedItem());
                    p.setEstado((String) cmbEstado.getSelectedItem());
                    p.setMts2(txtMts2.getText());
                    p.setPrecio(precioVal);
                    p.setDireccion(txtDireccion.getText());
                    p.setDescripcion(txtDescripcion.getText());

                    if (p instanceof Casa c) {
                        c.setTipoDeCasa(txtTipoCasa.getText());
                        c.setUrbanizacionCerrada(chkUrbCerrada.isSelected());
                    } else if (p instanceof Apartamento a) {
                        a.setTipoApto(txtTipoApto.getText());
                        a.setPiso(txtPiso.getText());
                        a.setNroApto(txtNroApto.getText());
                        a.setPuestosEstacionamiento((Integer) spEstApto.getValue());
                        a.setTieneMaletero(chkMaletero.isSelected());
                    } else if (p instanceof Oficina o) {
                        o.setTipoEdificacion(txtTipoEdif.getText());
                        o.setPuestosEstacionamiento((Integer) spEstOfi.getValue());
                        o.setControlDeAcesso(chkControlAcceso.isSelected());
                    } else if (p instanceof Terreno t) {
                        t.setVarUrbanaTerreno(txtVarUrbana.getText());
                        t.setTopografia(txtTopografia.getText());
                    } else if (p instanceof LocalComercial l) {
                        l.setUbicacionLocal(txtUbicacionLocal.getText());
                    }

                    propiedades.registrar(p);
                    dlg.dispose();
                    refrescar();
                    if (DialogosUI.confirmar(this, "Propiedad registrada (#" + p.getIdPropiedad() + ")",
                            "Propiedad creada con expediente PENDIENTE. ¿Desea abrir ahora su expediente para cargar los PDFs?")) {
                        abrirExpediente.accept(p.getIdPropiedad());
                    }
                }
            });
        });
        pie.add(btnCancelar);
        pie.add(btnGuardar);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(pie, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setMinimumSize(new Dimension(490, 480));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void addCampo(JPanel p, GridBagConstraints gbc, int fila, String etiqueta, JComponent comp) {
        gbc.gridy = fila;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0.38;
        gbc.insets = TemaUI.margen(4, 0, 4, 10);
        p.add(TemaUI.etiquetaCampo(etiqueta), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.62;
        gbc.insets = TemaUI.margen(4, 0, 4, 0);
        p.add(comp, gbc);
    }
}
