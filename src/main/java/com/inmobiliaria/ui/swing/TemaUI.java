package com.inmobiliaria.ui.swing;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Sistema de Diseno Corporativo - GG Conexiones.
 * Paleta oficial (#F5F6F8, #141E36, #5C6475, #F59600, #0B2265) optimizada para
 * ergonomia visual en jornadas laborales prolongadas sin fatiga ocular.
 */
public final class TemaUI {

    // Paleta Corporativa GG Conexiones
    public static final Color FONDO_APP        = new Color(0xF5, 0xF6, 0xF8); // #F5F6F8 Blanco frio descansado
    public static final Color FONDO_TARJETA    = new Color(0xFF, 0xFF, 0xFF); // #FFFFFF Superficie elevada
    public static final Color FONDO_SIDEBAR    = new Color(0x14, 0x1E, 0x36); // #141E36 Azul marino profundo
    public static final Color SIDEBAR_HOVER    = new Color(0x1E, 0x2C, 0x4D); // Elevacion sutil en sidebar
    public static final Color SIDEBAR_ACTIVO   = new Color(0x0B, 0x22, 0x65); // #0B2265 Azul corporativo GG

    public static final Color PRIMARIO         = new Color(0x0B, 0x22, 0x65); // #0B2265 Azul corporativo GG
    public static final Color PRIMARIO_HOVER   = new Color(0x14, 0x34, 0x8E); // Hover suave
    public static final Color ACENTO_DORADO    = new Color(0xF5, 0x96, 0x00); // #F59600 Ambar arquitectonico
    public static final Color ACENTO_HOVER     = new Color(0xDC, 0x86, 0x00); // Hover ambar
    public static final Color DORADO_SUAVE     = new Color(0xFF, 0xF5, 0xE6); // Tinte suave seleccion tabla

    public static final Color SECUNDARIO_BG    = new Color(0xEE, 0xF1, 0xF6); // Superficie secundaria neutra
    public static final Color SECUNDARIO_FG    = new Color(0x14, 0x1E, 0x36); // #141E36
    public static final Color TEXTO_PRINCIPAL  = new Color(0x14, 0x1E, 0x36); // #141E36 Contraste ergonomico
    public static final Color TEXTO_SECUNDARIO = new Color(0x5C, 0x64, 0x75); // #5C6475 Gris pizarra

    // Estados semanticos equilibrados (baja saturacion para evitar cansancio visual)
    public static final Color PELIGRO          = new Color(0xC5, 0x22, 0x1F);
    public static final Color EXITO            = new Color(0x15, 0x7F, 0x3D);
    public static final Color ADVERTENCIA      = new Color(0xC2, 0x74, 0x00);

    public static final Color BORDE            = new Color(0xDC, 0xE1, 0xEA);
    public static final Color FILA_CEBRA       = new Color(0xF9, 0xFA, 0xFC);
    public static final Color SELECCION_TABLA  = new Color(0xE8, 0xEE, 0xFA);

    // Tipografia consistente
    private static final String FAMILIA = "SansSerif";
    public static final Font FUENTE_TITULO      = new Font(FAMILIA, Font.BOLD, 21);
    public static final Font FUENTE_SUBTITULO   = new Font(FAMILIA, Font.BOLD, 14);
    public static final Font FUENTE_CUERPO      = new Font(FAMILIA, Font.PLAIN, 13);
    public static final Font FUENTE_CUERPO_BOLD = new Font(FAMILIA, Font.BOLD, 13);
    public static final Font FUENTE_PEQUENA     = new Font(FAMILIA, Font.PLAIN, 12);
    public static final Font FUENTE_BADGE       = new Font(FAMILIA, Font.BOLD, 11);

    private TemaUI() {
    }

    public static void inicializarLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
        }
        UIManager.put("Panel.background", FONDO_APP);
        UIManager.put("OptionPane.background", FONDO_TARJETA);
        UIManager.put("OptionPane.messageForeground", TEXTO_PRINCIPAL);
        UIManager.put("OptionPane.messageFont", FUENTE_CUERPO);
        UIManager.put("OptionPane.buttonFont", FUENTE_CUERPO_BOLD);
    }

    /** Carga el logotipo corporativo escalado suavemente desde /images/logo_gg.png */
    public static ImageIcon cargarLogo(int maxAncho, int maxAlto) {
        try {
            URL url = TemaUI.class.getResource("/images/logo_gg.png");
            if (url == null) return null;
            ImageIcon raw = new ImageIcon(url);
            int w = raw.getIconWidth();
            int h = raw.getIconHeight();
            if (w <= 0 || h <= 0) return null;
            double escala = Math.min((double) maxAncho / w, (double) maxAlto / h);
            int nw = Math.max(1, (int) Math.round(w * escala));
            int nh = Math.max(1, (int) Math.round(h * escala));
            Image scaled = raw.getImage().getScaledInstance(nw, nh, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        } catch (Exception e) {
            return null;
        }
    }

    /** Tarjeta blanca con bordes redondeados suaves y borde limpio. */
    public static JPanel tarjeta() {
        return tarjeta(false);
    }

    /** Tarjeta corporativa GG Conexiones con opcion de banda superior arquitectonica (#0B2265 + #F59600). */
    public static JPanel tarjeta(boolean conBandaCorporativa) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 12, 12);

                g2.setColor(FONDO_TARJETA);
                g2.fill(shape);

                if (conBandaCorporativa) {
                    g2.setClip(shape);
                    g2.setColor(PRIMARIO);
                    g2.fillRect(0, 0, w, 4);
                    g2.setColor(ACENTO_DORADO);
                    g2.fillRect(0, 4, Math.max(60, w / 3), 2);
                    g2.setClip(null);
                }

                g2.setColor(BORDE);
                g2.draw(shape);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(conBandaCorporativa ? 18 : 16, 18, 16, 18));
        return p;
    }

    /** Encabezado de seccion con acento grafico inspirado en la identidad GG Conexiones. */
    public static JPanel encabezadoSeccion(String textoTitulo, String textoSubtitulo) {
        JPanel contenedor = new JPanel();
        contenedor.setLayout(new BoxLayout(contenedor, BoxLayout.Y_AXIS));
        contenedor.setOpaque(false);

        JLabel lblT = titulo(textoTitulo);
        lblT.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblS = textoSecundario(textoSubtitulo);
        lblS.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel acento = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PRIMARIO);
                g2.fillRoundRect(0, 0, 44, 3, 3, 3);
                g2.setColor(ACENTO_DORADO);
                g2.fillRoundRect(48, 0, 22, 3, 3, 3);
                g2.dispose();
            }
        };
        acento.setOpaque(false);
        acento.setPreferredSize(new Dimension(90, 5));
        acento.setMaximumSize(new Dimension(90, 5));
        acento.setAlignmentX(Component.LEFT_ALIGNMENT);

        contenedor.add(lblT);
        contenedor.add(Box.createVerticalStrut(3));
        contenedor.add(lblS);
        contenedor.add(Box.createVerticalStrut(7));
        contenedor.add(acento);
        return contenedor;
    }

    public static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(FUENTE_TITULO);
        l.setForeground(TEXTO_PRINCIPAL);
        return l;
    }

    public static JLabel subtitulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(FUENTE_SUBTITULO);
        l.setForeground(TEXTO_PRINCIPAL);
        return l;
    }

    public static JLabel etiquetaCampo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(FUENTE_CUERPO_BOLD);
        l.setForeground(SECUNDARIO_FG);
        return l;
    }

    public static JLabel textoSecundario(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(FUENTE_PEQUENA);
        l.setForeground(TEXTO_SECUNDARIO);
        return l;
    }

    public static JButton botonPrimario(String texto) {
        return crearBoton(texto, PRIMARIO, PRIMARIO_HOVER, Color.WHITE, null);
    }

    public static JButton botonAcento(String texto) {
        return crearBoton(texto, ACENTO_DORADO, ACENTO_HOVER, FONDO_SIDEBAR, null);
    }

    public static JButton botonSecundario(String texto) {
        return crearBoton(texto, FONDO_TARJETA, SECUNDARIO_BG, SECUNDARIO_FG, BORDE);
    }

    public static JButton botonPeligro(String texto) {
        return crearBoton(texto, new Color(0xFD, 0xED, 0xEC), new Color(0xFA, 0xDB, 0xD8), PELIGRO, new Color(0xF5, 0xB7, 0xB1));
    }

    public static JButton botonExito(String texto) {
        return crearBoton(texto, new Color(0xE8, 0xF6, 0xEE), new Color(0xD4, 0xEF, 0xDF), EXITO, new Color(0xA9, 0xDF, 0xBF));
    }

    private static JButton crearBoton(String texto, Color bg, Color hoverBg, Color fg, Color bordeColor) {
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
                Color actual = !isEnabled() ? SECUNDARIO_BG : (hover ? hoverBg : bg);
                RoundRectangle2D rr = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(actual);
                g2.fill(rr);
                if (bordeColor != null) {
                    g2.setColor(bordeColor);
                    g2.draw(rr);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(FUENTE_CUERPO_BOLD);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        return b;
    }

    public static JTextField campoTexto(int cols) {
        JTextField tf = new JTextField(cols);
        estilizarInput(tf);
        return tf;
    }

    public static JPasswordField campoClave(int cols) {
        JPasswordField pf = new JPasswordField(cols);
        estilizarInput(pf);
        return pf;
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> cb = new JComboBox<>(items);
        cb.setFont(FUENTE_CUERPO);
        cb.setBackground(Color.WHITE);
        cb.setForeground(TEXTO_PRINCIPAL);
        return cb;
    }

    public static JTextArea areaTexto(int filas, int cols) {
        JTextArea ta = new JTextArea(filas, cols);
        ta.setFont(FUENTE_CUERPO);
        ta.setForeground(TEXTO_PRINCIPAL);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return ta;
    }

    private static void estilizarInput(JComponent c) {
        c.setFont(FUENTE_CUERPO);
        c.setBackground(Color.WHITE);
        c.setForeground(TEXTO_PRINCIPAL);
        Border bordeNormal = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE, 1),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
        Border bordeFoco = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARIO, 1),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
        c.setBorder(bordeNormal);
        c.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { c.setBorder(bordeFoco); }
            @Override public void focusLost(java.awt.event.FocusEvent e)   { c.setBorder(bordeNormal); }
        });
    }

    public static void estilizarTabla(JTable tabla) {
        tabla.setFont(FUENTE_CUERPO);
        tabla.setRowHeight(36);
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(new Color(0xEB, 0xEF, 0xF5));
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setSelectionBackground(DORADO_SUAVE);
        tabla.setSelectionForeground(TEXTO_PRINCIPAL);
        tabla.setFillsViewportHeight(true);

        // Encabezado inspirado en las bandas azul marino (#141E36) con linea dorada (#F59600)
        JTableHeader header = tabla.getTableHeader();
        header.setFont(FUENTE_CUERPO_BOLD);
        header.setBackground(FONDO_SIDEBAR);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 38));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, ACENTO_DORADO));

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setBackground(FONDO_SIDEBAR);
        headerRenderer.setForeground(Color.WHITE);
        headerRenderer.setFont(FUENTE_CUERPO_BOLD);
        headerRenderer.setHorizontalAlignment(SwingConstants.LEFT);
        headerRenderer.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        header.setDefaultRenderer(headerRenderer);

        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : FILA_CEBRA);
                    c.setForeground(TEXTO_PRINCIPAL);
                } else {
                    c.setBackground(DORADO_SUAVE);
                    c.setForeground(TEXTO_PRINCIPAL);
                }
                return c;
            }
        });
    }

    public static JScrollPane scrollTabla(JTable tabla) {
        estilizarTabla(tabla);
        JScrollPane sp = new JScrollPane(tabla);
        sp.setBorder(BorderFactory.createLineBorder(BORDE, 1));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    /** Renderizador de celdas tipo "pill / badge" para estados de propiedad, expediente o documento. */
    public static DefaultTableCellRenderer rendererEstado() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                String txt = value == null ? "" : value.toString();
                lbl.setFont(FUENTE_BADGE);
                lbl.setHorizontalAlignment(CENTER);
                lbl.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
                if (!isSelected) {
                    lbl.setBackground(row % 2 == 0 ? Color.WHITE : FILA_CEBRA);
                } else {
                    lbl.setBackground(DORADO_SUAVE);
                }
                String u = txt.toUpperCase();
                if (u.contains("COMPLETO") || u.equals("PROCESADO") || u.equals("DISPONIBLE")) {
                    lbl.setForeground(EXITO);
                } else if (u.contains("PENDIENTE") || u.contains("PROCESAR") || u.contains("PROCESO") || u.contains("REVISION") || u.equals("RESERVADA")) {
                    lbl.setForeground(ADVERTENCIA);
                } else if (u.contains("RECHAZADO") || u.contains("VENCIDO") || u.contains("NO CARGADO") || u.equals("INACTIVA")) {
                    lbl.setForeground(PELIGRO);
                } else {
                    lbl.setForeground(TEXTO_SECUNDARIO);
                }
                return lbl;
            }
        };
    }

    /** Etiqueta tipo insignia visual (badge) para cabeceras y paneles de detalle. */
    public static JLabel badge(String texto, Color fondo, Color frente) {
        JLabel l = new JLabel(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setFont(FUENTE_BADGE);
        l.setBackground(fondo);
        l.setForeground(frente);
        l.setOpaque(false);
        l.setBorder(BorderFactory.createEmptyBorder(5, 11, 5, 11));
        return l;
    }

    public static void actualizarBadgeEstado(JLabel badge, String estado) {
        String u = estado == null ? "" : estado.toUpperCase();
        badge.setText(estado);
        if (u.contains("COMPLETO") || u.equals("PROCESADO") || u.equals("DISPONIBLE")) {
            badge.setBackground(new Color(0xE6, 0xF4, 0xEA));
            badge.setForeground(EXITO);
        } else if (u.contains("RECHAZADO") || u.contains("VENCIDO") || u.contains("NO CARGADO")) {
            badge.setBackground(new Color(0xFD, 0xED, 0xEC));
            badge.setForeground(PELIGRO);
        } else {
            badge.setBackground(new Color(0xFE, 0xF5, 0xE7));
            badge.setForeground(ADVERTENCIA);
        }
        badge.repaint();
    }

    /** Dibuja siluetas arquitectonicas lineales en #F59600 inspiradas en el logotipo de GG Conexiones. */
    public static void pintarArteArquitectonico(Graphics2D g2, int w, int h, int alpha) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0xF5, 0x96, 0x00, alpha));
        g2.setStroke(new BasicStroke(2.0f));
        int baseY = h - 42;
        int startX = 28;
        // Edificios escalonados
        g2.drawRect(startX, baseY - 110, 58, 110);
        g2.drawRect(startX + 46, baseY - 165, 68, 165);
        g2.drawRect(startX + 102, baseY - 88, 52, 88);
        // Techo a dos aguas estilo GG Conexiones
        int roofX = startX + 150;
        g2.drawLine(roofX, baseY - 68, roofX + 42, baseY - 102);
        g2.drawLine(roofX + 42, baseY - 102, roofX + 92, baseY - 64);
        g2.drawLine(roofX + 92, baseY - 64, roofX + 80, baseY - 64);
        g2.drawLine(roofX + 80, baseY - 64, roofX + 80, baseY);
        // Linea base continua
        g2.drawLine(startX - 10, baseY, roofX + 80, baseY);
    }

    public static Insets margen(int top, int left, int bottom, int right) {
        return new Insets(top, left, bottom, right);
    }
}
