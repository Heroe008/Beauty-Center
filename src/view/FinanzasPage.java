package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FinanzasPage extends Page {

    private static final String[] MESES = {"Jun", "Jul", "Ago", "Sep", "Oct", "Nov"};
    private static final String[] CATEGORIAS = {"Nómina", "Alquiler", "Productos", "Servicios"};

    private final MovimientosPage movimientosPage;

    private final double[] ingresosMes = new double[MESES.length];
    private final double[] gastosMes = new double[MESES.length];
    private final double[] gastosCat = new double[CATEGORIAS.length];
    private double totalGastosCat = 0;

    private JLabel lblIngresosVal;
    private JLabel lblIngresosSub;
    private JLabel lblGastosVal;
    private JLabel lblGastosSub;
    private JLabel lblBeneficioVal;
    private JLabel lblBeneficioSub;
    private JLabel lblPorCobrarVal;
    private JLabel lblPorCobrarSub;
    private JLabel lblTotalCatVal;

    private final JLabel[] lblCatMonto = new JLabel[CATEGORIAS.length];
    private final JLabel[] lblCatPct = new JLabel[CATEGORIAS.length];

    private BarChartPanel barChartPanel;
    private CategoryBarPanel categoryBarPanel;

    private static class BarChartPanel extends JPanel {
        private final double[] ingresos;
        private final double[] gastos;

        BarChartPanel(double[] ingresos, double[] gastos) {
            this.ingresos = ingresos;
            this.gastos = gastos;
            setOpaque(false);
            setPreferredSize(new Dimension(0, 235));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int left = 52;
            int right = 16;
            int top = 14;
            int bottom = 30;
            int chartW = Math.max(100, w - left - right);
            int chartH = Math.max(80, h - top - bottom);

            double maxDato = 10000;
            for (int i = 0; i < MESES.length; i++) {
                maxDato = Math.max(maxDato, Math.max(ingresos[i], gastos[i]));
            }
            double maxVal = Math.max(10000.0, Math.ceil(maxDato / 5000.0) * 5000.0);

            g2.setFont(Theme.font(Font.PLAIN, 11));
            int pasos = 3;
            for (int i = 0; i <= pasos; i++) {
                double val = (maxVal / pasos) * i;
                int y = top + chartH - (int) Math.round((val / maxVal) * chartH);
                g2.setColor(new Color(0xEB, 0xF0, 0xEC));
                g2.drawLine(left, y, left + chartW, y);

                String etiq = val == 0 ? "0" : formatMil(val);
                g2.setColor(Theme.MUTED);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(etiq, left - fm.stringWidth(etiq) - 8, y + fm.getAscent() / 2 - 1);
            }

            int groupCount = MESES.length;
            int slotW = chartW / groupCount;
            int barW = Math.max(12, Math.min(26, slotW / 4));
            int gap = Math.max(4, barW / 4);

            for (int i = 0; i < groupCount; i++) {
                int centerX = left + i * slotW + slotW / 2;
                int xIngreso = centerX - gap / 2 - barW;
                int xGasto = centerX + gap / 2;

                int hIngreso = (int) Math.round((ingresos[i] / maxVal) * chartH);
                int yIngreso = top + chartH - hIngreso;
                g2.setColor(Theme.PRIMARY_DARK);
                g2.fillRoundRect(xIngreso, yIngreso, barW, hIngreso, 6, 6);

                int hGasto = (int) Math.round((gastos[i] / maxVal) * chartH);
                int yGasto = top + chartH - hGasto;
                g2.setColor(Theme.NAV_ACTIVE);
                g2.fillRoundRect(xGasto, yGasto, barW, hGasto, 6, 6);

                g2.setColor(Theme.MUTED);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(MESES[i], centerX - fm.stringWidth(MESES[i]) / 2, top + chartH + 20);
            }

            g2.dispose();
        }

        private static String formatMil(double val) {
            double k = val / 1000.0;
            if (Math.abs(k - Math.round(k)) < 0.05) {
                return Math.round(k) + " mil";
            }
            return String.format(Locale.US, "%.1f mil", k);
        }
    }

    private static class CategoryBarPanel extends JPanel {
        private final double[] valores;
        private double total;

        CategoryBarPanel(double[] valores) {
            this.valores = valores;
            setOpaque(false);
            setPreferredSize(new Dimension(240, 10));
            setMinimumSize(new Dimension(120, 10));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        }

        void setTotal(double total) {
            this.total = total;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = 8;
            int y = 1;
            Color[] cols = {
                    Theme.PRIMARY_DARK,
                    new Color(0x6E, 0x9F, 0x87),
                    Theme.NAV_ACTIVE,
                    new Color(0xD8, 0xE2, 0xDC)
            };

            g2.setColor(new Color(0xEE, 0xF2, 0xEF));
            g2.fillRoundRect(0, y, w, h, 8, 8);

            if (total > 0) {
                int curX = 0;
                for (int i = 0; i < valores.length; i++) {
                    int segW = (int) Math.round((valores[i] / total) * w);
                    if (i == valores.length - 1) {
                        segW = Math.max(0, w - curX);
                    }
                    if (segW > 0) {
                        g2.setColor(cols[i]);
                        g2.fillRect(curX, y, segW, h);
                        curX += segW;
                    }
                }
            }
            g2.dispose();
        }
    }

    public FinanzasPage() {
        this(null);
    }

    public FinanzasPage(MovimientosPage movimientosPage) {
        super("Finanzas", false);
        this.movimientosPage = movimientosPage;

        JButton btnMovimientos = Ui.outline("Ver movimientos");
        btnMovimientos.addActionListener(e -> {
            Container parent = SwingUtilities.getAncestorOfClass(JPanel.class, this);
            if (parent != null && parent.getLayout() instanceof CardLayout) {
                ((CardLayout) parent.getLayout()).show(parent, "Movimientos");
            }
        });

        put(Ui.pageHeader("Finanzas", "chart", Ui.row(10, btnMovimientos)));
        put(buildKpiRow());
        gap(16);
        put(buildChartsRow());

        refrescarEstadisticas();
    }

    public void refrescarEstadisticas() {
        for (int i = 0; i < MESES.length; i++) {
            ingresosMes[i] = 0;
            gastosMes[i] = 0;
        }
        for (int i = 0; i < CATEGORIAS.length; i++) {
            gastosCat[i] = 0;
        }
        totalGastosCat = 0;

        double ingresosNov = 0;
        double ingresosOct = 0;
        double gastosNov = 0;
        double porCobrarTotal = 0;
        int pendientesCount = 0;

        Map<String, Integer> indiceMes = new LinkedHashMap<>();
        for (int i = 0; i < MESES.length; i++) {
            indiceMes.put(MESES[i].toLowerCase(), i);
        }

        List<MovimientosPage.MovimientoRegistro> lista =
                movimientosPage != null ? movimientosPage.getMovimientos() : List.of();

        for (MovimientosPage.MovimientoRegistro m : lista) {
            double absMonto = Math.abs(m.importe);
            String mesKey = m.mes == null ? "" : m.mes.trim().toLowerCase();
            if (mesKey.length() > 3) {
                mesKey = mesKey.substring(0, 3);
            }
            Integer idxMes = indiceMes.get(mesKey);

            if ("Ingreso".equalsIgnoreCase(m.tipo)) {
                if (idxMes != null) {
                    ingresosMes[idxMes] += absMonto;
                }
                if ("nov".equals(mesKey)) {
                    ingresosNov += absMonto;
                } else if ("oct".equals(mesKey)) {
                    ingresosOct += absMonto;
                }
            } else if ("Gasto".equalsIgnoreCase(m.tipo)) {
                if (idxMes != null) {
                    gastosMes[idxMes] += absMonto;
                }
                if ("nov".equals(mesKey)) {
                    gastosNov += absMonto;
                }
                if ("nov".equals(mesKey) || idxMes == null) {
                    totalGastosCat += absMonto;
                    int catIdx = resolverCategoria(m.categoria);
                    gastosCat[catIdx] += absMonto;
                }
            } else if ("Por cobrar".equalsIgnoreCase(m.tipo)) {
                if ("Pendiente".equalsIgnoreCase(m.estado)) {
                    porCobrarTotal += absMonto;
                    pendientesCount++;
                }
            }
        }

        double beneficioNeto = ingresosNov - gastosNov;
        double pctGastos = ingresosNov > 0 ? (gastosNov / ingresosNov) * 100.0 : 0.0;
        double margenBeneficio = ingresosNov > 0 ? (beneficioNeto / ingresosNov) * 100.0 : 0.0;

        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(0);

        lblIngresosVal.setText("RD$ " + nf.format(Math.round(ingresosNov)));
        if (ingresosOct > 0) {
            double diffPct = ((ingresosNov - ingresosOct) / ingresosOct) * 100.0;
            String signo = diffPct >= 0 ? "+" : "";
            lblIngresosSub.setText(String.format(Locale.US, "%s%.1f %% respecto a octubre", signo, diffPct));
        } else {
            lblIngresosSub.setText("Movimientos registrados este mes");
        }

        lblGastosVal.setText("RD$ " + nf.format(Math.round(gastosNov)));
        lblGastosSub.setText(String.format(Locale.US, "%.1f %% de los ingresos", pctGastos));

        lblBeneficioVal.setText("RD$ " + nf.format(Math.round(beneficioNeto)));
        lblBeneficioSub.setText(String.format(Locale.US, "Margen de beneficio: %.1f %%", margenBeneficio));

        lblPorCobrarVal.setText("RD$ " + nf.format(Math.round(porCobrarTotal)));
        lblPorCobrarSub.setText(pendientesCount + (pendientesCount == 1 ? " pago pendiente" : " pagos pendientes"));

        lblTotalCatVal.setText("RD$ " + nf.format(Math.round(totalGastosCat)));
        if (categoryBarPanel != null) {
            categoryBarPanel.setTotal(totalGastosCat);
            categoryBarPanel.repaint();
        }

        for (int i = 0; i < CATEGORIAS.length; i++) {
            double pct = totalGastosCat > 0 ? (gastosCat[i] / totalGastosCat) * 100.0 : 0.0;
            lblCatMonto[i].setText("RD$ " + nf.format(Math.round(gastosCat[i])));
            lblCatPct[i].setText(String.format(Locale.US, "%.1f %%", pct));
        }

        if (barChartPanel != null) {
            barChartPanel.repaint();
        }
    }

    private static int resolverCategoria(String categoria) {
        if (categoria == null) return 3;
        String c = categoria.trim().toLowerCase();
        if (c.contains("nomina") || c.contains("nómina")) return 0;
        if (c.contains("alquiler")) return 1;
        if (c.contains("producto")) return 2;
        return 3;
    }

    private JComponent buildKpiRow() {
        JPanel grid = Ui.transparent(new GridLayout(1, 4, 16, 0));

        lblIngresosVal = Ui.label("RD$ 0", Font.BOLD, 24, Theme.TEXT);
        lblIngresosSub = Ui.label("", Font.PLAIN, 12, Theme.PRIMARY_DARK);
        grid.add(kpiCard("Ingresos del mes", lblIngresosVal, lblIngresosSub));

        lblGastosVal = Ui.label("RD$ 0", Font.BOLD, 24, Theme.TEXT);
        lblGastosSub = Ui.label("", Font.PLAIN, 12, Theme.PRIMARY_DARK);
        grid.add(kpiCard("Gastos del mes", lblGastosVal, lblGastosSub));

        lblBeneficioVal = Ui.label("RD$ 0", Font.BOLD, 24, Theme.TEXT);
        lblBeneficioSub = Ui.label("", Font.PLAIN, 12, Theme.PRIMARY_DARK);
        grid.add(kpiCard("Beneficio neto", lblBeneficioVal, lblBeneficioSub));

        lblPorCobrarVal = Ui.label("RD$ 0", Font.BOLD, 24, Theme.TEXT);
        lblPorCobrarSub = Ui.label("", Font.PLAIN, 12, new Color(0xC6, 0x7A, 0x16));
        grid.add(kpiCard("Por cobrar", lblPorCobrarVal, lblPorCobrarSub));

        return grid;
    }

    private JComponent kpiCard(String label, JLabel valueLabel, JLabel subLabel) {
        RoundedPanel card = Ui.card(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lTop = Ui.label(label, Font.PLAIN, 12, Theme.MUTED);
        lTop.setAlignmentX(Component.LEFT_ALIGNMENT);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        subLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(lTop);
        card.add(Box.createVerticalStrut(8));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(subLabel);
        return card;
    }

    private JComponent buildChartsRow() {
        JPanel row = Ui.transparent(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        RoundedPanel chartCard = Ui.card(18);
        chartCard.setLayout(new BorderLayout(0, 12));
        chartCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel chartHead = Ui.transparent(new BorderLayout());
        JPanel leftHead = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftHead.add(Ui.label("Ingresos y gastos", Font.BOLD, 15, Theme.TEXT));
        leftHead.add(legendDot("Ingresos", Theme.PRIMARY_DARK));
        leftHead.add(legendDot("Gastos", Theme.NAV_ACTIVE));

        chartHead.add(leftHead, BorderLayout.WEST);
        chartHead.add(Ui.label("Jun – Nov 2026", Font.PLAIN, 12, Theme.MUTED), BorderLayout.EAST);

        barChartPanel = new BarChartPanel(ingresosMes, gastosMes);
        chartCard.add(chartHead, BorderLayout.NORTH);
        chartCard.add(barChartPanel, BorderLayout.CENTER);

        RoundedPanel catCard = Ui.card(18);
        catCard.setLayout(new BorderLayout(0, 12));
        catCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel catTop = new JPanel();
        catTop.setLayout(new BoxLayout(catTop, BoxLayout.Y_AXIS));
        catTop.setOpaque(false);

        JLabel catTitle = Ui.label("Gastos por categoría", Font.BOLD, 15, Theme.TEXT);
        catTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel totalRow = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 6, 0));
        totalRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        totalRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        lblTotalCatVal = Ui.label("RD$ 0", Font.BOLD, 22, Theme.TEXT);
        totalRow.add(lblTotalCatVal);
        totalRow.add(Ui.label("este mes", Font.PLAIN, 12, Theme.MUTED));

        categoryBarPanel = new CategoryBarPanel(gastosCat);
        categoryBarPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        catTop.add(catTitle);
        catTop.add(Box.createVerticalStrut(8));
        catTop.add(totalRow);
        catTop.add(Box.createVerticalStrut(6));
        catTop.add(categoryBarPanel);

        JPanel catList = new JPanel();
        catList.setLayout(new BoxLayout(catList, BoxLayout.Y_AXIS));
        catList.setOpaque(false);

        Color[] dotColors = {
                Theme.PRIMARY_DARK,
                new Color(0x6E, 0x9F, 0x87),
                Theme.NAV_ACTIVE,
                new Color(0xC5, 0xD1, 0xCA)
        };

        for (int i = 0; i < CATEGORIAS.length; i++) {
            lblCatMonto[i] = Ui.label("RD$ 0", Font.BOLD, 13, Theme.TEXT);
            lblCatPct[i] = Ui.label("0.0 %", Font.PLAIN, 12, Theme.MUTED);
            catList.add(categoryRow(CATEGORIAS[i], lblCatMonto[i], lblCatPct[i], dotColors[i]));
            if (i < CATEGORIAS.length - 1) {
                catList.add(Box.createVerticalStrut(10));
            }
        }

        catCard.add(catTop, BorderLayout.NORTH);
        catCard.add(catList, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.63;
        gbc.insets = new Insets(0, 0, 0, 16);
        row.add(chartCard, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.37;
        gbc.insets = new Insets(0, 0, 0, 0);
        row.add(catCard, gbc);

        return row;
    }

    private JComponent legendDot(String text, Color color) {
        JPanel p = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 5, 0));
        JLabel dot = new JLabel("●");
        dot.setForeground(color);
        dot.setFont(Theme.font(Font.PLAIN, 11));
        p.add(dot);
        p.add(Ui.label(text, Font.PLAIN, 12, Theme.MUTED));
        return p;
    }

    private JComponent categoryRow(String name, JLabel montoLabel, JLabel pctLabel, Color dotColor) {
        JPanel row = Ui.transparent(new BorderLayout());
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        JPanel left = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel dot = new JLabel("●");
        dot.setForeground(dotColor);
        dot.setFont(Theme.font(Font.PLAIN, 10));
        left.add(dot);
        left.add(Ui.label(name, Font.PLAIN, 13, Theme.TEXT));

        JPanel right = Ui.transparent(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.add(montoLabel);
        right.add(pctLabel);

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }
}