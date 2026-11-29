package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MovimientosPage extends Page {

    public static class MovimientoRegistro {
        public final String codigo;
        public final String concepto;
        public final String tipo;      // "Ingreso", "Gasto", "Por cobrar"
        public final String categoria; // "Servicios", "Nómina", "Alquiler", "Productos", "Otros"
        public final String fecha;
        public final String mes;
        public final String metodo;
        public final double importe;   // positivo para ingreso/por cobrar, negativo para gasto
        public String estado;          // "Cobrado", "Pagado", "Pendiente"

        public MovimientoRegistro(String codigo, String concepto, String tipo, String categoria,
                                  String fecha, String mes, String metodo, double importe, String estado) {
            this.codigo = codigo;
            this.concepto = concepto;
            this.tipo = tipo;
            this.categoria = categoria;
            this.fecha = fecha;
            this.mes = mes;
            this.metodo = metodo;
            this.importe = importe;
            this.estado = estado;
        }
    }

    private static final int TAMANO_PAGINA = 6;

    private final List<MovimientoRegistro> movimientos = new ArrayList<>();
    private final List<MovimientoRegistro> filtrados = new ArrayList<>();

    private final Ui.DataTable tabla;
    private final Ui.SearchField buscador;
    private final Ui.Badge badgeTotal;
    private final JLabel lblInfoPaginacion;
    private final JButton btnFiltrar;
    private final JPanel panelPaginacion;

    private String filtroTipo = "Todos";
    private int paginaActual = 1;
    private int totalPaginas = 1;
    private Runnable onCambio;

    public MovimientosPage() {
        super("Movimientos", false);
        cargarDatosIniciales();

        JButton exportar = Ui.outline("Exportar");
        exportar.addActionListener(e -> exportarCsv());

        JButton nuevo = Ui.primary("+ Nuevo movimiento");
        nuevo.addActionListener(e -> abrirModalNuevoMovimiento());

        JPanel header = Ui.pageHeader("Movimientos", "chart", Ui.row(10, exportar, nuevo));
        aplicarIconoEncabezado(header, MainFrame.iconoMenu("movimientos", 22, Theme.PRIMARY));
        put(header);

        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 14));
        c.setBorder(new EmptyBorder(18, 22, 16, 22));

        btnFiltrar = Ui.outline("Filtrar");
        btnFiltrar.setFont(Theme.font(Font.PLAIN, 12));
        btnFiltrar.setIcon(Icons.of("chevron", 12, Theme.MUTED));
        btnFiltrar.setHorizontalTextPosition(SwingConstants.LEFT);
        btnFiltrar.addActionListener(e -> abrirMenuFiltroTipo());

        buscador = new Ui.SearchField("Buscar movimiento...", 200);
        buscador.onChange(() -> {
            paginaActual = 1;
            refrescarTabla();
        });

        badgeTotal = Ui.badge("0 movimientos", Theme.BG, Theme.MUTED);

        c.add(Ui.cardHeader(
                Ui.row(10, Ui.label("Últimos movimientos", Font.BOLD, 15, Theme.TEXT), badgeTotal),
                Ui.row(10, buscador, btnFiltrar)), BorderLayout.NORTH);

        tabla = new Ui.DataTable(
                new String[]{"CONCEPTO", "FECHA", "MÉTODO DE PAGO", "IMPORTE", "ESTADO", "ACCIÓN"},
                new double[]{2.1, 1.1, 1.2, 1.2, 1.0, 1.2});
        c.add(tabla, BorderLayout.CENTER);

        panelPaginacion = Ui.pager("Mostrando movimientos", "<", "1", ">");
        panelPaginacion.setBorder(new EmptyBorder(12, 0, 0, 0));
        lblInfoPaginacion = (JLabel) panelPaginacion.getComponent(0);
        c.add(panelPaginacion, BorderLayout.SOUTH);
        put(c);

        refrescarTabla();
    }

    public void setOnCambio(Runnable onCambio) {
        this.onCambio = onCambio;
    }

    public List<MovimientoRegistro> getMovimientos() {
        return Collections.unmodifiableList(movimientos);
    }

    private void notificarCambio() {
        if (onCambio != null) {
            onCambio.run();
        }
    }

    private void aplicarIconoEncabezado(Container root, Icon icono) {
        if (icono == null) return;
        for (int i = 0; i < root.getComponentCount(); i++) {
            Component comp = root.getComponent(i);
            if (comp instanceof JLabel) {
                JLabel lbl = (JLabel) comp;
                if ("Movimientos".equals(lbl.getText())) {
                    lbl.setIcon(icono);
                    lbl.setIconTextGap(10);
                    return;
                }
            } else if (comp instanceof Container) {
                aplicarIconoEncabezado((Container) comp, icono);
            }
        }
    }

    private void cargarDatosIniciales() {
        movimientos.add(new MovimientoRegistro("MOV-048", "Limpieza facial · María González", "Ingreso", "Servicios", "19 nov 2026", "Nov", "Tarjeta", 2500, "Cobrado"));
        movimientos.add(new MovimientoRegistro("MOV-047", "Compra de productos · Beauty Pro", "Gasto", "Productos", "19 nov 2026", "Nov", "Transferencia", -6000, "Pagado"));
        movimientos.add(new MovimientoRegistro("MOV-046", "Masaje relajante · Carlos Ramírez", "Ingreso", "Servicios", "18 nov 2026", "Nov", "Efectivo", 1800, "Cobrado"));
        movimientos.add(new MovimientoRegistro("MOV-045", "Tratamiento facial · Ana Martínez", "Por cobrar", "Servicios", "17 nov 2026", "Nov", "Transferencia", 3500, "Pendiente"));
        movimientos.add(new MovimientoRegistro("MOV-044", "Manicure y pedicure · Laura Peña", "Ingreso", "Servicios", "16 nov 2026", "Nov", "Efectivo", 2200, "Cobrado"));
        movimientos.add(new MovimientoRegistro("MOV-043", "Servicio eléctrico local", "Gasto", "Servicios", "15 nov 2026", "Nov", "Transferencia", -2800, "Pagado"));
        movimientos.add(new MovimientoRegistro("MOV-042", "Paquete capilar · Sofía Díaz", "Por cobrar", "Servicios", "14 nov 2026", "Nov", "Tarjeta", 5000, "Pendiente"));
    }

    private void abrirMenuFiltroTipo() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        List<String> opciones = Arrays.asList("Todos", "Ingreso", "Gasto", "Por cobrar");
        for (int i = 0; i < opciones.size(); i++) {
            final String tipo = opciones.get(i);
            JMenuItem item = new JMenuItem(tipo);
            item.setFont(Theme.font(Font.PLAIN, 12));
            item.addActionListener(ev -> {
                filtroTipo = tipo;
                btnFiltrar.setText("Todos".equals(tipo) ? "Filtrar" : tipo);
                paginaActual = 1;
                refrescarTabla();
            });
            menu.add(item);
        }
        menu.show(btnFiltrar, 0, btnFiltrar.getHeight() + 4);
    }

    private void refrescarTabla() {
        String texto = buscador.getText() == null ? "" : buscador.getText().trim().toLowerCase();
        filtrados.clear();

        for (int i = 0; i < movimientos.size(); i++) {
            MovimientoRegistro m = movimientos.get(i);
            boolean matchTipo = "Todos".equals(filtroTipo) || m.tipo.equalsIgnoreCase(filtroTipo);
            boolean matchTexto = texto.isEmpty()
                    || m.concepto.toLowerCase().contains(texto)
                    || m.codigo.toLowerCase().contains(texto)
                    || m.metodo.toLowerCase().contains(texto)
                    || m.categoria.toLowerCase().contains(texto);
            if (matchTipo && matchTexto) {
                filtrados.add(m);
            }
        }

        int total = filtrados.size();
        totalPaginas = Math.max(1, (int) Math.ceil((double) total / TAMANO_PAGINA));
        if (paginaActual > totalPaginas) {
            paginaActual = totalPaginas;
        }

        int offset = (paginaActual - 1) * TAMANO_PAGINA;
        int fin = Math.min(total, offset + TAMANO_PAGINA);

        badgeTotal.setText(total + (total == 1 ? " movimiento" : " movimientos"));
        tabla.clearRows();

        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        for (int i = offset; i < fin; i++) {
            final MovimientoRegistro m = filtrados.get(i);
            String importeTexto;
            Color importeColor;
            if ("Por cobrar".equalsIgnoreCase(m.tipo)) {
                importeTexto = "RD$ " + nf.format(Math.abs(m.importe));
                importeColor = Theme.TEXT;
            } else if (m.importe >= 0) {
                importeTexto = "+ RD$ " + nf.format(m.importe);
                importeColor = Theme.PRIMARY;
            } else {
                importeTexto = "- RD$ " + nf.format(Math.abs(m.importe));
                importeColor = Theme.RED;
            }

            JPanel conceptoCell = new JPanel();
            conceptoCell.setLayout(new BoxLayout(conceptoCell, BoxLayout.Y_AXIS));
            conceptoCell.setOpaque(false);
            conceptoCell.setBorder(new EmptyBorder(3, 0, 3, 0));
            JLabel lblConc = Ui.label(m.concepto, Font.BOLD, 12, Theme.TEXT);
            lblConc.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel lblCod = Ui.label(m.codigo + " · " + m.categoria, Font.PLAIN, 11, Theme.MUTED);
            lblCod.setAlignmentX(Component.LEFT_ALIGNMENT);
            conceptoCell.add(lblConc);
            conceptoCell.add(lblCod);

            boolean pendiente = "Pendiente".equalsIgnoreCase(m.estado);
            JButton btnAccion = new JButton(pendiente ? "Registrar pago →" : "Ver detalle →");
            btnAccion.setFont(Theme.font(Font.BOLD, 12));
            btnAccion.setForeground(Theme.PRIMARY);
            btnAccion.setContentAreaFilled(false);
            btnAccion.setBorderPainted(false);
            btnAccion.setFocusPainted(false);
            btnAccion.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnAccion.addActionListener(e -> {
                if (pendiente) {
                    m.estado = "Gasto".equalsIgnoreCase(m.tipo) ? "Pagado" : "Cobrado";
                    refrescarTabla();
                    notificarCambio();
                } else {
                    mostrarDetalle(m);
                }
            });

            tabla.addRow(
                    conceptoCell,
                    m.fecha,
                    m.metodo,
                    Ui.label(importeTexto, Font.BOLD, 12, importeColor),
                    Ui.estado(m.estado),
                    btnAccion
            );
        }

        if (total == 0) {
            lblInfoPaginacion.setText("Mostrando 0 movimientos");
        } else {
            lblInfoPaginacion.setText("Mostrando " + (offset + 1) + "-" + fin + " de " + total + " movimientos");
        }

        actualizarPaginacion();
    }

    private void actualizarPaginacion() {
        JPanel botonesDer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        botonesDer.setOpaque(false);

        JButton prev = crearBotonPagina("<", paginaActual > 1, false);
        prev.addActionListener(e -> {
            if (paginaActual > 1) {
                paginaActual--;
                refrescarTabla();
            }
        });
        botonesDer.add(prev);

        for (int p = 1; p <= totalPaginas; p++) {
            final int pagina = p;
            boolean activa = (pagina == paginaActual);
            JButton num = crearBotonPagina(String.valueOf(pagina), true, activa);
            num.addActionListener(e -> {
                paginaActual = pagina;
                refrescarTabla();
            });
            botonesDer.add(num);
        }

        JButton next = crearBotonPagina(">", paginaActual < totalPaginas, false);
        next.addActionListener(e -> {
            if (paginaActual < totalPaginas) {
                paginaActual++;
                refrescarTabla();
            }
        });
        botonesDer.add(next);

        if (panelPaginacion.getLayout() instanceof BorderLayout) {
            BorderLayout bl = (BorderLayout) panelPaginacion.getLayout();
            Component east = bl.getLayoutComponent(BorderLayout.EAST);
            if (east != null) {
                panelPaginacion.remove(east);
            }
            panelPaginacion.add(botonesDer, BorderLayout.EAST);
        } else {
            while (panelPaginacion.getComponentCount() > 1) {
                panelPaginacion.remove(1);
            }
            panelPaginacion.add(botonesDer);
        }

        panelPaginacion.revalidate();
        panelPaginacion.repaint();
    }

    private JButton crearBotonPagina(String texto, boolean habilitado, boolean activa) {
        JButton btn = new JButton(texto);
        btn.setFont(Theme.font(activa ? Font.BOLD : Font.PLAIN, 12));
        btn.setEnabled(habilitado);
        btn.setFocusPainted(false);
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.setCursor(Cursor.getPredefinedCursor(habilitado ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        Dimension dim = new Dimension(30, 30);
        btn.setPreferredSize(dim);
        btn.setMinimumSize(dim);
        btn.setMaximumSize(dim);
        btn.setBackground(activa ? Theme.HIGHLIGHT : Color.WHITE);
        btn.setForeground(activa ? Theme.PRIMARY_DARK : Theme.TEXT);
        btn.setBorder(BorderFactory.createLineBorder(activa ? Theme.PRIMARY : Theme.BORDER));
        return btn;
    }

    private void mostrarDetalle(MovimientoRegistro m) {
        JOptionPane.showMessageDialog(
                this,
                "Código: " + m.codigo + "\n"
                        + "Concepto: " + m.concepto + "\n"
                        + "Tipo: " + m.tipo + "\n"
                        + "Categoría: " + m.categoria + "\n"
                        + "Fecha: " + m.fecha + "\n"
                        + "Método de pago: " + m.metodo + "\n"
                        + "Estado: " + m.estado,
                "Detalle del movimiento",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void abrirModalNuevoMovimiento() {
        JTextField txtConcepto = new JTextField(22);
        JComboBox<String> cmbTipo = new JComboBox<>(new String[]{"Ingreso", "Gasto", "Por cobrar"});
        JComboBox<String> cmbCategoria = new JComboBox<>(new String[]{"Servicios", "Nómina", "Alquiler", "Productos", "Otros"});
        JComboBox<String> cmbMetodo = new JComboBox<>(new String[]{"Efectivo", "Tarjeta", "Transferencia"});
        JTextField txtImporte = new JTextField(12);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Concepto *:"));
        panel.add(txtConcepto);
        panel.add(new JLabel("Tipo *:"));
        panel.add(cmbTipo);
        panel.add(new JLabel("Categoría *:"));
        panel.add(cmbCategoria);
        panel.add(new JLabel("Método de pago *:"));
        panel.add(cmbMetodo);
        panel.add(new JLabel("Importe (RD$) *:"));
        panel.add(txtImporte);

        int res = JOptionPane.showConfirmDialog(
                this, panel, "Nuevo movimiento", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (res == JOptionPane.OK_OPTION) {
            String concepto = txtConcepto.getText().trim();
            if (concepto.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Ingresa un concepto.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }
            double monto;
            try {
                monto = Double.parseDouble(txtImporte.getText().trim().replace(",", ""));
                if (monto <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Ingresa un importe válido mayor que 0.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String tipo = (String) cmbTipo.getSelectedItem();
            String categoria = (String) cmbCategoria.getSelectedItem();
            String metodo = (String) cmbMetodo.getSelectedItem();
            String estado = "Por cobrar".equals(tipo) ? "Pendiente" : ("Gasto".equals(tipo) ? "Pagado" : "Cobrado");
            double importeFinal = "Gasto".equals(tipo) ? -monto : monto;
            String codigo = String.format("MOV-%03d", movimientos.size() + 1);

            movimientos.add(0, new MovimientoRegistro(
                    codigo, concepto, tipo, categoria, "29 nov 2026", "Nov", metodo, importeFinal, estado
            ));
            paginaActual = 1;
            refrescarTabla();
            notificarCambio();
        }
    }

    private void exportarCsv() {
        StringBuilder sb = new StringBuilder("Codigo,Concepto,Tipo,Categoria,Fecha,Metodo,Importe,Estado\n");
        for (MovimientoRegistro m : filtrados) {
            sb.append(m.codigo).append(",")
              .append("\"").append(m.concepto.replace("\"", "")).append("\",")
              .append(m.tipo).append(",")
              .append(m.categoria).append(",")
              .append(m.fecha).append(",")
              .append(m.metodo).append(",")
              .append(m.importe).append(",")
              .append(m.estado).append("\n");
        }
        JTextArea area = new JTextArea(sb.toString(), 12, 55);
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Exportar movimientos (CSV)", JOptionPane.PLAIN_MESSAGE);
    }
}