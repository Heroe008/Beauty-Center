package view;

import modelo.SesionUsuario;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class Page extends JPanel {

    private static class ScrollablePanel extends JPanel implements Scrollable {
        ScrollablePanel(LayoutManager lm) { super(lm); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 96; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private final JPanel body = new JPanel();

    protected Page(String breadcrumb, boolean showSearch) {
        super(new BorderLayout());
        setBackground(Theme.BG);
        add(topBar(breadcrumb, showSearch), BorderLayout.NORTH);

        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        ScrollablePanel wrap = new ScrollablePanel(new BorderLayout());
        wrap.setBackground(Theme.BG);
        wrap.setBorder(new EmptyBorder(4, 28, 28, 28));
        wrap.add(body, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(wrap, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.BG);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        add(sp, BorderLayout.CENTER);
    }

    protected void put(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(c);
    }

    protected void gap(int h) {
        body.add(Box.createVerticalStrut(h));
    }

    private JComponent topBar(String crumb, boolean showSearch) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG);
        bar.setBorder(new EmptyBorder(18, 28, 14, 28));

        JLabel bc = new JLabel("<html><span style='color:" + Theme.hex(Theme.MUTED) + "'>Mi negocio / </span><b>"
                + crumb + "</b></html>");
        bc.setFont(Theme.font(Font.PLAIN, 12));
        bc.setForeground(Theme.TEXT);
        bar.add(bc, BorderLayout.WEST);

        String nombreActual = SesionUsuario.getNombre();
        JPanel account = Ui.transparent(new GridLayout(2, 1));
        account.add(Ui.label(nombreActual, Font.BOLD, 12, Theme.TEXT));
        account.add(Ui.label("Mi cuenta", Font.PLAIN, 10, Theme.MUTED));

        JLabel bell = new JLabel(Icons.of("bell-dot", 22, Theme.TEXT));
        JLabel chevron = new JLabel(Icons.of("chevron", 14, Theme.MUTED));

        JPanel cuentaTrigger = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cuentaTrigger.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cuentaTrigger.add(account);
        cuentaTrigger.add(chevron);
        cuentaTrigger.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                abrirMenuCuenta(cuentaTrigger);
            }
        });

        JComponent right = showSearch
                ? Ui.row(16, new Ui.SearchField("Buscar en tu negocio...", 240), bell, cuentaTrigger)
                : Ui.row(16, bell, cuentaTrigger);

        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void abrirMenuCuenta(Component invoker) {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        String nombre = SesionUsuario.getNombre();
        String subtitulo = !SesionUsuario.getRol().isBlank()
                ? SesionUsuario.getRol()
                : SesionUsuario.getUsuario();

        JPanel header = new JPanel(new GridLayout(subtitulo.isBlank() ? 1 : 2, 1, 0, 2));
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(8, 14, 8, 14));
        header.add(Ui.label(nombre, Font.BOLD, 12, Theme.TEXT));
        if (!subtitulo.isBlank()) {
            header.add(Ui.label(subtitulo, Font.PLAIN, 10, Theme.MUTED));
        }
        menu.add(header);
        menu.addSeparator();

        JMenuItem cerrarSesion = new JMenuItem("Cerrar sesión");
        cerrarSesion.setFont(Theme.font(Font.BOLD, 12));
        cerrarSesion.setForeground(Theme.RED);
        cerrarSesion.setBackground(Color.WHITE);
        cerrarSesion.setBorder(new EmptyBorder(8, 14, 8, 14));
        cerrarSesion.addActionListener(e -> cerrarSesion());
        menu.add(cerrarSesion);

        menu.show(invoker, 0, invoker.getHeight() + 4);
    }

    private void cerrarSesion() {
        SesionUsuario.cerrar();
        Window w = SwingUtilities.getWindowAncestor(this);
        SwingUtilities.invokeLater(() -> {
            Login login = new Login();
            login.setVisible(true);
            if (w != null) {
                w.dispose();
            }
        });
    }

    protected void mostrarCarga(String mensaje) {
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof MainFrame) {
            ((MainFrame) w).mostrarCarga(mensaje);
        }
    }

    protected void ocultarCarga() {
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof MainFrame) {
            ((MainFrame) w).ocultarCarga();
        }
    }

    protected <T> void ejecutarConCarga(String mensaje,
                                        Supplier<T> tareaSegundoPlano,
                                        Consumer<T> alCompletar,
                                        Consumer<Exception> alFallar) {
        mostrarCarga(mensaje);
        new SwingWorker<T, Void>() {
            private Exception error;

            @Override
            protected T doInBackground() {
                try {
                    return tareaSegundoPlano.get();
                } catch (Exception ex) {
                    this.error = ex;
                    return null;
                }
            }

            @Override
            protected void done() {
                ocultarCarga();
                if (error != null) {
                    if (alFallar != null) {
                        alFallar.accept(error);
                    } else {
                        JOptionPane.showMessageDialog(Page.this, error.getMessage(),
                                "Error", JOptionPane.ERROR_MESSAGE);
                    }
                    return;
                }
                if (alCompletar != null) {
                    try {
                        alCompletar.accept(get());
                    } catch (Exception ex) {
                        if (alFallar != null) {
                            alFallar.accept(ex);
                        }
                    }
                }
            }
        }.execute();
    }
}