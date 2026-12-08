package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.service.AuthService;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Panel de resumen ejecutivo (Dashboard) GG Conexiones con indicadores clave y accesos directos. */
public class PanelDashboard extends JPanel {

    private final AuthService auth;
    private final PropiedadService propiedades;
    private final PropietarioService propietarios;
    private final ExpedienteService expedientes;
    private final Consumer<String> navegar;
    private final Consumer<String> abrirExpedientePropiedad;

    private final JLabel lblBienvenida = TemaUI.titulo("Resumen General");
    private final JLabel lblSubtitulo = TemaUI.textoSecundario("");
    private final JLabel kpiPropiedades = crearValorKpi();
    private final JLabel kpiCompletos = crearValorKpi();
    private final JLabel kpiPendientes = crearValorKpi();
    private final JLabel kpiPropietarios = crearValorKpi();

    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new String[]{"ID", "Tipo", "Operacion", "Direccion", "Estado", "Expediente", "Pendientes"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modeloTabla);

    public PanelDashboard(AuthService auth, PropiedadService propiedades, PropietarioService propietarios,
                          ExpedienteService expedientes, Consumer<String> navegar,
                          Consumer<String> abrirExpedientePropiedad) {
        this.auth = auth;
        this.propiedades = propiedades;
        this.propietarios = propietarios;
        this.expedientes = expedientes;
        this.navegar = navegar;
        this.abrirExpedientePropiedad = abrirExpedientePropiedad;

        setLayout(new BorderLayout(0, 18));
        setBackground(TemaUI.FONDO_APP);

        // Top header + acciones rapidas
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        lblBienvenida.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblSubtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel acento = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(TemaUI.PRIMARIO);
                g2.fillRoundRect(0, 0, 44, 3, 3, 3);
                g2.setColor(TemaUI.ACENTO_DORADO);
                g2.fillRoundRect(48, 0, 22, 3, 3, 3);
                g2.dispose();
            }
        };
        acento.setOpaque(false);
        acento.setPreferredSize(new java.awt.Dimension(90, 5));
        acento.setMaximumSize(new java.awt.Dimension(90, 5));
        acento.setAlignmentX(Component.LEFT_ALIGNMENT);

        textos.add(lblBienvenida);
        textos.add(Box.createVerticalStrut(3));
        textos.add(lblSubtitulo);
        textos.add(Box.createVerticalStrut(7));
        textos.add(acento);

        JPanel accionesRapidas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        accionesRapidas.setOpaque(false);
        JButton btnNuevoProp = TemaUI.botonSecundario("+ Nuevo propietario");
        btnNuevoProp.addActionListener(e -> navegar.accept(VentanaPrincipal.VISTA_PROPIETARIOS));
        JButton btnNuevaProp = TemaUI.botonAcento("+ Nueva propiedad");
        btnNuevaProp.addActionListener(e -> navegar.accept(VentanaPrincipal.VISTA_PROPIEDADES));
        accionesRapidas.add(btnNuevoProp);
        accionesRapidas.add(btnNuevaProp);

        top.add(textos, BorderLayout.WEST);
        top.add(accionesRapidas, BorderLayout.EAST);

        // Fila de tarjetas KPI con estetica GG Conexiones
        JPanel filaKpis = new JPanel(new GridLayout(1, 4, 16, 0));
        filaKpis.setOpaque(false);
        filaKpis.add(tarjetaKpi("Propiedades gestionadas", kpiPropiedades, TemaUI.PRIMARIO, "Cartera activa"));
        filaKpis.add(tarjetaKpi("Expedientes completos", kpiCompletos, TemaUI.EXITO, "Listos para cierre"));
        filaKpis.add(tarjetaKpi("Expedientes pendientes", kpiPendientes, TemaUI.ACENTO_DORADO, "Requieren gestion"));
        filaKpis.add(tarjetaKpi("Propietarios vinculados", kpiPropietarios, TemaUI.TEXTO_SECUNDARIO, "Personas y empresas"));

        // Tabla de estado de expedientes
        JPanel cardTabla = TemaUI.tarjeta(true);
        cardTabla.setLayout(new BorderLayout(0, 12));

        JPanel cabTabla = new JPanel(new BorderLayout());
        cabTabla.setOpaque(false);
        cabTabla.add(TemaUI.subtitulo("Estado de expedientes de mis inmuebles"), BorderLayout.WEST);

        JButton btnIrExpediente = TemaUI.botonPrimario("Gestionar expediente seleccionado");
        btnIrExpediente.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) {
                DialogosUI.error(this, "Seleccione una propiedad de la tabla.");
                return;
            }
            String id = (String) modeloTabla.getValueAt(fila, 0);
            abrirExpedientePropiedad.accept(id);
        });
        cabTabla.add(btnIrExpediente, BorderLayout.EAST);

        cardTabla.add(cabTabla, BorderLayout.NORTH);
        cardTabla.add(TemaUI.scrollTabla(tabla), BorderLayout.CENTER);
        tabla.getColumnModel().getColumn(0).setMaxWidth(60);
        tabla.getColumnModel().getColumn(4).setCellRenderer(TemaUI.rendererEstado());
        tabla.getColumnModel().getColumn(5).setCellRenderer(TemaUI.rendererEstado());

        JPanel centro = new JPanel(new BorderLayout(0, 18));
        centro.setOpaque(false);
        centro.add(filaKpis, BorderLayout.NORTH);
        centro.add(cardTabla, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
    }

    private static JLabel crearValorKpi() {
        JLabel l = new JLabel("0");
        l.setFont(new Font("SansSerif", Font.BOLD, 30));
        return l;
    }

    private JPanel tarjetaKpi(String titulo, JLabel valor, Color acento, String subNota) {
        JPanel card = TemaUI.tarjeta(false);
        card.setLayout(new BorderLayout(0, 6));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        JLabel lbl = TemaUI.textoSecundario(titulo.toUpperCase());
        lbl.setFont(TemaUI.FUENTE_BADGE);

        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(acento);
                g2.fillOval(0, 2, 10, 10);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new java.awt.Dimension(12, 14));
        topRow.add(lbl, BorderLayout.WEST);
        topRow.add(dot, BorderLayout.EAST);

        valor.setForeground(TemaUI.TEXTO_PRINCIPAL);

        // Pie estilo banda corporativa del post GG Conexiones (#0B2265)
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        footer.setBackground(TemaUI.PRIMARIO);
        JLabel lblNota = new JLabel(subNota);
        lblNota.setFont(TemaUI.FUENTE_BADGE);
        lblNota.setForeground(Color.WHITE);
        footer.add(lblNota);

        card.add(topRow, BorderLayout.NORTH);
        card.add(valor, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    public void refrescar() {
        if (!auth.estaAutenticado()) {
            return;
        }
        Asesor a = auth.requerirAsesor();
        lblBienvenida.setText("Hola, " + a.getNombres() + " " + a.getApellidos());
        lblSubtitulo.setText("Panel de control inmobiliario GG Conexiones (" + a.getCorreo() + ")");

        List<Propiedad> listaProps = propiedades.listarMisPropiedades();
        List<Persona> listaPers = propietarios.listarMisPropietarios();

        long completos = listaProps.stream()
                .filter(p -> Propiedad.EXPEDIENTE_COMPLETO.equals(p.getEstadoExpediente())).count();
        long pendientes = listaProps.size() - completos;

        kpiPropiedades.setText(String.valueOf(listaProps.size()));
        kpiCompletos.setText(String.valueOf(completos));
        kpiPendientes.setText(String.valueOf(pendientes));
        kpiPropietarios.setText(String.valueOf(listaPers.size()));

        modeloTabla.setRowCount(0);
        for (Propiedad p : listaProps) {
            int porAuditar = expedientes.documentosPorAuditar(p.getIdPropiedad()).size();
            String nota = porAuditar > 0 ? porAuditar + " doc(s) por auditar" : "Al dia";
            modeloTabla.addRow(new Object[]{
                    p.getIdPropiedad(),
                    p.getTipoPropiedad(),
                    p.getTipoOperacion(),
                    p.getDireccion(),
                    p.getEstado(),
                    p.getEstadoExpediente(),
                    nota
            });
        }
    }
}
