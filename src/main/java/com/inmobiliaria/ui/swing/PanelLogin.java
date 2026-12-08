package com.inmobiliaria.ui.swing;

import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.service.AuthService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** Pantalla de autenticacion GG Conexiones con diseno editorial dividido y cambio fluido de vistas. */
public class PanelLogin extends JPanel {

    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_REGISTRO = "REGISTRO";
    private static final String CARD_RECUPERAR = "RECUPERAR";

    private final AuthService auth;
    private final Runnable alAutenticar;
    private final CardLayout cards = new CardLayout();
    private final JPanel contenedorCards = new JPanel(cards);

    // Login
    private final JTextField txtLoginCorreo = TemaUI.campoTexto(24);
    private final JPasswordField txtLoginClave = TemaUI.campoClave(24);

    // Registro
    private final JTextField txtRegNombres = TemaUI.campoTexto(24);
    private final JTextField txtRegApellidos = TemaUI.campoTexto(24);
    private final JTextField txtRegCorreo = TemaUI.campoTexto(24);
    private final JTextField txtRegTelefono = TemaUI.campoTexto(24);
    private final JPasswordField txtRegClave = TemaUI.campoClave(24);

    // Recuperar
    private final JTextField txtRecCorreo = TemaUI.campoTexto(24);

    public PanelLogin(AuthService auth, Runnable alAutenticar) {
        this.auth = auth;
        this.alAutenticar = alAutenticar;
        setLayout(new GridBagLayout());
        setBackground(TemaUI.FONDO_APP);

        // Contenedor principal dividido (Izquierda: Marca GG Conexiones | Derecha: Formularios)
        JPanel tarjetaMaestra = new JPanel(new GridLayout(1, 2)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D rr = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(TemaUI.FONDO_TARJETA);
                g2.fill(rr);
                g2.setColor(TemaUI.BORDE);
                g2.draw(rr);
                g2.dispose();
            }
        };
        tarjetaMaestra.setOpaque(false);
        tarjetaMaestra.setPreferredSize(new Dimension(860, 510));

        // Panel Izquierdo: Identidad artistica GG Conexiones
        JPanel panelMarca = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(TemaUI.FONDO_SIDEBAR);
                g2.fillRoundRect(0, 0, getWidth() + 12, getHeight(), 16, 16);
                // Siluetas arquitectonicas en #F59600 del logo GG Conexiones
                TemaUI.pintarArteArquitectonico(g2, getWidth(), getHeight(), 95);
                g2.dispose();
            }
        };
        panelMarca.setOpaque(false);
        panelMarca.setBorder(BorderFactory.createEmptyBorder(34, 32, 34, 32));

        JPanel contenidoMarca = new JPanel();
        contenidoMarca.setLayout(new BoxLayout(contenidoMarca, BoxLayout.Y_AXIS));
        contenidoMarca.setOpaque(false);

        // Contenedor blanco elegante para el logotipo oficial
        JPanel logoCard = new JPanel(new BorderLayout());
        logoCard.setBackground(Color.WHITE);
        logoCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, TemaUI.ACENTO_DORADO),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)));
        logoCard.setMaximumSize(new Dimension(360, 120));
        logoCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblLogo = new JLabel("GG CONEXIONES", SwingConstants.CENTER);
        lblLogo.setFont(TemaUI.FUENTE_TITULO);
        lblLogo.setForeground(TemaUI.PRIMARIO);
        ImageIcon iconLogo = TemaUI.cargarLogo(290, 95);
        if (iconLogo != null) {
            lblLogo.setIcon(iconLogo);
            lblLogo.setText("");
        }
        logoCard.add(lblLogo, BorderLayout.CENTER);

        // Banda estilo post de Instagram ("GESTION INMOBILIARIA")
        JPanel bandaPost = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        bandaPost.setBackground(TemaUI.PRIMARIO);
        bandaPost.setMaximumSize(new Dimension(360, 34));
        bandaPost.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblBanda = new JLabel("GESTION INMOBILIARIA INTEGRAL");
        lblBanda.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblBanda.setForeground(Color.WHITE);
        bandaPost.add(lblBanda);

        JLabel lblDesc = new JLabel("<html><div style='width:310px; color:#D0D7E5; line-height:1.4;'>"
                + "Plataforma interna de control documental, expedientes legales y administracion de cartera de propiedades."
                + "</div></html>");
        lblDesc.setFont(TemaUI.FUENTE_CUERPO);
        lblDesc.setAlignmentX(Component.LEFT_ALIGNMENT);

        contenidoMarca.add(logoCard);
        contenidoMarca.add(Box.createVerticalStrut(22));
        contenidoMarca.add(bandaPost);
        contenidoMarca.add(Box.createVerticalStrut(14));
        contenidoMarca.add(lblDesc);

        panelMarca.add(contenidoMarca, BorderLayout.NORTH);

        // Panel Derecho: Formularios limpios
        JPanel panelDerecho = new JPanel(new BorderLayout(0, 14));
        panelDerecho.setOpaque(false);
        panelDerecho.setBorder(BorderFactory.createEmptyBorder(30, 34, 28, 34));

        JPanel header = TemaUI.encabezadoSeccion("Portal de Asesores", "Ingrese sus credenciales corporativas para continuar");

        contenedorCards.setOpaque(false);
        contenedorCards.add(crearCardLogin(), CARD_LOGIN);
        contenedorCards.add(crearCardRegistro(), CARD_REGISTRO);
        contenedorCards.add(crearCardRecuperar(), CARD_RECUPERAR);

        panelDerecho.add(header, BorderLayout.NORTH);
        panelDerecho.add(contenedorCards, BorderLayout.CENTER);

        tarjetaMaestra.add(panelMarca);
        tarjetaMaestra.add(panelDerecho);
        add(tarjetaMaestra);
    }

    private JPanel crearCardLogin() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        gbc.gridy = 0;
        gbc.insets = TemaUI.margen(6, 0, 4, 0);
        p.add(TemaUI.etiquetaCampo("Correo electronico"), gbc);

        gbc.gridy = 1;
        gbc.insets = TemaUI.margen(0, 0, 14, 0);
        p.add(txtLoginCorreo, gbc);

        gbc.gridy = 2;
        gbc.insets = TemaUI.margen(0, 0, 4, 0);
        p.add(TemaUI.etiquetaCampo("Contrasena"), gbc);

        gbc.gridy = 3;
        gbc.insets = TemaUI.margen(0, 0, 20, 0);
        p.add(txtLoginClave, gbc);

        JButton btnEntrar = TemaUI.botonPrimario("Iniciar sesion");
        btnEntrar.addActionListener(e -> hacerLogin());
        txtLoginClave.addActionListener(e -> hacerLogin());

        gbc.gridy = 4;
        gbc.insets = TemaUI.margen(0, 0, 16, 0);
        p.add(btnEntrar, gbc);

        JPanel enlaces = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        enlaces.setOpaque(false);
        JButton btnReg = TemaUI.botonSecundario("Registrar asesor");
        btnReg.addActionListener(e -> cards.show(contenedorCards, CARD_REGISTRO));
        JButton btnRec = TemaUI.botonSecundario("Olvide mi clave");
        btnRec.addActionListener(e -> {
            txtRecCorreo.setText(txtLoginCorreo.getText().trim());
            cards.show(contenedorCards, CARD_RECUPERAR);
        });
        enlaces.add(btnReg);
        enlaces.add(btnRec);

        gbc.gridy = 5;
        gbc.insets = TemaUI.margen(4, 0, 0, 0);
        p.add(enlaces, gbc);
        return p;
    }

    private JPanel crearCardRegistro() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        agregarFilaCampo(p, gbc, 0, "Nombres", txtRegNombres);
        agregarFilaCampo(p, gbc, 1, "Apellidos", txtRegApellidos);
        agregarFilaCampo(p, gbc, 2, "Correo", txtRegCorreo);
        agregarFilaCampo(p, gbc, 3, "Telefono", txtRegTelefono);
        agregarFilaCampo(p, gbc, 4, "Contrasena (min. 8)", txtRegClave);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        JButton btnVolver = TemaUI.botonSecundario("Volver");
        btnVolver.addActionListener(e -> cards.show(contenedorCards, CARD_LOGIN));
        JButton btnGuardar = TemaUI.botonPrimario("Crear cuenta");
        btnGuardar.addActionListener(e -> hacerRegistro());
        acciones.add(btnVolver);
        acciones.add(btnGuardar);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = TemaUI.margen(14, 0, 0, 0);
        p.add(acciones, gbc);
        return p;
    }

    private void agregarFilaCampo(JPanel p, GridBagConstraints gbc, int fila, String label, JTextField campo) {
        gbc.gridy = fila;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0.38;
        gbc.insets = TemaUI.margen(4, 0, 4, 8);
        p.add(TemaUI.etiquetaCampo(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.62;
        gbc.insets = TemaUI.margen(4, 0, 4, 0);
        p.add(campo, gbc);
    }

    private JPanel crearCardRecuperar() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        gbc.gridy = 0;
        gbc.insets = TemaUI.margen(0, 0, 8, 0);
        p.add(TemaUI.subtitulo("Recuperar contrasena"), gbc);

        gbc.gridy = 1;
        gbc.insets = TemaUI.margen(0, 0, 14, 0);
        p.add(TemaUI.textoSecundario("Se generara una clave temporal para su correo registrado."), gbc);

        gbc.gridy = 2;
        gbc.insets = TemaUI.margen(0, 0, 4, 0);
        p.add(TemaUI.etiquetaCampo("Correo del asesor"), gbc);

        gbc.gridy = 3;
        gbc.insets = TemaUI.margen(0, 0, 18, 0);
        p.add(txtRecCorreo, gbc);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        JButton btnVolver = TemaUI.botonSecundario("Cancelar");
        btnVolver.addActionListener(e -> cards.show(contenedorCards, CARD_LOGIN));
        JButton btnEnviar = TemaUI.botonPrimario("Generar clave temporal");
        btnEnviar.addActionListener(e -> hacerRecuperacion());
        acciones.add(btnVolver);
        acciones.add(btnEnviar);

        gbc.gridy = 4;
        gbc.insets = TemaUI.margen(0, 0, 0, 0);
        p.add(acciones, gbc);
        return p;
    }

    private void hacerLogin() {
        String correo = txtLoginCorreo.getText();
        String clave = new String(txtLoginClave.getPassword());
        DialogosUI.ejecutar(this, () -> {
            auth.login(correo, clave);
            txtLoginClave.setText("");
            alAutenticar.run();
        });
    }

    private void hacerRegistro() {
        String nombres = txtRegNombres.getText();
        String apellidos = txtRegApellidos.getText();
        String correo = txtRegCorreo.getText();
        String tel = txtRegTelefono.getText();
        String clave = new String(txtRegClave.getPassword());
        DialogosUI.ejecutar(this, () -> {
            Asesor a = auth.registrarAsesor(nombres, apellidos, correo, clave, tel);
            DialogosUI.info(this, "Registro exitoso",
                    "Asesor registrado con ID #" + a.getIdAsesor() + ". Ya puede iniciar sesion.");
            txtLoginCorreo.setText(a.getCorreo());
            txtRegNombres.setText("");
            txtRegApellidos.setText("");
            txtRegCorreo.setText("");
            txtRegTelefono.setText("");
            txtRegClave.setText("");
            cards.show(contenedorCards, CARD_LOGIN);
        });
    }

    private void hacerRecuperacion() {
        String correo = txtRecCorreo.getText();
        DialogosUI.ejecutar(this, () -> {
            auth.reestablecerContrasenia(correo);
            txtLoginCorreo.setText(correo.trim());
            cards.show(contenedorCards, CARD_LOGIN);
        });
    }
}
