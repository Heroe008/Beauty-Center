package view;

import dao.DaoException;
import dao.MovimientoStockDAO;
import dao.ProductoDAO;
import modelo.Categoria;
import modelo.MovimientoStock;
import modelo.Producto;
import modelo.ProductoStats;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class InventarioPage extends Page {

    private static final int TAMANO_PAGINA = 6;

    private final ProductoDAO productoDAO = new ProductoDAO();
    private final MovimientoStockDAO movimientoStockDAO = new MovimientoStockDAO();

    private final Ui.DataTable tabla;
    private final Ui.SearchField buscador;
    private final Ui.Badge badgeTotal;
    private final JLabel lblInfoPaginacion;
    private final JLabel lblRegistrados;
    private final JLabel lblCategoriasSub;
    private final JLabel lblDisponibles;
    private final JLabel lblStockBajo;
    private final JLabel lblAgotados;
    private final JToggleButton tabTodos;
    private final JToggleButton tabStockBajo;
    private final JToggleButton tabAgotados;
    private final JButton btnCategoria;
    private final JPanel panelPaginacion;

    private String filtroEstado = "Todos";
    private Integer categoriaSeleccionadaId = null;
    private int paginaActual = 1;
    private int totalPaginas = 1;

    public InventarioPage() {
        super("Inventario", false);

        JButton nuevo = Ui.primary("+ Nuevo producto");
        nuevo.addActionListener(e -> abrirModalNuevoProducto());
        put(Ui.pageHeader("Inventario", "box", Ui.row(10, Ui.outline("Exportar"), nuevo)));

        JPanel stats = Ui.transparent(new GridLayout(1, 4, 16, 0));
        RoundedPanel cardReg = Ui.statCard("Productos registrados", "0",
                "En 0 categorías", Theme.MUTED, null, false, 24);
        RoundedPanel cardDisp = Ui.statCard("Stock disponible", "0 productos",
                "Por encima del mínimo", Theme.PRIMARY, null, false, 22);
        RoundedPanel cardBajo = Ui.statCard("Stock bajo", "0 productos",
                "Necesitan reposición", Theme.AMBER, null, false, 22);
        RoundedPanel cardAgot = Ui.statCard("Productos agotados", "0 productos",
                "Sin unidades disponibles", Theme.RED, null, false, 22);

        lblRegistrados = extraerValorStatCard(cardReg);
        lblCategoriasSub = extraerSubtituloStatCard(cardReg);
        lblDisponibles = extraerValorStatCard(cardDisp);
        lblStockBajo = extraerValorStatCard(cardBajo);
        lblAgotados = extraerValorStatCard(cardAgot);

        stats.add(cardReg);
        stats.add(cardDisp);
        stats.add(cardBajo);
        stats.add(cardAgot);
        put(stats);
        gap(16);

        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 12));

        btnCategoria = Ui.outline("Todas las categorías");
        btnCategoria.setFont(Theme.font(Font.PLAIN, 12));
        btnCategoria.setIcon(Icons.of("chevron", 12, Theme.MUTED));
        btnCategoria.setHorizontalTextPosition(SwingConstants.LEFT);
        btnCategoria.addActionListener(e -> abrirMenuCategorias());

        buscador = new Ui.SearchField("Buscar producto o código...", 240);
        buscador.onChange(() -> {
            paginaActual = 1;
            cargarTabla();
        });

        badgeTotal = Ui.badge("0 productos", Theme.BG, Theme.MUTED);

        JPanel tabsPanel = Ui.tabs("Todos (0)", "Stock bajo (0)", "Agotados (0)");
        tabTodos = (JToggleButton) tabsPanel.getComponent(0);
        tabStockBajo = (JToggleButton) tabsPanel.getComponent(1);
        tabAgotados = (JToggleButton) tabsPanel.getComponent(2);

        tabTodos.addActionListener(e -> seleccionarEstado("Todos"));
        tabStockBajo.addActionListener(e -> seleccionarEstado("Stock bajo"));
        tabAgotados.addActionListener(e -> seleccionarEstado("Agotado"));

        JPanel north = Ui.transparent(new GridLayout(2, 1, 0, 10));
        north.add(Ui.cardHeader(
                Ui.row(10, Ui.label("Todos los productos", Font.BOLD, 15, Theme.TEXT), badgeTotal),
                Ui.row(10, buscador, btnCategoria)));
        north.add(tabsPanel);
        c.add(north, BorderLayout.NORTH);

        tabla = new Ui.DataTable(
                new String[]{"PRODUCTO", "CATEGORÍA", "STOCK ACTUAL", "STOCK MÍNIMO", "ESTADO", "ACCIÓN"},
                new double[]{2.2, 1.6, 1.2, 1.2, 1.2, 1.0});
        c.add(tabla, BorderLayout.CENTER);

        panelPaginacion = Ui.pager("Mostrando productos", "<", "1", ">");
        lblInfoPaginacion = (JLabel) panelPaginacion.getComponent(0);
        c.add(panelPaginacion, BorderLayout.SOUTH);
        put(c);

        refrescarTodo();
    }

    private void abrirMenuCategorias() {
        try {
            JPopupMenu menu = new JPopupMenu();
            menu.setBackground(Color.WHITE);
            menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

            JMenuItem itemTodas = new JMenuItem("Todas las categorías");
            itemTodas.setFont(Theme.font(Font.PLAIN, 12));
            itemTodas.addActionListener(ev -> {
                categoriaSeleccionadaId = null;
                btnCategoria.setText("Todas las categorías");
                paginaActual = 1;
                cargarTabla();
            });
            menu.add(itemTodas);

            for (Categoria cat : productoDAO.listarCategorias()) {
                JMenuItem item = new JMenuItem(cat.getNombre());
                item.setFont(Theme.font(Font.PLAIN, 12));
                item.addActionListener(ev -> {
                    categoriaSeleccionadaId = cat.getId();
                    btnCategoria.setText(cat.getNombre());
                    paginaActual = 1;
                    cargarTabla();
                });
                menu.add(item);
            }

            menu.show(btnCategoria, 0, btnCategoria.getHeight() + 4);
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error al cargar categorías", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void seleccionarEstado(String estado) {
        filtroEstado = estado;
        if ("Stock bajo".equals(estado)) {
            tabStockBajo.setSelected(true);
        } else if ("Agotado".equals(estado)) {
            tabAgotados.setSelected(true);
        } else {
            tabTodos.setSelected(true);
        }
        paginaActual = 1;
        cargarTabla();
    }

    public void refrescarTodo() {
        try {
            ProductoStats st = productoDAO.estadisticas();
            lblRegistrados.setText(String.valueOf(st.getRegistrados()));
            lblCategoriasSub.setText("En " + st.getCategorias() + " categorías");
            lblDisponibles.setText(st.getDisponibles() + " productos");
            lblStockBajo.setText(st.getStockBajo() + " productos");
            lblAgotados.setText(st.getAgotados() + " productos");

            badgeTotal.setText(st.getRegistrados() + " productos");
            tabTodos.setText("Todos (" + st.getRegistrados() + ")");
            tabStockBajo.setText("Stock bajo (" + st.getStockBajo() + ")");
            tabAgotados.setText("Agotados (" + st.getAgotados() + ")");

            cargarTabla();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarTabla() {
        try {
            String texto = buscador.getText();
            int totalFiltrados = productoDAO.contar(texto, categoriaSeleccionadaId, filtroEstado);
            totalPaginas = Math.max(1, (int) Math.ceil((double) totalFiltrados / TAMANO_PAGINA));
            if (paginaActual > totalPaginas) {
                paginaActual = totalPaginas;
            }
            int offset = (paginaActual - 1) * TAMANO_PAGINA;

            List<Producto> productos = productoDAO.listar(texto, categoriaSeleccionadaId, filtroEstado, TAMANO_PAGINA, offset);
            tabla.clearRows();

            for (Producto p : productos) {
                String estado = p.getEstado() != null ? p.getEstado() : "Disponible";
                Color col = "Agotado".equalsIgnoreCase(estado) ? Theme.RED
                        : "Stock bajo".equalsIgnoreCase(estado) ? Theme.AMBER : Theme.PRIMARY;
                boolean necesitaReposicion = !"Disponible".equalsIgnoreCase(estado);

                JButton accion = Ui.action(necesitaReposicion ? "Reponer →" : "Ver detalle →", null);
                if (necesitaReposicion) {
                    accion.addActionListener(e -> abrirModalReponer(p));
                } else {
                    accion.addActionListener(e -> mostrarDetalleProducto(p));
                }

                tabla.addRow(
                        Ui.twoLine(p.getNombre(), p.getCodigo()),
                        p.getCategoria(),
                        Ui.label(p.getStockActual() + " unidades", Font.BOLD, 12, col),
                        p.getStockMinimo() + " unidades",
                        Ui.estado(estado),
                        accion
                );
            }

            if (totalFiltrados == 0) {
                lblInfoPaginacion.setText("Mostrando 0 productos");
            } else {
                int desde = offset + 1;
                int hasta = offset + productos.size();
                lblInfoPaginacion.setText("Mostrando " + desde + "-" + hasta + " de " + totalFiltrados + " productos");
            }

            actualizarBotonesPaginacion();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error al cargar inventario", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarBotonesPaginacion() {
        int totalComp = panelPaginacion.getComponentCount();
        for (int i = 1; i < totalComp; i++) {
            Component comp = panelPaginacion.getComponent(i);
            if (comp instanceof JButton btn) {
                String txt = btn.getText();
                if ("<".equals(txt)) {
                    btn.setEnabled(paginaActual > 1);
                    for (var al : btn.getActionListeners()) btn.removeActionListener(al);
                    btn.addActionListener(e -> {
                        if (paginaActual > 1) {
                            paginaActual--;
                            cargarTabla();
                        }
                    });
                } else if (">".equals(txt)) {
                    btn.setEnabled(paginaActual < totalPaginas);
                    for (var al : btn.getActionListeners()) btn.removeActionListener(al);
                    btn.addActionListener(e -> {
                        if (paginaActual < totalPaginas) {
                            paginaActual++;
                            cargarTabla();
                        }
                    });
                }
            }
        }
    }

    private void abrirModalReponer(Producto p) {
        JSpinner spCantidad = new JSpinner(new SpinnerNumberModel(Math.max(1, p.getStockMinimo() - p.getStockActual()), 1, 9999, 1));
        JTextField txtNota = new JTextField(20);
        txtNota.setText("Reposición");

        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.add(new JLabel("Producto: " + p.descripcion()));
        panel.add(new JLabel("Stock actual: " + p.getStockActual() + " | Mínimo: " + p.getStockMinimo()));
        panel.add(new JLabel("Cantidad a reponer:"));
        panel.add(spCantidad);
        panel.add(new JLabel("Nota:"));
        panel.add(txtNota);

        int res = JOptionPane.showConfirmDialog(
                this, panel, "Reponer stock", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (res == JOptionPane.OK_OPTION) {
            try {
                int cant = (Integer) spCantidad.getValue();
                movimientoStockDAO.reponer(p.getId(), cant, txtNota.getText().trim());
                refrescarTodo();
                JOptionPane.showMessageDialog(this, "Stock repuesto correctamente.");
            } catch (DaoException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error al reponer", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void mostrarDetalleProducto(Producto p) {
        StringBuilder sb = new StringBuilder();
        sb.append("Código: ").append(p.getCodigo()).append("\n");
        sb.append("Nombre: ").append(p.getNombre()).append("\n");
        sb.append("Categoría: ").append(p.getCategoria()).append("\n");
        sb.append("Stock actual: ").append(p.getStockActual()).append(" unidades\n");
        sb.append("Stock mínimo: ").append(p.getStockMinimo()).append(" unidades\n");
        sb.append("Precio costo: ").append(p.getPrecioCosto() != null ? p.getPrecioCosto() : BigDecimal.ZERO).append("\n");
        sb.append("Estado: ").append(p.getEstado()).append("\n\n");
        sb.append("Últimos movimientos:\n");

        try {
            List<MovimientoStock> hist = movimientoStockDAO.historial(p.getId(), 5);
            if (hist.isEmpty()) {
                sb.append("  Sin movimientos registrados.");
            } else {
                for (MovimientoStock m : hist) {
                    sb.append("  • ").append(m.getTipo()).append(" de ").append(m.getCantidad())
                            .append(" (").append(m.getNota() != null ? m.getNota() : "Sin nota").append(")\n");
                }
            }
        } catch (DaoException ignored) {
            sb.append("  No se pudo cargar el historial.");
        }

        JOptionPane.showMessageDialog(this, sb.toString(), "Detalle del producto", JOptionPane.INFORMATION_MESSAGE);
    }

    private void abrirModalNuevoProducto() {
        try {
            List<Categoria> categorias = productoDAO.listarCategorias();
            if (categorias.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No hay categorías registradas.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }

            JTextField txtNombre = new JTextField(22);
            JComboBox<Categoria> cmbCat = new JComboBox<>(categorias.toArray(new Categoria[0]));
            JSpinner spStock = new JSpinner(new SpinnerNumberModel(0, 0, 99999, 1));
            JSpinner spMinimo = new JSpinner(new SpinnerNumberModel(5, 0, 99999, 1));
            JTextField txtCosto = new JTextField("0.00", 12);

            JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
            panel.add(new JLabel("Nombre del producto *:"));
            panel.add(txtNombre);
            panel.add(new JLabel("Categoría *:"));
            panel.add(cmbCat);
            panel.add(new JLabel("Stock inicial:"));
            panel.add(spStock);
            panel.add(new JLabel("Stock mínimo:"));
            panel.add(spMinimo);
            panel.add(new JLabel("Precio costo:"));
            panel.add(txtCosto);

            int res = JOptionPane.showConfirmDialog(
                    this, panel, "Nuevo producto", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

            if (res == JOptionPane.OK_OPTION) {
                Categoria catSel = (Categoria) cmbCat.getSelectedItem();
                BigDecimal costo = new BigDecimal(txtCosto.getText().trim().replace(",", "."));

                Producto nuevo = new Producto();
                nuevo.setNombre(txtNombre.getText().trim());
                nuevo.setCategoriaId(catSel != null ? catSel.getId() : 0);
                nuevo.setStockActual((Integer) spStock.getValue());
                nuevo.setStockMinimo((Integer) spMinimo.getValue());
                nuevo.setPrecioCosto(costo);

                productoDAO.insertar(nuevo);
                refrescarTodo();
                JOptionPane.showMessageDialog(this, "Producto registrado correctamente.");
            }
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "El precio costo no tiene un formato numérico válido.", "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (DaoException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JLabel extraerValorStatCard(Container card) {
        for (Component comp : card.getComponents()) {
            if (comp instanceof JPanel panel && panel.getLayout() instanceof GridLayout) {
                for (Component child : panel.getComponents()) {
                    if (child instanceof JLabel lbl) {
                        return lbl;
                    }
                }
            }
        }
        return new JLabel("0");
    }

    private JLabel extraerSubtituloStatCard(Container card) {
        for (Component comp : card.getComponents()) {
            if (comp instanceof JPanel panel && panel.getLayout() instanceof GridLayout) {
                JLabel ultimo = null;
                for (Component child : panel.getComponents()) {
                    if (child instanceof JLabel lbl) {
                        ultimo = lbl;
                    }
                }
                if (ultimo != null) {
                    return ultimo;
                }
            }
        }
        return new JLabel("");
    }
}