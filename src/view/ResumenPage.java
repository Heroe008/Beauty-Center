package view;

import dao.CitaDAO;
import dao.DaoException;
import dao.MovimientoDAO;
import dao.MovimientoStockDAO;
import dao.ProductoDAO;
import modelo.Cita;
import modelo.Movimiento;
import modelo.Producto;
import modelo.ProductoStats;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class ResumenPage extends Page {

    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DecimalFormat FMT_MONEDA;
    private static final DecimalFormat FMT_PCT = new DecimalFormat("0.0");

    static {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.US);
        sym.setGroupingSeparator(',');
        sym.setDecimalSeparator('.');
        FMT_MONEDA = new DecimalFormat("RD$ #,##0", sym);
    }

    private final MovimientoDAO movimientoDAO = new MovimientoDAO();
    private final CitaDAO citaDAO = new CitaDAO();
    private final ProductoDAO productoDAO = new ProductoDAO();
    private final MovimientoStockDAO movimientoStockDAO = new MovimientoStockDAO();
    private final MovimientosPage movimientosPage;
    private final Consumer<String> onNavigate;

    private final JButton btnFecha;
    private final JPanel panelStats;
    private final JPanel panelMid;
    private final JPanel panelInventario;

    private int anioSeleccionado;
    private int mesSeleccionado;

    public ResumenPage() {
        this(null, null);
    }

    public ResumenPage(Consumer<String> onNavigate) {
        this(null, onNavigate);
    }

    public ResumenPage(MovimientosPage movimientosPage, Consumer<String> onNavigate) {
        super("Resumen", false);
        this.movimientosPage = movimientosPage;
        this.onNavigate = onNavigate;

        LocalDate hoy = LocalDate.now();
        this.anioSeleccionado = hoy.getYear();
        this.mesSeleccionado = hoy.getMonthValue();

        btnFecha = Ui.outline(formatearMesAnio(anioSeleccionado, mesSeleccionado));
        btnFecha.setIcon(Icons.of("calendar", 14, Theme.TEXT));
        btnFecha.setIconTextGap(8);
        btnFecha.addActionListener(e -> abrirMenuMeses());

        put(Ui.pageHeader("Resumen del día", "grid", Ui.row(10, btnFecha)));

        panelStats = Ui.transparent(new GridLayout(1, 4, 16, 0));
        put(panelStats);
        gap(16);

        panelMid = Ui.transparent(new GridBagLayout());
        put(panelMid);
        gap(16);

        panelInventario = Ui.transparent(new BorderLayout());
        put(panelInventario);

        refrescarTodo();
    }

    private void abrirMenuMeses() {
        JPopupMenu meses = new JPopupMenu();
        meses.setBackground(Color.WHITE);
        meses.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        LocalDate base = LocalDate.of(anioSeleccionado, mesSeleccionado, 1);
        for (int i = 0; i < 8; i++) {
            LocalDate d = base.minusMonths(i);
            final int a = d.getYear();
            final int m = d.getMonthValue();
            String etiqueta = formatearMesAnio(a, m);

            JMenuItem item = new JMenuItem(etiqueta);
            item.setFont(Theme.font(Font.PLAIN, 12));
            item.setForeground(Theme.TEXT);
            item.setBackground(Color.WHITE);
            item.setBorder(new EmptyBorder(8, 14, 8, 14));
            item.addActionListener(ev -> {
                anioSeleccionado = a;
                mesSeleccionado = m;
                btnFecha.setText(etiqueta);
                refrescarTodo();
            });
            meses.add(item);
        }

        meses.setPopupSize(Math.max(btnFecha.getWidth(), 165), meses.getPreferredSize().height);
        meses.show(btnFecha, 0, btnFecha.getHeight() + 4);
    }

    public void refrescarTodo() {
        try {
            double ingActual = 0.0;
            double gasActual = 0.0;
            double ingAnterior = 0.0;
            double gasAnterior = 0.0;

            LocalDate mesPrevFecha = LocalDate.of(anioSeleccionado, mesSeleccionado, 1).minusMonths(1);
            int anioPrev = mesPrevFecha.getYear();
            int mesPrev = mesPrevFecha.getMonthValue();

            List<Movimiento> movActualBD = null;

            if (movimientosPage != null) {
                String claveActual = nombreMesCorto(mesSeleccionado).toLowerCase();
                String clavePrev = nombreMesCorto(mesPrev).toLowerCase();

                for (MovimientosPage.MovimientoRegistro m : movimientosPage.getMovimientos()) {
                    if (m == null) continue;
                    double absMonto = Math.abs(m.importe);
                    String mesKey = m.mes == null ? "" : m.mes.trim().toLowerCase();
                    if (mesKey.length() > 3) {
                        mesKey = mesKey.substring(0, 3);
                    }

                    if (claveActual.equals(mesKey)) {
                        if (esIngresoCompletado(m.tipo, m.estado)) {
                            ingActual += absMonto;
                        } else if (esGastoCompletado(m.tipo, m.estado)) {
                            gasActual += absMonto;
                        }
                    } else if (clavePrev.equals(mesKey)) {
                        if (esIngresoCompletado(m.tipo, m.estado)) {
                            ingAnterior += absMonto;
                        } else if (esGastoCompletado(m.tipo, m.estado)) {
                            gasAnterior += absMonto;
                        }
                    }
                }
            } else {
                movActualBD = movimientoDAO.listar(
                        anioSeleccionado, mesSeleccionado, "", MovimientoDAO.Filtro.TODOS, Integer.MAX_VALUE, 0);
                List<Movimiento> movAnteriorBD = movimientoDAO.listar(
                        anioPrev, mesPrev, "", MovimientoDAO.Filtro.TODOS, Integer.MAX_VALUE, 0);

                ingActual = sumarCompletados(movActualBD, true);
                gasActual = sumarCompletados(movActualBD, false);
                ingAnterior = sumarCompletados(movAnteriorBD, true);
                gasAnterior = sumarCompletados(movAnteriorBD, false);
            }

            double netActual = ingActual - gasActual;
            double netAnterior = ingAnterior - gasAnterior;

            List<Cita> citasHoy = citaDAO.deHoy();
            List<Cita> proximasCitas = citaDAO.proximas(6);
            List<Producto> atencion = productoDAO.necesitanAtencion();
            ProductoStats prodStats = productoDAO.estadisticas();

            actualizarStats(ingActual, gasActual, netActual, ingAnterior, gasAnterior, netAnterior, citasHoy);
            actualizarMid(ingActual, netActual, movActualBD, citasHoy, proximasCitas);
            actualizarInventario(atencion, prodStats);

            revalidate();
            repaint();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Error al cargar resumen", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static boolean esIngresoCompletado(String tipo, String estado) {
        return "Ingreso".equalsIgnoreCase(tipo) && "Cobrado".equalsIgnoreCase(estado);
    }

    private static boolean esGastoCompletado(String tipo, String estado) {
        return "Gasto".equalsIgnoreCase(tipo) && "Pagado".equalsIgnoreCase(estado);
    }

    private static double sumarCompletados(List<Movimiento> lista, boolean ingresos) {
        if (lista == null) return 0.0;
        double total = 0.0;
        for (Movimiento m : lista) {
            if (m == null || m.getImporte() == null) continue;
            boolean match = ingresos
                    ? esIngresoCompletado(m.getTipo(), m.getEstado())
                    : esGastoCompletado(m.getTipo(), m.getEstado());
            if (match) {
                total += m.getImporte().abs().doubleValue();
            }
        }
        return total;
    }

    private void actualizarStats(double ingActual, double gasActual, double netActual,
                                 double ingAnterior, double gasAnterior, double netAnterior,
                                 List<Cita> citasHoy) {
        panelStats.removeAll();

        String subIng = textoVariacion(ingActual, ingAnterior, true);
        String subGas = textoVariacion(gasActual, gasAnterior, false);
        String subNet = textoVariacion(netActual, netAnterior, true);

        int confirmadas = 0;
        int porConfirmar = 0;
        for (Cita c : citasHoy) {
            if ("Confirmada".equalsIgnoreCase(c.getEstado())) {
                confirmadas++;
            } else if ("Pendiente".equalsIgnoreCase(c.getEstado())) {
                porConfirmar++;
            }
        }
        String subCitas = "<html>" + Ui.colored(confirmadas + " confirmadas", Theme.PRIMARY)
                + " &nbsp;" + porConfirmar + " por confirmar</html>";

        panelStats.add(Ui.statCard("Ingresos del mes", FMT_MONEDA.format(Math.round(ingActual)),
                subIng, Theme.MUTED, "wallet", false, 24));
        panelStats.add(Ui.statCard("Gastos del mes", FMT_MONEDA.format(Math.round(gasActual)),
                subGas, Theme.MUTED, "chart", false, 24));
        panelStats.add(Ui.statCard("Ganancia neta", FMT_MONEDA.format(Math.round(netActual)),
                subNet, Theme.MUTED, "arrow-up-right", true, 24));
        panelStats.add(Ui.statCard("Citas de hoy", citasHoy.size() + (citasHoy.size() == 1 ? " cita" : " citas"),
                subCitas, Theme.MUTED, "calendar", false, 24));
    }

    private void actualizarMid(double ingActual, double netActual, List<Movimiento> movActualBD,
                               List<Cita> citasHoy, List<Cita> proximasCitas) {
        panelMid.removeAll();

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.gridx = 0;
        gc.weightx = 0.58;
        gc.insets = new Insets(0, 0, 0, 8);
        panelMid.add(chartCard(ingActual, netActual, movActualBD), gc);

        gc.gridx = 1;
        gc.weightx = 0.42;
        gc.insets = new Insets(0, 8, 0, 0);
        panelMid.add(citasCard(citasHoy, proximasCitas), gc);
    }

    private JComponent chartCard(double ingActual, double netActual, List<Movimiento> movActualBD) {
        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 8));

        JButton btnReporte = Ui.link("Ver reporte ↗");
        btnReporte.addActionListener(e -> irA("Finanzas"));

        int ultimoDia = LocalDate.of(anioSeleccionado, mesSeleccionado, 1).lengthOfMonth();
        String mesCorto = nombreMesCorto(mesSeleccionado);
        String etiquetaRango = "DOP · 1–" + ultimoDia + " " + mesCorto;

        JPanel north = Ui.transparent(new GridLayout(2, 1, 0, 8));
        north.add(Ui.cardHeader(Ui.label("Ganancias y pérdidas", Font.BOLD, 15, Theme.TEXT), btnReporte));
        north.add(Ui.cardHeader(
                Ui.row(14, Ui.legend(Theme.PRIMARY, "Ingresos"), Ui.legend(Theme.BAR_LIGHT, "Gastos")),
                Ui.label(etiquetaRango, Font.PLAIN, 10, Theme.MUTED)));
        c.add(north, BorderLayout.NORTH);

        int tramos = 4;
        String[] labels = new String[tramos];
        double[] ingMiles = new double[tramos];
        double[] gasMiles = new double[tramos];
        double[] ingRaw = new double[tramos];
        double[] gasRaw = new double[tramos];

        int[] starts = {1, 6, 11, 16};
        int[] ends = {5, 10, 15, ultimoDia};
        for (int t = 0; t < tramos; t++) {
            labels[t] = starts[t] + "–" + ends[t] + " " + mesCorto;
        }

        if (movActualBD != null) {
            for (Movimiento m : movActualBD) {
                if (m == null || m.getFecha() == null || m.getImporte() == null) continue;
                int dia = m.getFecha().getDayOfMonth();
                int idx = dia <= 5 ? 0 : (dia <= 10 ? 1 : (dia <= 15 ? 2 : 3));
                double monto = m.getImporte().abs().doubleValue();
                if (esIngresoCompletado(m.getTipo(), m.getEstado())) {
                    ingRaw[idx] += monto;
                } else if (esGastoCompletado(m.getTipo(), m.getEstado())) {
                    gasRaw[idx] += monto;
                }
            }
        } else if (movimientosPage != null) {
            String claveActual = mesCorto.toLowerCase();
            int iMov = 0;
            for (MovimientosPage.MovimientoRegistro m : movimientosPage.getMovimientos()) {
                if (m == null) continue;
                String mesKey = m.mes == null ? "" : m.mes.trim().toLowerCase();
                if (mesKey.length() > 3) mesKey = mesKey.substring(0, 3);
                if (!claveActual.equals(mesKey)) continue;

                int idx = extraerTramoDesdeFecha(m.fecha, iMov++);
                double monto = Math.abs(m.importe);
                if (esIngresoCompletado(m.tipo, m.estado)) {
                    ingRaw[idx] += monto;
                } else if (esGastoCompletado(m.tipo, m.estado)) {
                    gasRaw[idx] += monto;
                }
            }
        }

        double maxDatoMiles = 0.0;
        for (int t = 0; t < tramos; t++) {
            ingMiles[t] = ingRaw[t] / 1000.0;
            gasMiles[t] = gasRaw[t] / 1000.0;
            maxDatoMiles = Math.max(maxDatoMiles, Math.max(ingMiles[t], gasMiles[t]));
        }

        double pasoMiles = maxDatoMiles > 30 ? 10.0 : 5.0;
        double techo = Math.max(pasoMiles * 3.0, Math.ceil(maxDatoMiles / pasoMiles) * pasoMiles);
        int numPasos = (int) Math.round(techo / pasoMiles);
        String[] yTicks = new String[numPasos + 1];
        for (int i = 0; i <= numPasos; i++) {
            double v = i * pasoMiles;
            if (v == 0) {
                yTicks[i] = "$0";
            } else if (Math.abs(v - Math.round(v)) < 0.05) {
                yTicks[i] = "$" + Math.round(v) + " mil";
            } else {
                yTicks[i] = String.format(Locale.US, "$%.1f mil", v);
            }
        }

        c.add(new Ui.BarChart(labels, ingMiles, gasMiles, techo, yTicks), BorderLayout.CENTER);

        double margen = ingActual > 0 ? (netActual / ingActual) * 100.0 : 0.0;

        JPanel foot = Ui.transparent(new BorderLayout());
        foot.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.LINE), new EmptyBorder(10, 0, 0, 0)));
        foot.add(Ui.label("Tu margen de ganancia es del " + FMT_PCT.format(margen) + "%",
                Font.PLAIN, 11, Theme.TEXT), BorderLayout.WEST);

        boolean positivo = netActual >= 0;
        foot.add(Ui.badge(positivo ? "Balance positivo" : "Balance negativo",
                positivo ? Theme.GREEN_BG : Theme.RED_BG,
                positivo ? Theme.PRIMARY : Theme.RED), BorderLayout.EAST);

        c.add(foot, BorderLayout.SOUTH);
        return c;
    }

    private static int extraerTramoDesdeFecha(String fechaStr, int fallbackIndex) {
        if (fechaStr != null && !fechaStr.isBlank()) {
            String digitos = fechaStr.trim().split("[^0-9]")[0];
            if (!digitos.isEmpty()) {
                try {
                    int dia = Integer.parseInt(digitos);
                    if (dia >= 1 && dia <= 31) {
                        return dia <= 5 ? 0 : (dia <= 10 ? 1 : (dia <= 15 ? 2 : 3));
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return fallbackIndex % 4;
    }

    private JComponent citasCard(List<Cita> citasHoy, List<Cita> proximasCitas) {
        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 10));

        int totalHoy = citasHoy != null ? citasHoy.size() : 0;
        c.add(Ui.cardHeader(Ui.label("Próximas citas", Font.BOLD, 15, Theme.TEXT),
                Ui.badge("Hoy · " + totalHoy + (totalHoy == 1 ? " cita" : " citas"),
                        Theme.GREEN_BG, Theme.PRIMARY)), BorderLayout.NORTH);

        JPanel list = Ui.transparent(new GridLayout(0, 1));
        List<Cita> visibles = proximasCitas != null
                ? proximasCitas.subList(0, Math.min(4, proximasCitas.size()))
                : List.of();

        if (visibles.isEmpty()) {
            JPanel empty = Ui.transparent(new BorderLayout());
            empty.setBorder(new EmptyBorder(16, 0, 16, 0));
            empty.add(Ui.label("No hay próximas citas programadas.", Font.PLAIN, 12, Theme.MUTED), BorderLayout.WEST);
            list.add(empty);
        } else {
            for (Cita ct : visibles) {
                JPanel row = Ui.transparent(new BorderLayout(14, 0));
                row.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.LINE),
                        new EmptyBorder(8, 0, 8, 0)));

                String horaStr = ct.getHora() != null ? ct.getHora().format(FMT_HORA) : "--:--";
                String durStr = ct.getDuracionMin() + " min";
                JPanel hora = Ui.twoLine(horaStr, durStr);
                hora.setPreferredSize(new Dimension(56, 34));

                JPanel info = Ui.transparent(new GridLayout(2, 1, 0, 1));
                info.add(Ui.label(ct.getCliente(), Font.BOLD, 12, Theme.TEXT));
                info.add(Ui.label(ct.getServicio(), Font.PLAIN, 10, Theme.MUTED));

                row.add(hora, BorderLayout.WEST);
                row.add(info, BorderLayout.CENTER);
                row.add(Ui.center(Ui.estado(ct.getEstado())), BorderLayout.EAST);
                list.add(row);
            }
        }
        c.add(list, BorderLayout.CENTER);

        int extra = Math.max(0, (proximasCitas != null ? proximasCitas.size() : 0) - visibles.size());
        JButton verAgenda = Ui.link("Ver agenda →");
        verAgenda.addActionListener(e -> irA("Citas"));

        JPanel foot = Ui.transparent(new BorderLayout());
        foot.add(Ui.label(extra + (extra == 1 ? " cita más programada" : " citas más programadas"),
                Font.PLAIN, 10, Theme.MUTED), BorderLayout.WEST);
        foot.add(verAgenda, BorderLayout.EAST);
        c.add(foot, BorderLayout.SOUTH);
        return c;
    }

    private JComponent inventarioCard(List<Producto> atencion, ProductoStats stats) {
        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 12));

        int alertas = stats != null ? (stats.getStockBajo() + stats.getAgotados()) : atencion.size();
        JButton ver = Ui.outline("Ver inventario ↗");
        ver.setFont(Theme.font(Font.PLAIN, 11));
        ver.addActionListener(e -> irA("Inventario"));

        c.add(Ui.cardHeader(
                Ui.row(10, Ui.label("Inventario que necesita atención", Font.BOLD, 15, Theme.TEXT),
                        Ui.badge(alertas + (alertas == 1 ? " producto" : " productos"),
                                Theme.AMBER_BG, Theme.AMBER)),
                ver), BorderLayout.NORTH);

        Ui.DataTable t = new Ui.DataTable(
                new String[]{"PRODUCTO", "CATEGORÍA", "STOCK ACTUAL", "STOCK MÍNIMO", "ESTADO", "ACCIÓN"},
                new double[]{2.2, 1.6, 1.2, 1.2, 1.2, 1.0});

        List<Producto> filas = atencion != null
                ? atencion.subList(0, Math.min(4, atencion.size()))
                : List.of();

        for (final Producto p : filas) {
            boolean agotado = "Agotado".equalsIgnoreCase(p.getEstado());
            String actualStr = p.getStockActual() + (p.getStockActual() == 1 ? " unidad" : " unidades");
            String minStr = p.getStockMinimo() + (p.getStockMinimo() == 1 ? " unidad" : " unidades");

            JButton reponer = Ui.link("Reponer →");
            reponer.addActionListener(e -> reponerProducto(p));

            t.addRow(
                    Ui.label(p.getNombre(), Font.BOLD, 12, Theme.TEXT),
                    p.getCategoria(),
                    Ui.label(actualStr, Font.BOLD, 12, agotado ? Theme.RED : Theme.AMBER),
                    minStr,
                    Ui.estado(p.getEstado()),
                    reponer
            );
        }

        c.add(t, BorderLayout.CENTER);
        return c;
    }

    private void actualizarInventario(List<Producto> atencion, ProductoStats stats) {
        panelInventario.removeAll();
        panelInventario.add(inventarioCard(atencion, stats), BorderLayout.CENTER);
    }

    private void reponerProducto(Producto p) {
        int sugerido = Math.max(1, p.getStockMinimo() - p.getStockActual());
        String input = JOptionPane.showInputDialog(
                this,
                "Cantidad a reponer para \"" + p.getNombre() + "\" (Actual: " + p.getStockActual() + "):",
                String.valueOf(sugerido)
        );
        if (input == null) {
            return;
        }
        try {
            int cant = Integer.parseInt(input.trim());
            if (cant <= 0) {
                JOptionPane.showMessageDialog(this, "La cantidad debe ser mayor que cero.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            movimientoStockDAO.reponer(p.getId(), cant, "Reposición desde Resumen");
            refrescarTodo();
            Window w = SwingUtilities.getWindowAncestor(this);
            if (w instanceof MainFrame) {
                ((MainFrame) w).refrescarBadges();
            }
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Ingresa un número entero válido.",
                    "Formato inválido", JOptionPane.WARNING_MESSAGE);
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Error al reponer", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void irA(String destino) {
        if (onNavigate != null) {
            onNavigate.accept(destino);
            return;
        }
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof MainFrame) {
            ((MainFrame) w).navegarA(destino);
        }
    }

    private static String textoVariacion(double actual, double anterior, boolean positivoEsBueno) {
        if (anterior == 0.0) {
            return "Sin registro mes anterior";
        }
        BigDecimal a = BigDecimal.valueOf(actual);
        BigDecimal b = BigDecimal.valueOf(anterior);
        double pct = a.subtract(b)
                .multiply(BigDecimal.valueOf(100))
                .divide(b.abs(), 1, RoundingMode.HALF_UP)
                .doubleValue();
        boolean sube = pct >= 0;
        String flecha = sube ? "↗ " : "↘ ";
        boolean bueno = positivoEsBueno ? sube : !sube;
        Color color = bueno ? Theme.PRIMARY : Theme.RED;
        return "<html>" + Ui.colored(flecha + FMT_PCT.format(Math.abs(pct)) + "%", color)
                + " vs. mes anterior</html>";
    }

    private static String formatearMesAnio(int anio, int mes) {
        String nombre = nombreMesLargo(mes);
        return nombre.substring(0, 1).toUpperCase() + nombre.substring(1) + " " + anio;
    }

    private static String nombreMesLargo(int mes) {
        return switch (mes) {
            case 1 -> "enero";
            case 2 -> "febrero";
            case 3 -> "marzo";
            case 4 -> "abril";
            case 5 -> "mayo";
            case 6 -> "junio";
            case 7 -> "julio";
            case 8 -> "agosto";
            case 9 -> "septiembre";
            case 10 -> "octubre";
            case 11 -> "noviembre";
            case 12 -> "diciembre";
            default -> Month.of(Math.max(1, Math.min(12, mes))).name().toLowerCase();
        };
    }

    private static String nombreMesCorto(int mes) {
        return switch (mes) {
            case 1 -> "ene";
            case 2 -> "feb";
            case 3 -> "mar";
            case 4 -> "abr";
            case 5 -> "may";
            case 6 -> "jun";
            case 7 -> "jul";
            case 8 -> "ago";
            case 9 -> "sep";
            case 10 -> "oct";
            case 11 -> "nov";
            case 12 -> "dic";
            default -> "";
        };
    }
}