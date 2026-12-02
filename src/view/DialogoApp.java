package view;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class DialogoApp extends JDialog {

    private static final Color OVERLAY_BG = new Color(0x0E, 0x1E, 0x17, 135);
    private static final Color CAMPO_BG = new Color(0xF8, 0xFB, 0xF9);

    private boolean aceptado = false;

    private DialogoApp(Window owner, String titulo, String subtitulo, JComponent cuerpo,
                       String textoPrincipal, String textoSecundario, Color colorPrincipal, boolean mostrarSecundario) {
        super(owner, titulo, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));

        if (owner != null) {
            setBounds(owner.getBounds());
        } else {
            setSize(Toolkit.getDefaultToolkit().getScreenSize());
        }

        JPanel backdrop = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(OVERLAY_BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        backdrop.setOpaque(false);

        // Evita que clics en el fondo cierren accidentalmente formularios
        backdrop.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!mostrarSecundario) {
                    aceptado = true;
                    dispose();
                }
            }
        });

        RoundedPanel root = new RoundedPanel(20, Color.WHITE, Theme.BORDER);
        root.setLayout(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(22, 26, 22, 26));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel lblTitulo = Ui.label(titulo, Font.BOLD, 18, Theme.TEXT);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(lblTitulo);

        if (subtitulo != null && !subtitulo.isBlank()) {
            top.add(Box.createVerticalStrut(4));
            JLabel lblSub = Ui.label(subtitulo, Font.PLAIN, 12, Theme.MUTED);
            lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);
            top.add(lblSub);
        }
        root.add(top, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        if (cuerpo != null) {
            estilizarControles(cuerpo);
            centro.add(cuerpo, BorderLayout.CENTER);
        }
        root.add(centro, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        acciones.setOpaque(false);

        if (mostrarSecundario) {
            JButton btnSec = Ui.outline(textoSecundario != null ? textoSecundario : "Cancelar");
            btnSec.addActionListener(e -> {
                aceptado = false;
                dispose();
            });
            acciones.add(btnSec);
        }

        Color bgBtn = colorPrincipal != null ? colorPrincipal : Theme.PRIMARY;
        Color fgBtn = esColorClaro(bgBtn) ? Theme.TEXT : Color.WHITE;

        JButton btnPri = new JButton(textoPrincipal != null ? textoPrincipal : "Aceptar") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? bgBtn.darker() : bgBtn);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnPri.setFont(Theme.font(Font.BOLD, 12));
        btnPri.setForeground(fgBtn);
        btnPri.setContentAreaFilled(false);
        btnPri.setBorderPainted(false);
        btnPri.setFocusPainted(false);
        btnPri.setOpaque(false);
        btnPri.setRolloverEnabled(true);
        btnPri.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnPri.setBorder(new EmptyBorder(9, 18, 9, 18));
        btnPri.addActionListener(e -> {
            aceptado = true;
            dispose();
        });
        acciones.add(btnPri);

        root.add(acciones, BorderLayout.SOUTH);

        root.setPreferredSize(new Dimension(430, Math.max(180, root.getPreferredSize().height)));
        backdrop.add(root);
        setContentPane(backdrop);
        validate();
    }

    private static boolean esColorClaro(Color c) {
        double lum = (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
        return lum > 0.65;
    }

    public static void estilizarControles(Container root) {
        for (int i = 0; i < root.getComponentCount(); i++) {
            Component comp = root.getComponent(i);
            if (comp instanceof JTextField && !(comp instanceof JFormattedTextField)) {
                JTextField tf = (JTextField) comp;
                tf.setFont(Theme.font(Font.PLAIN, 12));
                tf.setForeground(Theme.TEXT);
                tf.setBackground(CAMPO_BG);
                tf.setCaretColor(Theme.PRIMARY_DARK);
                tf.setBorder(new CompoundBorder(
                        new LineBorder(Theme.BORDER, 1, true),
                        new EmptyBorder(7, 10, 7, 10)
                ));
            } else if (comp instanceof JComboBox<?>) {
                estilizarCombo((JComboBox<?>) comp);
            } else if (comp instanceof JSpinner) {
                estilizarSpinner((JSpinner) comp);
            } else if (comp instanceof Container) {
                estilizarControles((Container) comp);
            }
        }
    }

    private static <E> void estilizarCombo(JComboBox<E> combo) {
        combo.setFont(Theme.font(Font.PLAIN, 12));
        combo.setForeground(Theme.TEXT);
        combo.setBackground(Color.WHITE);
        combo.setBorder(new LineBorder(Theme.BORDER, 1, true));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 34));

        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    public void paint(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(Color.WHITE);
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        Icon ic = Icons.of("chevron", 12, Theme.MUTED);
                        if (ic != null) {
                            ic.paintIcon(this, g2, (getWidth() - ic.getIconWidth()) / 2,
                                    (getHeight() - ic.getIconHeight()) / 2);
                        }
                        g2.dispose();
                    }
                };
                btn.setBorder(null);
                btn.setContentAreaFilled(false);
                btn.setFocusPainted(false);
                return btn;
            }
        });

        @SuppressWarnings("unchecked")
        ListCellRenderer<? super E> prevRenderer = (ListCellRenderer<? super E>) combo.getRenderer();
        combo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            Component c = prevRenderer != null
                    ? prevRenderer.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus)
                    : new JLabel(value != null ? value.toString() : "");
            c.setFont(Theme.font(isSelected ? Font.BOLD : Font.PLAIN, 12));
            if (isSelected) {
                c.setBackground(Theme.HIGHLIGHT);
                c.setForeground(Theme.PRIMARY_DARK);
            } else {
                c.setBackground(Color.WHITE);
                c.setForeground(Theme.TEXT);
            }
            if (c instanceof JComponent) {
                ((JComponent) c).setBorder(new EmptyBorder(6, 10, 6, 10));
            }
            return c;
        });
    }

    private static void estilizarSpinner(JSpinner spinner) {
        spinner.setFont(Theme.font(Font.PLAIN, 12));
        spinner.setBackground(CAMPO_BG);
        spinner.setBorder(new LineBorder(Theme.BORDER, 1, true));
        spinner.setPreferredSize(new Dimension(spinner.getPreferredSize().width, 34));
        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) editor).getTextField();
            tf.setFont(Theme.font(Font.PLAIN, 12));
            tf.setForeground(Theme.TEXT);
            tf.setBackground(CAMPO_BG);
            tf.setCaretColor(Theme.PRIMARY_DARK);
            tf.setBorder(new EmptyBorder(5, 8, 5, 8));
        }
    }

    public boolean isAceptado() {
        return aceptado;
    }

    public static void mensaje(Component parent, String titulo, String mensaje, Color acento) {
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(6, 0, 6, 0));

        Color barColor = acento != null ? acento : Theme.PRIMARY;
        JPanel barra = new JPanel();
        barra.setBackground(barColor);
        barra.setPreferredSize(new Dimension(4, 36));
        p.add(barra, BorderLayout.WEST);

        JTextArea area = new JTextArea(mensaje);
        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(Font.PLAIN, 13));
        area.setForeground(Theme.TEXT);
        area.setBorder(new EmptyBorder(2, 4, 2, 4));
        p.add(area, BorderLayout.CENTER);

        DialogoApp d = new DialogoApp(owner, titulo, null, p, "Aceptar", null, barColor, false);
        d.setVisible(true);
    }

    public static void info(Component parent, String titulo, String mensaje) {
        mensaje(parent, titulo, mensaje, Theme.PRIMARY);
    }

    public static void aviso(Component parent, String titulo, String mensaje) {
        mensaje(parent, titulo, mensaje, Theme.AMBER);
    }

    public static void error(Component parent, String titulo, String mensaje) {
        mensaje(parent, titulo, mensaje, Theme.RED);
    }

    public static boolean confirmar(Component parent, String titulo, String mensaje,
                                    String textoConfirmar, boolean peligro) {
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(6, 0, 6, 0));

        Color acento = peligro ? Theme.RED : Theme.PRIMARY;
        JPanel barra = new JPanel();
        barra.setBackground(acento);
        barra.setPreferredSize(new Dimension(4, 36));
        p.add(barra, BorderLayout.WEST);

        JTextArea area = new JTextArea(mensaje);
        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(Font.PLAIN, 13));
        area.setForeground(Theme.TEXT);
        area.setBorder(new EmptyBorder(2, 4, 2, 4));
        p.add(area, BorderLayout.CENTER);

        DialogoApp d = new DialogoApp(owner, titulo, null, p,
                textoConfirmar != null ? textoConfirmar : "Confirmar", "Cancelar", acento, true);
        d.setVisible(true);
        return d.isAceptado();
    }

    public static boolean formulario(Component parent, String titulo, String subtitulo,
                                     JComponent campos, String textoGuardar) {
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        DialogoApp d = new DialogoApp(owner, titulo, subtitulo, campos,
                textoGuardar != null ? textoGuardar : "Guardar", "Cancelar", Theme.PRIMARY, true);
        d.setVisible(true);
        return d.isAceptado();
    }
}