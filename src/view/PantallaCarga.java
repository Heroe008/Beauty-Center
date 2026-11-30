package view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.MouseAdapter;
import java.awt.geom.Arc2D;

public class PantallaCarga extends JComponent {

    private static final Color VERDE_RUEDA = new Color(0x1F, 0x6B, 0x4E);
    private static final Color PISTA_RUEDA = new Color(0xD8, 0xE7, 0xDF);

    private final Timer timer;
    private double angulo = 0;
    private String mensaje = "Cargando...";

    public PantallaCarga() {
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        timer = new Timer(16, e -> {
            angulo = (angulo + 12.0) % 360.0;
            if (isVisible()) {
                repaint();
            }
        });

        addMouseListener(new MouseAdapter() { });
        addKeyListener(new KeyAdapter() { });
    }

    public void mostrar(String texto) {
        this.mensaje = (texto != null && !texto.isBlank()) ? texto : "Cargando...";
        setVisible(true);
        if (!timer.isRunning()) {
            timer.start();
        }
        revalidate();
        repaint();
    }

    public void ocultar() {
        timer.stop();
        setVisible(false);
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!isVisible()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int w = getWidth();
        int h = getHeight();

        g2.setColor(new Color(0xF4, 0xF8, 0xF5, 175));
        g2.fillRect(0, 0, w, h);

        int boxW = 196;
        int boxH = 120;
        int bx = (w - boxW) / 2;
        int by = (h - boxH) / 2;

        g2.setColor(Color.WHITE);
        g2.fillRoundRect(bx, by, boxW, boxH, 18, 18);
        g2.setColor(new Color(0xD8, 0xE4, 0xDD));
        g2.drawRoundRect(bx, by, boxW, boxH, 18, 18);

        int spinnerSize = 34;
        int sx = w / 2 - spinnerSize / 2;
        int sy = by + 22;

        g2.setStroke(new BasicStroke(3.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(PISTA_RUEDA);
        g2.drawOval(sx, sy, spinnerSize, spinnerSize);

        g2.setColor(VERDE_RUEDA);
        g2.draw(new Arc2D.Double(sx, sy, spinnerSize, spinnerSize, -angulo, 105, Arc2D.OPEN));

        g2.setFont(Theme.font(Font.BOLD, 12));
        g2.setColor(new Color(0x14, 0x1F, 0x1B));
        FontMetrics fm = g2.getFontMetrics();
        int tx = w / 2 - fm.stringWidth(mensaje) / 2;
        int ty = sy + spinnerSize + 27;
        g2.drawString(mensaje, tx, ty);

        g2.dispose();
    }
}