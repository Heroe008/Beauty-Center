package view;

import dao.DaoException;
import dao.ProductoDAO;
import modelo.Categoria;
import modelo.Producto;
import modelo.ProductoStats;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.util.List;

public class InventarioPage extends Page {

    private static final int TAMANO_PAGINA = 6;

    private final MainFrame mainFrame;
    private final ProductoDAO productoDAO = new ProductoDAO();

    private final JLabel lblTotalProd;
    private final JLabel lblStockDisp;
    private final JLabel lblStockBajo;
    private final JLabel lblAgotados;

    private final Ui.Badge badgeTotal;
    private final Ui.SearchField buscador;
    private final JButton btnCategoria;
    private final Ui.DataTable tabla;
    private final JLabel lblInfoPaginacion;
    private final JPanel panelPaginacion;

    private Integer categoriaSeleccionadaId = null;
    private String categoriaSeleccionadaNombre = "Todas las categorías";
    private String filtroTab = "Todos";
    private int paginaActual = 1;
    private int totalPaginas = 1;

    private JToggleButton tabTodos;
    private JToggleButton tabBajo;
    private JToggleButton tabAgotados;

    public InventarioPage() {
        this(null);
    }

    public InventarioPage(MainFrame mainFrame) {
        super("Inventario", false);
        this.mainFrame = mainFrame;

        JButton exportar = Ui.outline("Exportar");
        exportar.addActionListener(e -> exportarCsv());

        JButton nuevo = Ui.primary("+ Nuevo producto");
        nuevo.addActionListener(e -> abrirModalProducto(null));

        put(Ui.pageHeader("Inventario", "box", Ui.row(10, exportar, nuevo)));

        JPanel stats = Ui.transparent(new GridLayout(1, 4, 16, 0));
        JPanel cardTotal = Ui.miniStat("Productos registrados", "0", "box", Theme.TEXT);
        JPanel cardDisp = Ui.miniStat("Stock disponible", "0 productos", "check", Theme.PRIMARY);
        JPanel cardBajo = Ui.miniStat("Stock bajo", "0 productos", "alert", Theme.AMBER);
        JPanel cardAgot = Ui.miniStat("Productos agotados", "0 productos", "x", Theme.RED);

        lblTotalProd = extraerValorMiniStat(cardTotal);
        lblStockDisp = extraerValorMiniStat(cardDisp);
        lblStockBajo = extraerValorMiniStat(cardBajo);
        lblAgotados = extraerValorMiniStat(cardAgot);

        stats.add(cardTotal);
        stats.add(cardDisp);
        stats.add(cardBajo);
        stats.add(cardAgot);
        put(stats);
        gap(16);

        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 12));

        badgeTotal = Ui.badge("0 productos", Theme.BG, Theme.MUTED);

        buscador = new Ui.SearchField("Buscar producto o código...", 210);
        buscador.onChange(() -> {
            paginaActual = 1;
            cargarTabla();
        });

        btnCategoria = Ui.outline(categoriaSeleccionadaNombre);
        btnCategoria.setFont(Theme.font(Font.PLAIN, 12));
        btnCategoria.setIcon(Icons.of("chevron", 12, Theme.MUTED));
        btnCategoria.setHorizontalTextPosition(SwingConstants.LEFT);
        btnCategoria.addActionListener(e -> abrirMenuCategorias());

        JPanel topCard = Ui.transparent(new BorderLayout(0, 10));
        topCard.add(Ui.cardHeader(
                Ui.row(10, Ui.label("Todos los productos", Font.BOLD, 15, Theme.TEXT), badgeTotal),
                Ui.row(10, buscador, btnCategoria)
        ), BorderLayout.NORTH);

        tabTodos = new Ui.TabButton("Todos");
        tabBajo = new Ui.TabButton("Stock bajo");
        tabAgotados = new Ui.TabButton("Agotados");

        ButtonGroup grupoTabs = new ButtonGroup();
        grupoTabs.add(tabTodos);
        grupoTabs.add(tabBajo);
        grupoTabs.add(tabAgotados);
        tabTodos.setSelected(true);

        tabTodos.addActionListener(e -> {
            filtroTab = "Todos";
            paginaActual = 1;
            cargarTabla();
        });
        tabBajo.addActionListener(e -> {
            filtroTab = "Stock bajo";
            paginaActual = 1;
            cargarTabla();
        });
        tabAgotados.addActionListener(e -> {
            filtroTab = "Agotados";
            paginaActual = 1;
            cargarTabla();
        });

        topCard.add(Ui.row(6, tabTodos, tabBajo, tabAgotados), BorderLayout.SOUTH);
        c.add(topCard, BorderLayout.NORTH);

        tabla = new Ui.DataTable(
                new String[]{"PRODUCTO", "CATEGORÍA", "STOCK ACTUAL", "STOCK MÍNIMO", "ESTADO", "ACCIÓN"},
                new double[]{2.1, 1.2, 1.2, 1.2, 1.1, 1.1}
        );
        c.add(tabla, BorderLayout.CENTER);

        panelPaginacion = Ui.pager("Mostrando productos", "<", "1", ">");
        lblInfoPaginacion = (JLabel) panelPaginacion.getComponent(0);
        c.add(panelPaginacion, BorderLayout.SOUTH);

        put(c);
        refrescarTodo();
    }

    private void abrirMenuCategorias() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        JMenuItem itemTodas = new JMenuItem("Todas las categorías");
        itemTodas.setFont(Theme.font(Font.PLAIN, 12));
        itemTodas.setBackground(Color.WHITE);
        itemTodas.addActionListener(ev -> {
            categoriaSeleccionadaId = null;
            categoriaSeleccionadaNombre = "Todas las categorías";
            btnCategoria.setText(categoriaSeleccionadaNombre);
            paginaActual = 1;
            cargarTabla();
        });
        menu.add(itemTodas);

        try {
            List<Categoria> cats = productoDAO.listarCategorias();
            for (Categoria cat : cats) {
                final Integer idCat = cat.getId();
                final String nomCat = cat.getNombre();
                JMenuItem item = new JMenuItem(nomCat);
                item.setFont(Theme.font(Font.PLAIN, 12));
                item.setBackground(Color.WHITE);
                item.addActionListener(ev -> {
                    categoriaSeleccionadaId = idCat;
                    categoriaSeleccionadaNombre = nomCat;
                    btnCategoria.setText(categoriaSeleccionadaNombre);
                    paginaActual = 1;
                    cargarTabla();
                });
                menu.add(item);
            }
        } catch (DaoException ignored) {
        }

        menu.show(btnCategoria, 0, btnCategoria.getHeight() + 4);
    }

    public void refrescarTodo() {
        try {
            ProductoStats st = productoDAO.estadisticas();
            int total = st.getRegistrados();
            int disp = st.getDisponibles();
            int bajo = st.getStockBajo();
            int agot = st.getAgotados();

            lblTotalProd.setText(String.valueOf(total));
            lblStockDisp.setText(disp + (disp == 1 ? " producto" : " productos"));
            lblStockBajo.setText(bajo + (bajo == 1 ? " producto" : " productos"));
            lblAgotados.setText(agot + (agot == 1 ? " producto" : " productos"));

            tabTodos.setText("Todos (" + total + ")");
            tabBajo.setText("Stock bajo (" + bajo + ")");
            tabAgotados.setText("Agotados (" + agot + ")");

            cargarTabla();
            if (mainFrame != null) {
                mainFrame.refrescarBadges();
            }
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error de inventario", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarTabla() {
        try {
            String texto = buscador.getText() == null ? "" : buscador.getText().trim();

            int totalFil = productoDAO.contar(texto, categoriaSeleccionadaId, filtroTab);
            totalPaginas = Math.max(1, (int) Math.ceil((double) totalFil / TAMANO_PAGINA));
            if (paginaActual > totalPaginas) {
                paginaActual = totalPaginas;
            }

            int offset = (paginaActual - 1) * TAMANO_PAGINA;
            List<Producto> pagina = productoDAO.listar(texto, categoriaSeleccionadaId, filtroTab, TAMANO_PAGINA, offset);

            badgeTotal.setText(totalFil + (totalFil == 1 ? " producto" : " productos"));
            tabla.clearRows();

            for (int i = 0; i < pagina.size(); i++) {
                final Producto p = pagina.get(i);
                String estadoCalc = p.getEstado() != null && !p.getEstado().isEmpty()
                        ? p.getEstado() : calcularEstadoProducto(p);
                String textoStock = p.getStockActual() + (p.getStockActual() == 1 ? " unidad" : " unidades");
                String textoMin = p.getStockMinimo() + (p.getStockMinimo() == 1 ? " unidad" : " unidades");

                Component stockComp;
                if ("Agotado".equalsIgnoreCase(estadoCalc)) {
                    stockComp = Ui.badge(textoStock, Theme.RED_BG, Theme.RED);
                } else if ("Stock bajo".equalsIgnoreCase(estadoCalc)) {
                    stockComp = Ui.badge(textoStock, Theme.AMBER_BG, Theme.AMBER);
                } else {
                    stockComp = Ui.badge(textoStock, Theme.GREEN_BG, Theme.PRIMARY);
                }

                JButton btnReponer = Ui.link("Reponer →");
                btnReponer.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                btnReponer.addActionListener(e -> reponerProducto(p));

                tabla.addRow(
                        Ui.twoLine(p.getNombre(), p.getCodigo() != null ? p.getCodigo() : ""),
                        p.getCategoria() != null ? p.getCategoria() : "",
                        stockComp,
                        textoMin,
                        Ui.estado(estadoCalc),
                        btnReponer
                );
            }

            if (totalFil == 0) {
                lblInfoPaginacion.setText("Mostrando 0 productos");
            } else {
                int desde = offset + 1;
                int hasta = offset + pagina.size();
                lblInfoPaginacion.setText("Mostrando " + desde + "-" + hasta + " de " + totalFil + " productos");
            }

            actualizarBotonesPaginacion();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error al cargar productos", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String calcularEstadoProducto(Producto p) {
        if (p.estaAgotado() || p.getStockActual() <= 0) {
            return "Agotado";
        }
        if (p.getStockActual() <= p.getStockMinimo()) {
            return "Stock bajo";
        }
        return "Disponible";
    }

    private void reponerProducto(Producto p) {
        String input = JOptionPane.showInputDialog(
                this,
                "Cantidad a agregar para " + p.getNombre() + ":",
                "Reponer stock",
                JOptionPane.PLAIN_MESSAGE
        );
        if (input == null) return;
        try {
            int cant = Integer.parseInt(input.trim());
            if (cant <= 0) throw new NumberFormatException();
            p.setStockActual(p.getStockActual() + cant);
            productoDAO.actualizar(p);
            refrescarTodo();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresa una cantidad válida mayor que 0.", "Aviso", JOptionPane.WARNING_MESSAGE);
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void abrirModalProducto(Producto existente) {
        List<Categoria> cats;
        try {
            cats = productoDAO.listarCategorias();
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (cats.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay categorías registradas.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JTextField txtNombre = new JTextField(existente != null && existente.getNombre() != null ? existente.getNombre() : "", 20);
        JComboBox<Categoria> cmbCat = new JComboBox<>(cats.toArray(new Categoria[0]));
        if (existente != null) {
            for (int i = 0; i < cats.size(); i++) {
                if (cats.get(i).getId() == existente.getCategoriaId()) {
                    cmbCat.setSelectedIndex(i);
                    break;
                }
            }
        }
        JSpinner spStock = new JSpinner(new SpinnerNumberModel(existente != null ? existente.getStockActual() : 10, 0, 9999, 1));
        JSpinner spMin = new JSpinner(new SpinnerNumberModel(existente != null ? existente.getStockMinimo() : 5, 0, 9999, 1));
        JTextField txtCosto = new JTextField(
                existente != null && existente.getPrecioCosto() != null ? existente.getPrecioCosto().toPlainString() : "0.00", 12);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Nombre *:"));
        panel.add(txtNombre);
        panel.add(new JLabel("Categoría *:"));
        panel.add(cmbCat);
        panel.add(new JLabel("Stock actual:"));
        panel.add(spStock);
        panel.add(new JLabel("Stock mínimo:"));
        panel.add(spMin);
        panel.add(new JLabel("Precio costo:"));
        panel.add(txtCosto);

        int res = JOptionPane.showConfirmDialog(
                this, panel, existente == null ? "Nuevo producto" : "Editar producto",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (res == JOptionPane.OK_OPTION) {
            String nombre = txtNombre.getText().trim();
            if (nombre.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Ingresa el nombre del producto.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }
            BigDecimal costoVal;
            try {
                costoVal = new BigDecimal(txtCosto.getText().trim().replace(",", ""));
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Ingresa un costo válido.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                Categoria catSel = (Categoria) cmbCat.getSelectedItem();
                Producto prod = existente != null ? existente : new Producto();
                prod.setNombre(nombre);
                prod.setCategoriaId(catSel != null ? catSel.getId() : 0);
                prod.setStockActual((Integer) spStock.getValue());
                prod.setStockMinimo((Integer) spMin.getValue());
                prod.setPrecioCosto(costoVal);

                if (existente == null) {
                    productoDAO.insertar(prod);
                } else {
                    productoDAO.actualizar(prod);
                }
                refrescarTodo();
            } catch (DaoException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void exportarCsv() {
        try {
            String texto = buscador.getText() == null ? "" : buscador.getText().trim();
            List<Producto> lista = productoDAO.listar(texto, categoriaSeleccionadaId, filtroTab, 1000, 0);

            StringBuilder sb = new StringBuilder("Codigo,Nombre,Categoria,StockActual,StockMinimo,Estado\n");
            for (Producto p : lista) {
                String est = p.getEstado() != null && !p.getEstado().isEmpty()
                        ? p.getEstado() : calcularEstadoProducto(p);
                sb.append(p.getCodigo() != null ? p.getCodigo() : "").append(",")
                  .append("\"").append(p.getNombre().replace("\"", "")).append("\",")
                  .append(p.getCategoria() != null ? p.getCategoria() : "").append(",")
                  .append(p.getStockActual()).append(",")
                  .append(p.getStockMinimo()).append(",")
                  .append(est).append("\n");
            }
            JTextArea area = new JTextArea(sb.toString(), 12, 55);
            area.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Exportar inventario (CSV)", JOptionPane.PLAIN_MESSAGE);
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarBotonesPaginacion() {
        Component eastComp = ((BorderLayout) panelPaginacion.getLayout()).getLayoutComponent(BorderLayout.EAST);
        JPanel btns = (eastComp instanceof JPanel)
                ? (JPanel) eastComp
                : Ui.transparent(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btns.removeAll();

        JButton btnPrev = new Ui.RoundedButton("<", Theme.MUTED, Color.WHITE, Theme.BG, Theme.BORDER);
        btnPrev.setFont(Theme.font(Font.PLAIN, 11));
        btnPrev.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnPrev.setPreferredSize(new Dimension(30, 28));
        btnPrev.setEnabled(paginaActual > 1);
        btnPrev.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnPrev.addActionListener(e -> {
            if (paginaActual > 1) {
                paginaActual--;
                cargarTabla();
            }
        });
        btns.add(btnPrev);

        for (int p = 1; p <= totalPaginas; p++) {
            final int numPagina = p;
            boolean sel = (numPagina == paginaActual);
            JButton btnNum = new Ui.RoundedButton(
                    String.valueOf(numPagina),
                    sel ? Theme.PRIMARY_DARK : Theme.MUTED,
                    sel ? Theme.HIGHLIGHT : Color.WHITE,
                    Theme.BG,
                    Theme.BORDER
            );
            btnNum.setFont(Theme.font(sel ? Font.BOLD : Font.PLAIN, 11));
            btnNum.setBorder(new EmptyBorder(0, 0, 0, 0));
            btnNum.setPreferredSize(new Dimension(30, 28));
            btnNum.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnNum.addActionListener(e -> {
                paginaActual = numPagina;
                cargarTabla();
            });
            btns.add(btnNum);
        }

        JButton btnNext = new Ui.RoundedButton(">", Theme.MUTED, Color.WHITE, Theme.BG, Theme.BORDER);
        btnNext.setFont(Theme.font(Font.PLAIN, 11));
        btnNext.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnNext.setPreferredSize(new Dimension(30, 28));
        btnNext.setEnabled(paginaActual < totalPaginas);
        btnNext.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnNext.addActionListener(e -> {
            if (paginaActual < totalPaginas) {
                paginaActual++;
                cargarTabla();
            }
        });
        btns.add(btnNext);

        panelPaginacion.add(btns, BorderLayout.EAST);
        btns.revalidate();
        btns.repaint();
        panelPaginacion.revalidate();
        panelPaginacion.repaint();
    }

    private JLabel extraerValorMiniStat(Container card) {
        JLabel mejor = null;
        for (int i = 0; i < card.getComponentCount(); i++) {
            Component comp = card.getComponent(i);
            if (comp instanceof JLabel) {
                JLabel lbl = (JLabel) comp;
                if (mejor == null || fontSize(lbl) > fontSize(mejor)) {
                    mejor = lbl;
                }
            } else if (comp instanceof Container) {
                JLabel candidato = extraerValorMiniStat((Container) comp);
                if (candidato != null && (mejor == null || fontSize(candidato) > fontSize(mejor))) {
                    mejor = candidato;
                }
            }
        }
        return mejor != null ? mejor : new JLabel("0");
    }

    private float fontSize(JLabel lbl) {
        return lbl.getFont() != null ? lbl.getFont().getSize2D() : 0f;
    }
}