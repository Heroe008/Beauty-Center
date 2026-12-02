package view;

import dao.CitaDAO;
import dao.DaoException;
import dao.ProductoDAO;
import modelo.ProductoStats;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame {

    private static final String RUTA_LOGO = "/BeautyCenter/image/logo.png";

    private static class NavItem extends JPanel {
        private final JLabel text;
        private final JLabel badge;
        private final String icon;
        private boolean active, hover;

        NavItem(String title, String icon, String badgeText, final Runnable onClick) {
            super(new BorderLayout(10, 0));
            this.icon = icon;
            setOpaque(false);
            setBorder(new EmptyBorder(10, 12, 10, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            Color baseFg = new Color(0xD5, 0xE2, 0xDC);
            text = Ui.label(title, Font.PLAIN, 13, baseFg);
            text.setIcon(iconoMenu(icon, 17, baseFg));
            text.setIconTextGap(10);
            add(text, BorderLayout.CENTER);

            badge = Ui.label(badgeText == null ? "" : badgeText, Font.BOLD, 11, Theme.NAV_ACTIVE);
            add(badge, BorderLayout.EAST);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { onClick.run(); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void setBadgeText(String badgeText) {
            badge.setText(badgeText == null ? "" : badgeText);
            revalidate();
            repaint();
        }

        void setActive(boolean a) {
            active = a;
            Color fg = a ? Theme.SIDEBAR : new Color(0xD5, 0xE2, 0xDC);
            text.setForeground(fg);
            text.setFont(Theme.font(a ? Font.BOLD : Font.PLAIN, 13));
            text.setIcon(iconoMenu(icon, 17, fg));
            badge.setForeground(a ? Theme.PRIMARY_DARK : Theme.NAV_ACTIVE);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || hover) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? Theme.NAV_ACTIVE : Theme.SIDEBAR_SOFT);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    public static Icon iconoMenu(String name, int size, Color color) {
        if ("movimientos".equalsIgnoreCase(name) || "list".equalsIgnoreCase(name)) {
            return crearIconoMovimientos(size, color);
        }
        Icon ic = null;
        try {
            ic = Icons.of(name, size, color);
        } catch (Exception ignored) {
        }
        return ic != null ? ic : crearIconoMovimientos(size, color);
    }

    private static Icon crearIconoMovimientos(int size, Color color) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        int pad = 2;
        int w = size - pad * 2;
        int h = size - pad * 2;
        g2.drawRoundRect(pad, pad, w, h, 4, 4);

        int xLeft = pad + 4;
        int xRight = pad + w - 4;
        int yTop = pad + h / 3 + 1;
        int yBot = pad + (2 * h) / 3 - 1;

        g2.drawLine(xLeft, yTop, xRight, yTop);
        g2.drawLine(xRight - 2, yTop - 2, xRight, yTop);
        g2.drawLine(xRight - 2, yTop + 2, xRight, yTop);

        g2.drawLine(xRight, yBot, xLeft, yBot);
        g2.drawLine(xLeft + 2, yBot - 2, xLeft, yBot);
        g2.drawLine(xLeft + 2, yBot + 2, xLeft, yBot);

        g2.dispose();
        return new ImageIcon(img);
    }

    private static class DatosBadges {
        final int citasCount;
        final int invAlertas;

        DatosBadges(int citasCount, int invAlertas) {
            this.citasCount = citasCount;
            this.invAlertas = invAlertas;
        }
    }

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, NavItem> nav = new LinkedHashMap<>();
    private final CitaDAO citaDAO = new CitaDAO();
    private final ProductoDAO productoDAO = new ProductoDAO();
    private final MovimientosPage movimientosPage = new MovimientosPage();
    private final FinanzasPage finanzasPage = new FinanzasPage(movimientosPage);
    private final CitasPage citasPage = new CitasPage();
    private final InventarioPage inventarioPage = new InventarioPage(this);
    private final ClientesPage clientesPage = new ClientesPage();
    private final ResumenPage resumenPage = new ResumenPage(movimientosPage, this::navegarA);
    private final PantallaCarga pantallaCarga = new PantallaCarga();

    private boolean navegadoInicial = false;

    public MainFrame() {
        super("Beauty Center");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setGlassPane(pantallaCarga);

        Image appIcon = cargarImagen(RUTA_LOGO);
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        add(buildSidebar(), BorderLayout.WEST);

        movimientosPage.setOnCambio(() -> {
            finanzasPage.refrescarEstadisticas();
            resumenPage.refrescarTodo();
        });

        content.add(resumenPage, "Resumen");
        content.add(citasPage, "Citas");
        content.add(finanzasPage, "Finanzas");
        content.add(movimientosPage, "Movimientos");
        content.add(inventarioPage, "Inventario");
        content.add(clientesPage, "Clientes");
        add(content, BorderLayout.CENTER);

        refrescarBadges();
        resumenPage.refrescarTodo();
        cards.show(content, "Resumen");
        for (Map.Entry<String, NavItem> e : nav.entrySet()) {
            e.getValue().setActive("Resumen".equals(e.getKey()));
        }
        navegadoInicial = true;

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

    public void mostrarCarga(String mensaje) {
        pantallaCarga.mostrar(mensaje);
    }

    public void ocultarCarga() {
        pantallaCarga.ocultar();
    }

    public void navegarA(String key) {
        show(key);
    }

    private void show(String key) {
        if (!navegadoInicial) {
            cards.show(content, key);
            return;
        }

        pantallaCarga.mostrar("Cargando " + key.toLowerCase() + "...");

        new SwingWorker<DatosBadges, Void>() {
            @Override
            protected DatosBadges doInBackground() {
                long inicio = System.currentTimeMillis();
                DatosBadges datos = consultarBadgesEnSegundoPlano();
                long transcurrido = System.currentTimeMillis() - inicio;
                if (transcurrido < 320) {
                    try {
                        Thread.sleep(320 - transcurrido);
                    } catch (InterruptedException ignored) {
                    }
                }
                return datos;
            }

            @Override
            protected void done() {
                try {
                    DatosBadges datos = get();
                    aplicarBadges(datos);

                    if ("Resumen".equals(key)) {
                        resumenPage.refrescarTodo();
                    } else if ("Citas".equals(key)) {
                        citasPage.refrescarTodo();
                    } else if ("Finanzas".equals(key)) {
                        finanzasPage.refrescarEstadisticas();
                    } else if ("Inventario".equals(key)) {
                        inventarioPage.refrescarTodo();
                    } else if ("Clientes".equals(key)) {
                        clientesPage.refrescarTodo();
                    }

                    cards.show(content, key);
                    for (Map.Entry<String, NavItem> e : nav.entrySet()) {
                        e.getValue().setActive(e.getKey().equals(key));
                    }
                } catch (Exception ignored) {
                } finally {
                    pantallaCarga.ocultar();
                }
            }
        }.execute();
    }

    private DatosBadges consultarBadgesEnSegundoPlano() {
        int citasCount = 0;
        int invAlertas = 0;

        try {
            citasCount = citaDAO.contar("", "Todos");
        } catch (DaoException ignored) {
        }

        try {
            ProductoStats st = productoDAO.estadisticas();
            invAlertas = st.getStockBajo() + st.getAgotados();
        } catch (DaoException ignored) {
        }

        return new DatosBadges(citasCount, invAlertas);
    }

    private void aplicarBadges(DatosBadges datos) {
        if (datos == null) return;
        NavItem itemCitas = nav.get("Citas");
        if (itemCitas != null) {
            itemCitas.setBadgeText(datos.citasCount > 0 ? formatearDosDigitos(datos.citasCount) : null);
        }
        NavItem itemInv = nav.get("Inventario");
        if (itemInv != null) {
            itemInv.setBadgeText(datos.invAlertas > 0 ? formatearDosDigitos(datos.invAlertas) : null);
        }
    }

    public void refrescarBadges() {
        aplicarBadges(consultarBadgesEnSegundoPlano());
    }

    private static String formatearDosDigitos(int n) {
        return n < 10 ? String.format("%02d", n) : String.valueOf(n);
    }

    private static Image cargarImagen(String ruta) {
        File[] candidatos = {
                new File("image/logo.png"),
                new File("image\\logo.png"),
                new File(ruta),
                new File(ruta.replaceFirst("^[/\\\\]+", ""))
        };

        for (int i = 0; i < candidatos.length; i++) {
            File f = candidatos[i];
            if (f.exists() && f.isFile()) {
                try {
                    Image img = ImageIO.read(f);
                    if (img != null) {
                        return img;
                    }
                } catch (Exception ignored) {
                }
            }
        }

        try (InputStream is = MainFrame.class.getResourceAsStream(ruta)) {
            if (is != null) {
                return ImageIO.read(is);
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private static Icon cargarLogo(String ruta, int alto) {
        Image img = cargarImagen(ruta);
        if (img == null) {
            return null;
        }
        ImageIcon original = new ImageIcon(img);
        if (original.getIconWidth() <= 0 || original.getIconHeight() <= 0) {
            return null;
        }
        int ancho = Math.max(1, original.getIconWidth() * alto / original.getIconHeight());
        Image escalada = original.getImage().getScaledInstance(ancho, alto, Image.SCALE_SMOOTH);
        return new ImageIcon(escalada);
    }

    private JComponent buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Theme.SIDEBAR);
        side.setBorder(new EmptyBorder(26, 12, 16, 12));
        side.setPreferredSize(new Dimension(252, 0));

        JLabel logo = new JLabel("<html><div style='line-height:1.05'>Beauty<br>Center</div></html>",
                cargarLogo(RUTA_LOGO, 54), SwingConstants.LEFT);
        logo.setFont(Theme.font(Font.BOLD, 28));
        logo.setForeground(Color.WHITE);
        logo.setIconTextGap(11);
        logo.setBorder(new EmptyBorder(0, 4, 0, 0));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(logo);
        side.add(Box.createVerticalStrut(28));

        JLabel principal = Ui.label("PRINCIPAL", Font.BOLD, 11, new Color(0x8F, 0xA6, 0x9C));
        principal.setBorder(new EmptyBorder(0, 6, 0, 0));
        principal.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(principal);
        side.add(Box.createVerticalStrut(10));

        addNav(side, "Resumen", "grid", null);
        addNav(side, "Citas", "calendar", null);
        addNav(side, "Finanzas", "chart", null);
        addNav(side, "Movimientos", "movimientos", null);
        addNav(side, "Inventario", "box", null);
        addNav(side, "Clientes", "users", null);

        side.add(Box.createVerticalGlue());

        return side;
    }

    private void addNav(JPanel side, final String key, String icon, String badge) {
        NavItem item = new NavItem(key, icon, badge, () -> show(key));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, item.getPreferredSize().height));
        nav.put(key, item);
        side.add(item);
        side.add(Box.createVerticalStrut(4));
    }
    
    private void ejecutarConCarga(String mensaje, Runnable accion) {
        Window win = SwingUtilities.getWindowAncestor(this);
        MainFrame mf = (win instanceof MainFrame) ? (MainFrame) win : null;
        if (mf != null) {
            mf.mostrarCarga(mensaje);
        }
        Timer t = new Timer(320, ev -> {
            ((Timer) ev.getSource()).stop();
            try {
                accion.run();
            } finally {
                if (mf != null) {
                    mf.ocultarCarga();
                }
            }
        });
        t.setRepeats(false);
        t.start();
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setExtendedState(frame.getExtendedState() | JFrame.MAXIMIZED_BOTH);
            frame.setVisible(true);
        });
    }
}