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
        public String concepto;
        public String tipo;      // "Ingreso", "Gasto", "Por cobrar"
        public String categoria; // "Servicios", "Nómina", "Alquiler", "Productos", "Otros"
        public String fecha;
        public String mes;
        public String metodo;
        public double importe;   // positivo para ingreso/por cobrar, negativo para gasto
        public String estado;    // "Cobrado", "Pagado", "Pendiente"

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
        nuevo.addActionListener(e -> abrirModalMovimiento(null));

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
                new String[]{"CONCEPTO", "FECHA", "MÉTODO DE PAGO", "IMPORTE", "ESTADO", "ACCIONES"},
                new double[]{2.1, 1.0, 1.1, 1.1, 1.0, 1.4});
        c.add(tabla, BorderLayout.CENTER);

        panelPaginacion = Ui.pager("Mostrando movimientos", "<", "1", ">");
        panelPaginacion.setBorder(new EmptyBorder(12, 0, 0, 0));
        lblInfoPaginacion = (JLabel) panelPaginacion.getComponent(0);
        c.add(panelPaginacion, BorderLayout.SOUTH);
        put(c);

        refrescarTabla();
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

    private static JButton botonCircularVerde(String iconName, String tooltip) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = Math.min(getWidth(), getHeight());
                int x = (getWidth() - s) / 2;
                int y = (getHeight() - s) / 2;
                g2.setColor(getModel().isRollover() ? Theme.PRIMARY : Theme.PRIMARY_DARK);
                g2.fillOval(x, y, s, s);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setIcon(Icons.of(iconName, 13, Color.WHITE));
        btn.setToolTipText(tooltip);
        btn.setPreferredSize(new Dimension(28, 28));
        btn.setMinimumSize(new Dimension(28, 28));
        btn.setMaximumSize(new Dimension(28, 28));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setRolloverEnabled(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static JButton botonCircularRegistrarPago(String tooltip) {
        Color base = new Color(0xD4, 0xB4, 0x27);
        Color hover = Theme.AMBER;
        Color fg = new Color(0x2B, 0x24, 0x06);

        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = Math.min(getWidth(), getHeight());
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                int x = cx - s / 2;
                int y = cy - s / 2;

                g2.setColor(getModel().isRollover() ? hover : base);
                g2.fillOval(x, y, s, s);

                g2.setColor(fg);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(cx - 5, cy, cx - 1, cy + 4);
                g2.drawLine(cx - 1, cy + 4, cx + 6, cy - 4);
                g2.dispose();
            }
        };
        btn.setToolTipText(tooltip);
        btn.setPreferredSize(new Dimension(28, 28));
        btn.setMinimumSize(new Dimension(28, 28));
        btn.setMaximumSize(new Dimension(28, 28));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setRolloverEnabled(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static JPanel filaAccionesCentrada(JButton... botones) {
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        fila.setOpaque(false);
        for (JButton b : botones) {
            fila.add(b);
        }
        return fila;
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
            item.setBackground(Color.WHITE);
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
            JButton principal = pendiente
                    ? botonCircularRegistrarPago("Registrar pago")
                    : botonCircularVerde("eye", "Ver detalle");

            principal.addActionListener(e -> {
                if (pendiente) {
                    boolean confPago = DialogoApp.confirmar(
                            this,
                            "Registrar pago",
                            "¿Marcar el movimiento " + m.codigo + " (" + m.concepto + ") como "
                                    + ("Gasto".equalsIgnoreCase(m.tipo) ? "Pagado" : "Cobrado") + "?",
                            "Confirmar",
                            false
                    );
                    if (confPago) {
                        ejecutarConCarga("Registrando pago...", () -> {
                            m.estado = "Gasto".equalsIgnoreCase(m.tipo) ? "Pagado" : "Cobrado";
                            refrescarTabla();
                            notificarCambio();
                            DialogoApp.info(this, "Estado actualizado",
                                    "El movimiento " + m.codigo + " se marcó como " + m.estado + ".");
                        });
                    }
                } else {
                    mostrarDetalle(m);
                }
            });

            JButton edit = botonCircularVerde("edit", "Editar");
            JButton del = botonCircularVerde("trash", "Eliminar");
            edit.addActionListener(e -> abrirModalMovimiento(m));
            del.addActionListener(e -> eliminarMovimiento(m));

            tabla.addRow(
                    conceptoCell,
                    m.fecha,
                    m.metodo,
                    Ui.label(importeTexto, Font.BOLD, 12, importeColor),
                    Ui.estado(m.estado),
                    filaAccionesCentrada(principal, edit, del)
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
        DialogoApp.info(
                this,
                "Detalle del movimiento",
                "Código: " + m.codigo + "\n"
                        + "Concepto: " + m.concepto + "\n"
                        + "Tipo: " + m.tipo + "\n"
                        + "Categoría: " + m.categoria + "\n"
                        + "Fecha: " + m.fecha + "\n"
                        + "Método de pago: " + m.metodo + "\n"
                        + "Estado: " + m.estado
        );
    }

    private void abrirModalMovimiento(MovimientoRegistro existente) {
        boolean esNuevo = (existente == null);
        JTextField txtConcepto = new JTextField(esNuevo ? "" : existente.concepto, 22);
        JComboBox<String> cmbTipo = new JComboBox<>(new String[]{"Ingreso", "Gasto", "Por cobrar"});
        JComboBox<String> cmbCategoria = new JComboBox<>(new String[]{"Servicios", "Nómina", "Alquiler", "Productos", "Otros"});
        JComboBox<String> cmbMetodo = new JComboBox<>(new String[]{"Efectivo", "Tarjeta", "Transferencia"});
        JTextField txtImporte = new JTextField(esNuevo ? "" : String.valueOf(Math.abs(existente.importe)), 12);

        if (!esNuevo) {
            cmbTipo.setSelectedItem(existente.tipo);
            cmbCategoria.setSelectedItem(existente.categoria);
            cmbMetodo.setSelectedItem(existente.metodo);
        }

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.setOpaque(false);
        panel.add(Ui.label("Concepto *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtConcepto);
        panel.add(Ui.label("Tipo *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(cmbTipo);
        panel.add(Ui.label("Categoría *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(cmbCategoria);
        panel.add(Ui.label("Método de pago *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(cmbMetodo);
        panel.add(Ui.label("Importe (RD$) *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtImporte);

        boolean ok = DialogoApp.formulario(
                this,
                esNuevo ? "Nuevo movimiento" : "Editar movimiento",
                esNuevo ? "Registra un ingreso, gasto o cuenta por cobrar" : "Actualiza los datos de " + existente.codigo,
                panel,
                esNuevo ? "Guardar movimiento" : "Guardar cambios"
        );

        if (ok) {
            String concepto = txtConcepto.getText().trim();
            if (concepto.isEmpty()) {
                DialogoApp.aviso(this, "Aviso", "Ingresa un concepto.");
                return;
            }
            double monto;
            try {
                monto = Double.parseDouble(txtImporte.getText().trim().replace(",", ""));
                if (monto <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                DialogoApp.aviso(this, "Aviso", "Ingresa un importe válido mayor que 0.");
                return;
            }

            String tipo = (String) cmbTipo.getSelectedItem();
            String categoria = (String) cmbCategoria.getSelectedItem();
            String metodo = (String) cmbMetodo.getSelectedItem();
            String estado = "Por cobrar".equals(tipo) ? "Pendiente" : ("Gasto".equals(tipo) ? "Pagado" : "Cobrado");
            double importeFinal = "Gasto".equals(tipo) ? -monto : monto;

            ejecutarConCarga(esNuevo ? "Guardando movimiento..." : "Actualizando movimiento...", () -> {
                if (esNuevo) {
                    String codigo = String.format("MOV-%03d", movimientos.size() + 1);
                    movimientos.add(0, new MovimientoRegistro(
                            codigo, concepto, tipo, categoria, "29 nov 2026", "Nov", metodo, importeFinal, estado
                    ));
                    paginaActual = 1;
                    refrescarTabla();
                    notificarCambio();
                    DialogoApp.info(this, "Movimiento creado", "El movimiento se registró correctamente.");
                } else {
                    existente.concepto = concepto;
                    existente.tipo = tipo;
                    existente.categoria = categoria;
                    existente.metodo = metodo;
                    existente.importe = importeFinal;
                    existente.estado = estado;
                    refrescarTabla();
                    notificarCambio();
                    DialogoApp.info(this, "Movimiento actualizado", "Los cambios se guardaron correctamente.");
                }
            });
        }
    }

    private void eliminarMovimiento(MovimientoRegistro m) {
        boolean conf = DialogoApp.confirmar(
                this,
                "Confirmar eliminación",
                "¿Eliminar el movimiento " + m.codigo + " (" + m.concepto + ")?",
                "Eliminar",
                true
        );
        if (conf) {
            ejecutarConCarga("Eliminando movimiento...", () -> {
                movimientos.remove(m);
                refrescarTabla();
                notificarCambio();
                DialogoApp.info(this, "Movimiento eliminado", "El movimiento se eliminó correctamente.");
            });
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
        JTextArea area = new JTextArea(sb.toString(), 10, 50);
        area.setEditable(false);
        area.setFont(Theme.font(Font.PLAIN, 12));
        area.setForeground(Theme.TEXT);
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        DialogoApp.formulario(this, "Exportar movimientos (CSV)", "Copia o revisa los registros exportados",
                sp, "Cerrar");
    }
}