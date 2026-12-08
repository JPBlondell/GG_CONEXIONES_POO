package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.AuthService;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingConstants;

/** Ventana principal de la aplicacion GG Conexiones con navegacion lateral tipo Dashboard y vistas modulares. */
public class VentanaPrincipal extends JFrame {

    public static final String VISTA_LOGIN = "LOGIN";
    public static final String VISTA_DASHBOARD = "DASHBOARD";
    public static final String VISTA_PROPIEDADES = "PROPIEDADES";
    public static final String VISTA_PROPIETARIOS = "PROPIETARIOS";
    public static final String VISTA_ASOCIACIONES = "ASOCIACIONES";
    public static final String VISTA_EXPEDIENTES = "EXPEDIENTES";

    private final AuthService auth;
    private final CardLayout raizLayout = new CardLayout();
    private final JPanel raizPanel = new JPanel(raizLayout);

    private final CardLayout contenidoLayout = new CardLayout();
    private final JPanel contenidoPanel = new JPanel(contenidoLayout);
    private final Map<String, JButton> botonesNav = new LinkedHashMap<>();

    private final JLabel lblUsuarioSidebar = new JLabel("Asesor");
    private final JLabel lblCorreoSidebar = new JLabel("");

    private final PanelDashboard panelDashboard;
    private final PanelPropiedades panelPropiedades;
    private final PanelPropietarios panelPropietarios;
    private final PanelAsociaciones panelAsociaciones;
    private final PanelExpedientes panelExpedientes;

    public VentanaPrincipal(AuthService auth, PropiedadService propiedades, PropietarioService propietarios,
                            AsociacionService asociaciones, ExpedienteService expedientes,
                            AlmacenamientoDocumentos almacenamiento) {
        super("GG Conexiones - Gestion Inmobiliaria y Control Documental");
        this.auth = auth;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1140, 720));
        setSize(1240, 780);
        setLocationRelativeTo(null);

        this.panelDashboard = new PanelDashboard(auth, propiedades, propietarios, expedientes,
                this::mostrarVista, this::abrirExpedienteDePropiedad);
        this.panelPropiedades = new PanelPropiedades(propiedades, asociaciones, this::abrirExpedienteDePropiedad);
        this.panelPropietarios = new PanelPropietarios(propietarios, expedientes);
        this.panelAsociaciones = new PanelAsociaciones(propiedades, propietarios, asociaciones);
        this.panelExpedientes = new PanelExpedientes(propiedades, propietarios, asociaciones, expedientes, almacenamiento);

        PanelLogin panelLogin = new PanelLogin(auth, this::alIniciarSesion);

        JPanel shellApp = construirShellAplicacion();
        raizPanel.add(panelLogin, VISTA_LOGIN);
        raizPanel.add(shellApp, "APP");
        setContentPane(raizPanel);

        raizLayout.show(raizPanel, VISTA_LOGIN);
    }

    private JPanel construirShellAplicacion() {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(TemaUI.FONDO_APP);

        // Barra lateral (Sidebar) con identidad corporativa GG Conexiones (#141E36)
        JPanel sidebar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                TemaUI.pintarArteArquitectonico(g2, getWidth(), getHeight(), 22);
                g2.dispose();
            }
        };
        sidebar.setBackground(TemaUI.FONDO_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(275, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0x22, 0x2F, 0x4E)));
        sidebar.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Tarjeta superior del logotipo sobre blanco limpio con acento dorado (#F59600)
        JPanel brandBox = new JPanel(new BorderLayout());
        brandBox.setBackground(TemaUI.FONDO_TARJETA);
        brandBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, TemaUI.ACENTO_DORADO),
                BorderFactory.createEmptyBorder(14, 8, 12, 8)));

        JLabel lblLogo = new JLabel("GG CONEXIONES", SwingConstants.CENTER);
        lblLogo.setFont(TemaUI.FUENTE_SUBTITULO);
        lblLogo.setForeground(TemaUI.PRIMARIO);
        ImageIcon logo = TemaUI.cargarLogo(205, 76);
        if (logo != null) {
            lblLogo.setIcon(logo);
            lblLogo.setText("");
        }
        brandBox.add(lblLogo, BorderLayout.CENTER);
        brandBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Bloque de perfil del asesor + menu
        JPanel topSidebar = new JPanel();
        topSidebar.setLayout(new BoxLayout(topSidebar, BoxLayout.Y_AXIS));
        topSidebar.setOpaque(false);
        topSidebar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel perfilPanel = new JPanel();
        perfilPanel.setLayout(new BoxLayout(perfilPanel, BoxLayout.Y_AXIS));
        perfilPanel.setOpaque(false);
        perfilPanel.setBorder(BorderFactory.createEmptyBorder(16, 10, 12, 10));

        JLabel lblRol = new JLabel("ASESOR INMOBILIARIO");
        lblRol.setFont(TemaUI.FUENTE_BADGE);
        lblRol.setForeground(TemaUI.ACENTO_DORADO);
        lblRol.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblUsuarioSidebar.setFont(TemaUI.FUENTE_CUERPO_BOLD);
        lblUsuarioSidebar.setForeground(Color.WHITE);
        lblUsuarioSidebar.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblCorreoSidebar.setFont(TemaUI.FUENTE_PEQUENA);
        lblCorreoSidebar.setForeground(new Color(0x9E, 0xA8, 0xBD));
        lblCorreoSidebar.setAlignmentX(Component.LEFT_ALIGNMENT);

        perfilPanel.add(lblRol);
        perfilPanel.add(Box.createVerticalStrut(4));
        perfilPanel.add(lblUsuarioSidebar);
        perfilPanel.add(Box.createVerticalStrut(2));
        perfilPanel.add(lblCorreoSidebar);

        JPanel divisor = new JPanel();
        divisor.setBackground(new Color(0x25, 0x33, 0x54));
        divisor.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        divisor.setPreferredSize(new Dimension(255, 1));

        // Menu de navegacion
        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setOpaque(false);
        menu.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.setBorder(BorderFactory.createEmptyBorder(16, 8, 12, 8));

        agregarItemNav(menu, VISTA_DASHBOARD, "Resumen General");
        agregarItemNav(menu, VISTA_PROPIEDADES, "Propiedades");
        agregarItemNav(menu, VISTA_PROPIETARIOS, "Propietarios");
        agregarItemNav(menu, VISTA_ASOCIACIONES, "Asociar Propietario");
        agregarItemNav(menu, VISTA_EXPEDIENTES, "Expedientes y PDFs");

        topSidebar.add(brandBox);
        topSidebar.add(perfilPanel);
        topSidebar.add(divisor);
        topSidebar.add(menu);

        // Acciones de cuenta (parte inferior del sidebar)
        JPanel bottomSidebar = new JPanel(new GridLayout(3, 1, 0, 7));
        bottomSidebar.setOpaque(false);
        bottomSidebar.setBorder(BorderFactory.createEmptyBorder(12, 8, 18, 8));

        JButton btnRecargar = botonSidebarSecundario("Recargar datos BD");
        btnRecargar.addActionListener(e -> DialogosUI.ejecutar(this, () -> {
            auth.recargarContexto();
            refrescarTodasLasVistas();
            DialogosUI.info(this, "Sincronizado", "Datos recargados desde la base de datos.");
        }));

        JButton btnClave = botonSidebarSecundario("Cambiar contrasena");
        btnClave.addActionListener(e -> dialogoCambiarClave());

        JButton btnSalir = botonSidebarSecundario("Cerrar sesion");
        btnSalir.setForeground(new Color(0xFC, 0xA5, 0xA5));
        btnSalir.addActionListener(e -> {
            auth.logout();
            raizLayout.show(raizPanel, VISTA_LOGIN);
        });

        bottomSidebar.add(btnRecargar);
        bottomSidebar.add(btnClave);
        bottomSidebar.add(btnSalir);

        sidebar.add(topSidebar, BorderLayout.NORTH);
        sidebar.add(bottomSidebar, BorderLayout.SOUTH);

        // Area principal de contenido con fondo descansado (#F5F6F8)
        contenidoPanel.setBackground(TemaUI.FONDO_APP);
        contenidoPanel.setBorder(BorderFactory.createEmptyBorder(22, 10, 22, 10));
        contenidoPanel.add(panelDashboard, VISTA_DASHBOARD);
        contenidoPanel.add(panelPropiedades, VISTA_PROPIEDADES);
        contenidoPanel.add(panelPropietarios, VISTA_PROPIETARIOS);
        contenidoPanel.add(panelAsociaciones, VISTA_ASOCIACIONES);
        contenidoPanel.add(panelExpedientes, VISTA_EXPEDIENTES);

        shell.add(sidebar, BorderLayout.WEST);
        shell.add(contenidoPanel, BorderLayout.CENTER);
        return shell;
    }

    private void agregarItemNav(JPanel menu, String clave, String etiqueta) {
        JButton btn = new JButton(etiqueta) {
            private boolean hover = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
            }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean activa = Boolean.TRUE.equals(getClientProperty("activa"));
                if (activa) {
                    g2.setColor(TemaUI.SIDEBAR_ACTIVO);
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                    // Indicador lateral dorado (#F59600)
                    g2.setColor(TemaUI.ACENTO_DORADO);
                    g2.fill(new RoundRectangle2D.Double(0, 6, 4, getHeight() - 12, 4, 4));
                } else if (hover) {
                    g2.setColor(TemaUI.SIDEBAR_HOVER);
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.putClientProperty("activa", false);
        btn.setFont(TemaUI.FUENTE_CUERPO_BOLD);
        btn.setForeground(new Color(0xD0, 0xD7, 0xE5));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 8));
        btn.addActionListener(e -> mostrarVista(clave));
        botonesNav.put(clave, btn);
        menu.add(btn);
        menu.add(Box.createVerticalStrut(5));
    }

    private JButton botonSidebarSecundario(String texto) {
        JButton b = new JButton(texto) {
            private boolean hover = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
            }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hover ? new Color(0x28, 0x39, 0x61) : TemaUI.SIDEBAR_HOVER);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(TemaUI.FUENTE_PEQUENA);
        b.setForeground(new Color(0xD0, 0xD7, 0xE5));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return b;
    }

    private void alIniciarSesion() {
        Asesor a = auth.requerirAsesor();
        lblUsuarioSidebar.setText(a.getNombres() + " " + a.getApellidos());
        lblCorreoSidebar.setText(a.getCorreo());
        raizLayout.show(raizPanel, "APP");
        mostrarVista(VISTA_DASHBOARD);
    }

    public void mostrarVista(String vista) {
        botonesNav.forEach((k, btn) -> {
            boolean activa = k.equals(vista);
            btn.putClientProperty("activa", activa);
            btn.setForeground(activa ? Color.WHITE : new Color(0xC5, 0xCE, 0xDF));
            btn.repaint();
        });
        switch (vista) {
            case VISTA_DASHBOARD -> panelDashboard.refrescar();
            case VISTA_PROPIEDADES -> panelPropiedades.refrescar();
            case VISTA_PROPIETARIOS -> panelPropietarios.refrescar();
            case VISTA_ASOCIACIONES -> panelAsociaciones.refrescar();
            case VISTA_EXPEDIENTES -> panelExpedientes.refrescar();
            default -> { }
        }
        contenidoLayout.show(contenidoPanel, vista);
    }

    private void abrirExpedienteDePropiedad(String idPropiedad) {
        mostrarVista(VISTA_EXPEDIENTES);
        panelExpedientes.seleccionarPropiedad(idPropiedad);
    }

    private void refrescarTodasLasVistas() {
        panelDashboard.refrescar();
        panelPropiedades.refrescar();
        panelPropietarios.refrescar();
        panelAsociaciones.refrescar();
        panelExpedientes.refrescar();
    }

    private void dialogoCambiarClave() {
        JPasswordField txtActual = TemaUI.campoClave(18);
        JPasswordField txtNueva = TemaUI.campoClave(18);
        JPanel p = new JPanel(new GridLayout(4, 1, 0, 6));
        p.setBackground(Color.WHITE);
        p.add(TemaUI.etiquetaCampo("Contrasena actual:"));
        p.add(txtActual);
        p.add(TemaUI.etiquetaCampo("Nueva contrasena (min. 8 caracteres):"));
        p.add(txtNueva);

        int res = JOptionPane.showConfirmDialog(this, p, "Cambiar contrasena",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            DialogosUI.ejecutar(this, () -> {
                auth.cambiarContrasena(new String(txtActual.getPassword()), new String(txtNueva.getPassword()));
                DialogosUI.info(this, "Contrasena actualizada", "Su contrasena ha sido modificada.");
            });
        }
    }
}
