package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Arc2D;

public class PantallaCarga extends JPanel {

    private static final Color OVERLAY_BG = new Color(0x0E, 0x1E, 0x17, 135);

    private final JLabel lblMensaje;
    private final SpinnerArc spinner;
    private final Timer timer;
    private float angulo = 0f;

    private static class SpinnerArc extends JComponent {
        private float angle = 0f;

        SpinnerArc() {
            setPreferredSize(new Dimension(42, 42));
            setMinimumSize(new Dimension(42, 42));
            setMaximumSize(new Dimension(42, 42));
            setOpaque(false);
        }

        void setAngle(float angle) {
            this.angle = angle;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int pad = 4;
            int size = Math.min(getWidth(), getHeight()) - pad * 2;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;

            g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xE2, 0xEC, 0xE7));
            g2.drawOval(x, y, size, size);

            g2.setColor(Theme.PRIMARY_DARK);
            g2.draw(new Arc2D.Float(x, y, size, size, -angle, 105f, Arc2D.OPEN));
            g2.dispose();
        }
    }

    public PantallaCarga() {
        super(new GridBagLayout());
        setOpaque(false);
        setVisible(false);

        RoundedPanel caja = new RoundedPanel(20, Color.WHITE, Theme.BORDER);
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setBorder(new EmptyBorder(22, 30, 22, 30));

        spinner = new SpinnerArc();
        spinner.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblMensaje = Ui.label("Cargando...", Font.BOLD, 13, Theme.TEXT);
        lblMensaje.setAlignmentX(Component.CENTER_ALIGNMENT);

        caja.add(spinner);
        caja.add(Box.createVerticalStrut(12));
        caja.add(lblMensaje);

        add(caja);

        timer = new Timer(16, e -> {
            angulo = (angulo + 6.5f) % 360f;
            spinner.setAngle(angulo);
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(OVERLAY_BG);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }

    public void mostrar(String mensaje) {
        if (mensaje != null && !mensaje.isBlank()) {
            lblMensaje.setText(mensaje);
        }
        if (!timer.isRunning()) {
            timer.start();
        }
        setVisible(true);
        revalidate();
        repaint();
    }

    public void ocultar() {
        timer.stop();
        setVisible(false);
        revalidate();
        repaint();
    }
}