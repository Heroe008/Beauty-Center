package view;

import conexion.Conexion;
import modelo.SesionUsuario;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;

public class Login extends JFrame {

    private static final Color FONDO       = new Color(0xF4, 0xF8, 0xF5);
    private static final Color CARD_BG     = new Color(0xE3, 0xF3, 0xEC);
    private static final Color LINEA       = new Color(0x8F, 0xB5, 0xA0);
    private static final Color PLACEHOLDER = new Color(0x7B, 0x9E, 0x8D);
    private static final Color VERDE       = new Color(0x1F, 0x6B, 0x4E);
    private static final Color VERDE_OSC   = new Color(0x1A, 0x57, 0x40);
    private static final Color TEXTO       = new Color(0x14, 0x1F, 0x1B);
    private static final Color GRIS        = new Color(0x5E, 0x7A, 0x6D);

    private static final String[] RUTAS_LOGO = {
            "/BeautyCenter/image/logo.png",
            "image/logo.png",
            "/beauty_center/icon/logo.png"
    };

    private static class ResultadoAuth {
        final boolean valido;
        final boolean inactivo;
        final String nombre;
        final String rol;
        final String errorMsg;

        ResultadoAuth(boolean valido, boolean inactivo, String nombre, String rol, String errorMsg) {
            this.valido = valido;
            this.inactivo = inactivo;
            this.nombre = nombre;
            this.rol = rol;
            this.errorMsg = errorMsg;
        }
    }

    private final PantallaCarga pantallaCarga = new PantallaCarga();
    private JTextField campoUsuario;
    private JPasswordField campoClave;
    private JButton btnIniciar;

    public Login() {
        super("Beauty Center - Iniciar sesión");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setGlassPane(pantallaCarga);

        Image iconoVentana = cargarImagenLogo();
        if (iconoVentana != null) {
            setIconImage(iconoVentana);
        }

        setContentPane(crearContenido());
        setMinimumSize(new Dimension(1100, 680));
        forzarPantallaCompleta();
    }

    private void forzarPantallaCompleta() {
        setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
        addWindowStateListener(e -> {
            if (isDisplayable() && isVisible()
                    && (e.getNewState() & JFrame.MAXIMIZED_BOTH) != JFrame.MAXIMIZED_BOTH
                    && e.getNewState() != JFrame.ICONIFIED) {
                SwingUtilities.invokeLater(() -> setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH));
            }
        });
    }

    private static class Fondo extends JPanel {
        Fondo() {
            super(new BorderLayout());
            setBackground(FONDO);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double w = getWidth(), h = getHeight();

            Path2D clara = new Path2D.Double();
            clara.moveTo(w * 0.172, 0);
            clara.lineTo(w * 0.302, 0);
            clara.lineTo(0, h * 0.66);
            clara.lineTo(0, h * 0.37);
            clara.closePath();
            g2.setColor(VERDE);
            g2.fill(clara);

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine((int) (w * 0.302), 0, 0, (int) (h * 0.66));

            Path2D oscura = new Path2D.Double();
            oscura.moveTo(0, 0);
            oscura.lineTo(w * 0.172, 0);
            oscura.lineTo(0, h * 0.37);
            oscura.closePath();
            g2.setColor(VERDE_OSC);
            g2.fill(oscura);
            g2.dispose();
        }
    }

    public JPanel crearContenido() {
        Fondo root = new Fondo();
        root.add(encabezadoMarca(), BorderLayout.NORTH);
        root.add(centro(), BorderLayout.CENTER);
        root.add(pie(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel encabezadoMarca() {
        JPanel top = transparente(new FlowLayout(FlowLayout.CENTER, 18, 0));
        top.setBorder(new EmptyBorder(28, 20, 4, 20));

        Icon logo = cargarIconoLogo(82);
        if (logo != null) {
            top.add(new JLabel(logo));
        }

        JPanel textos = transparente(new GridLayout(2, 1, 0, 2));
        textos.add(etiqueta("Beauty Center", Font.BOLD, 42, TEXTO));
        textos.add(etiqueta("Gestión & Bienestar", Font.BOLD, 16, VERDE));
        top.add(textos);

        return top;
    }

    private JComponent centro() {
        JPanel wrap = transparente(new GridBagLayout());
        JPanel col = transparente(null);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        JLabel titulo = etiqueta("Iniciar sesión", Font.BOLD, 36, TEXTO);
        titulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(titulo);
        col.add(Box.createVerticalStrut(4));

        RoundedPanel barra = new RoundedPanel(6, VERDE, null);
        Dimension db = new Dimension(155, 5);
        barra.setPreferredSize(db);
        barra.setMaximumSize(db);
        barra.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(barra);
        col.add(Box.createVerticalStrut(10));

        JLabel sub = new JLabel("<html>Bienvenido al panel administrativo de "
                + "<b><font color='#000000'>Beauty Center</font></b></html>");
        sub.setFont(fuente(Font.PLAIN, 13));
        sub.setForeground(GRIS);
        sub.setHorizontalAlignment(SwingConstants.CENTER);
        sub.setMaximumSize(new Dimension(Integer.MAX_VALUE, sub.getPreferredSize().height));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(sub);
        col.add(Box.createVerticalStrut(20));

        col.add(tarjeta());
        wrap.add(col);
        return wrap;
    }

    private JComponent tarjeta() {
        RoundedPanel card = new RoundedPanel(60, CARD_BG, null) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(430, super.getPreferredSize().height);
            }

            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(42, 46, 32, 46));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        campoUsuario = new CampoTexto("Usuario");
        card.add(campo("Usuario", campoUsuario, icono(true)));
        card.add(Box.createVerticalStrut(24));

        campoClave = new CampoClave("Contraseña");
        card.add(campo("Contraseña", campoClave, icono(false)));
        card.add(Box.createVerticalStrut(28));

        KeyAdapter enterListener = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    intentarLogin();
                }
            }
        };
        campoUsuario.addKeyListener(enterListener);
        campoClave.addKeyListener(enterListener);

        btnIniciar = new JButton("Iniciar sesión") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? VERDE_OSC : VERDE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.setColor(new Color(0x0F, 0x2A, 0x20));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnIniciar.setFont(fuente(Font.BOLD, 16));
        btnIniciar.setForeground(Color.WHITE);
        btnIniciar.setContentAreaFilled(false);
        btnIniciar.setBorderPainted(false);
        btnIniciar.setFocusPainted(false);
        btnIniciar.setOpaque(false);
        btnIniciar.setRolloverEnabled(true);
        btnIniciar.setPreferredSize(new Dimension(175, 44));
        btnIniciar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnIniciar.addActionListener(e -> intentarLogin());

        JPanel filaBoton = transparente(new FlowLayout(FlowLayout.CENTER, 0, 0));
        filaBoton.add(btnIniciar);
        filaBoton.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(filaBoton);
        card.add(Box.createVerticalStrut(18));

        JPanel filaInsta = transparente(new FlowLayout(FlowLayout.CENTER, 0, 0));
        filaInsta.add(etiqueta("@beautycenter.rd", Font.BOLD, 12, GRIS));
        filaInsta.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(filaInsta);
        return card;
    }

    private void intentarLogin() {
        String usuario = campoUsuario.getText() == null ? "" : campoUsuario.getText().trim();
        String clave = new String(campoClave.getPassword());

        if (usuario.isEmpty() || clave.isEmpty()) {
            DialogoApp.aviso(
                    this,
                    "Campos requeridos",
                    "Ingresa tu usuario y contraseña para continuar."
            );
            return;
        }

        setControlesHabilitados(false);
        pantallaCarga.mostrar("Verificando acceso...");

        new SwingWorker<ResultadoAuth, Void>() {
            @Override
            protected ResultadoAuth doInBackground() {
                long inicio = System.currentTimeMillis();
                ResultadoAuth res = consultarCredenciales(usuario, clave);
                long transcurrido = System.currentTimeMillis() - inicio;
                if (transcurrido < 450) {
                    try {
                        Thread.sleep(450 - transcurrido);
                    } catch (InterruptedException ignored) {
                    }
                }
                return res;
            }

            @Override
            protected void done() {
                pantallaCarga.ocultar();
                setControlesHabilitados(true);

                ResultadoAuth res;
                try {
                    res = get();
                } catch (Exception ex) {
                    DialogoApp.error(
                            Login.this,
                            "Error",
                            "Ocurrió un error al verificar el acceso:\n" + ex.getMessage()
                    );
                    return;
                }

                if (res.errorMsg != null) {
                    DialogoApp.error(
                            Login.this,
                            "Error de base de datos",
                            res.errorMsg
                    );
                    return;
                }

                if (res.inactivo) {
                    DialogoApp.aviso(
                            Login.this,
                            "Acceso restringido",
                            "Este usuario está inactivo."
                    );
                    return;
                }

                if (res.valido) {
                    SesionUsuario.iniciar(res.nombre, usuario, res.rol);
                    MainFrame mainFrame = new MainFrame();
                    mainFrame.setExtendedState(mainFrame.getExtendedState() | JFrame.MAXIMIZED_BOTH);
                    mainFrame.setVisible(true);
                    dispose();
                } else {
                    DialogoApp.error(
                            Login.this,
                            "Acceso denegado",
                            "Usuario o contraseña incorrectos."
                    );
                }
            }
        }.execute();
    }

    private void setControlesHabilitados(boolean enabled) {
        campoUsuario.setEnabled(enabled);
        campoClave.setEnabled(enabled);
        btnIniciar.setEnabled(enabled);
    }

    private ResultadoAuth consultarCredenciales(String usuario, String clave) {
        String sql = "SELECT nombre, rol, password_hash, activo FROM usuarios WHERE usuario = ? LIMIT 1";
        try (Connection cn = Conexion.getConexion()) {
            if (cn == null) {
                return new ResultadoAuth(false, false, null, null,
                        "No se pudo conectar a la base de datos. Revisa la consola de Eclipse.");
            }
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setString(1, usuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return new ResultadoAuth(false, false, null, null, null);
                    }
                    int activo = rs.getInt("activo");
                    if (!rs.wasNull() && activo == 0) {
                        return new ResultadoAuth(false, true, null, null, null);
                    }
                    String almacenado = rs.getString("password_hash");
                    if (!coincideClave(clave, almacenado)) {
                        return new ResultadoAuth(false, false, null, null, null);
                    }
                    return new ResultadoAuth(true, false, rs.getString("nombre"), rs.getString("rol"), null);
                }
            }
        } catch (SQLException e) {
            return new ResultadoAuth(false, false, null, null,
                    "Error al consultar usuarios:\n" + e.getMessage());
        }
    }

    private static boolean coincideClave(String claveIngresada, String almacenado) {
        if (almacenado == null) {
            return false;
        }
        if (almacenado.equals(claveIngresada)) {
            return true;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(claveIngresada.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            String hexStr = hex.toString();
            String b64Str = Base64.getEncoder().encodeToString(digest);
            return almacenado.equalsIgnoreCase(hexStr) || almacenado.equals(b64Str);
        } catch (Exception e) {
            return false;
        }
    }

    private static JPanel pie() {
        JPanel p = transparente(new FlowLayout(FlowLayout.CENTER, 0, 0));
        p.setBorder(new EmptyBorder(0, 0, 28, 0));
        p.add(etiqueta("© 2026 Beauty Center · Sistema de Gestión Estética y Bienestar",
                Font.BOLD, 12, new Color(0x6E, 0x8A, 0x7C)));
        return p;
    }

    private static JComponent campo(String etiquetaAccesible, JTextField tf, Icon icono) {
        tf.setToolTipText(etiquetaAccesible);
        tf.setBorder(null);
        tf.setOpaque(false);
        tf.setFont(fuente(Font.BOLD, 17));
        tf.setForeground(TEXTO);
        tf.setCaretColor(TEXTO);

        JPanel fila = transparente(new BorderLayout(8, 0));
        fila.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, LINEA), new EmptyBorder(0, 2, 6, 2)));
        fila.add(tf, BorderLayout.CENTER);
        fila.add(new JLabel(icono), BorderLayout.EAST);
        fila.setAlignmentX(Component.CENTER_ALIGNMENT);
        return fila;
    }

    private static void dibujarPlaceholder(JTextComponent c, Graphics g, String texto) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(PLACEHOLDER);
        g2.setFont(c.getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(texto, c.getInsets().left, (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }

    private static class CampoTexto extends JTextField {
        private final String ph;

        CampoTexto(String ph) {
            this.ph = ph;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                dibujarPlaceholder(this, g, ph);
            }
        }
    }

    private static class CampoClave extends JPasswordField {
        private final String ph;

        CampoClave(String ph) {
            this.ph = ph;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getPassword().length == 0) {
                dibujarPlaceholder(this, g, ph);
            }
        }
    }

    private static Icon icono(final boolean usuario) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return 18;
            }

            @Override
            public int getIconHeight() {
                return 18;
            }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(TEXTO);
                if (usuario) {
                    g2.fillOval(x, y, 18, 18);
                    g2.setColor(CARD_BG);
                    g2.fillOval(x + 6, y + 3, 6, 6);
                    g2.fill(new Arc2D.Float(x + 4, y + 10, 10, 10, 0, 180, Arc2D.PIE));
                } else {
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new Arc2D.Float(x + 4, y + 1, 10, 10, 0, 180, Arc2D.OPEN));
                    g2.drawLine(x + 4, y + 6, x + 4, y + 9);
                    g2.drawLine(x + 14, y + 6, x + 14, y + 9);
                    g2.fillRoundRect(x + 2, y + 8, 14, 10, 4, 4);
                    g2.setColor(CARD_BG);
                    g2.fillOval(x + 8, y + 11, 3, 3);
                }
                g2.dispose();
            }
        };
    }

    private static BufferedImage cargarImagenLogo() {
        for (String ruta : RUTAS_LOGO) {
            File f = new File(ruta);
            if (f.exists() && f.isFile()) {
                try {
                    BufferedImage img = ImageIO.read(f);
                    if (img != null) {
                        return img;
                    }
                } catch (Exception ignored) {
                }
            }
            try (InputStream is = Login.class.getResourceAsStream(ruta)) {
                if (is != null) {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null) {
                        return img;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static Icon cargarIconoLogo(int alto) {
        BufferedImage img = cargarImagenLogo();
        if (img == null || img.getHeight() <= 0) {
            return null;
        }
        int ancho = Math.max(1, img.getWidth() * alto / img.getHeight());
        Image escalada = img.getScaledInstance(ancho, alto, Image.SCALE_SMOOTH);
        return new ImageIcon(escalada);
    }

    private static Font fuente(int estilo, int tam) {
        return Theme.font(estilo, tam);
    }

    private static JLabel etiqueta(String texto, int estilo, int tam, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente(estilo, tam));
        l.setForeground(color);
        return l;
    }

    private static JPanel transparente(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            Login login = new Login();
            login.setExtendedState(login.getExtendedState() | JFrame.MAXIMIZED_BOTH);
            login.setVisible(true);
        });
    }
}