package view;

import dao.DaoException;
import dao.ProductoDAO;
import modelo.Categoria;
import modelo.Producto;
import modelo.ProductoStats;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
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
                new String[]{"PRODUCTO", "CATEGORÍA", "STOCK ACTUAL", "STOCK MÍNIMO", "ESTADO", "ACCIONES"},
                new double[]{2.1, 1.1, 1.1, 1.1, 1.0, 1.4}
        );
        c.add(tabla, BorderLayout.CENTER);

        panelPaginacion = Ui.pager("Mostrando productos", "<", "1", ">");
        lblInfoPaginacion = (JLabel) panelPaginacion.getComponent(0);
        c.add(panelPaginacion, BorderLayout.SOUTH);

        put(c);
        refrescarTodo();
    }

    private void ejecutarConCarga(String mensaje, Runnable accion) {
        Window win = SwingUtilities.getWindowAncestor(this);
        MainFrame mf = (mainFrame != null) ? mainFrame : (win instanceof MainFrame ? (MainFrame) win : null);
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

    private static JButton botonCircularAccion(String iconName, String tooltip, Color base, Color hover, Color fg) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = Math.min(getWidth(), getHeight());
                int x = (getWidth() - s) / 2;
                int y = (getHeight() - s) / 2;
                g2.setColor(getModel().isRollover() ? hover : base);
                g2.fillOval(x, y, s, s);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setIcon(Icons.of(iconName, 13, fg));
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

    private static JButton botonCircularVerde(String iconName, String tooltip) {
        return botonCircularAccion(iconName, tooltip, Theme.PRIMARY_DARK, Theme.PRIMARY, Color.WHITE);
    }

    private static JButton botonCircularAmbar(String iconName, String tooltip) {
        return botonCircularAccion(
                iconName,
                tooltip,
                new Color(0xD4, 0xB4, 0x27),
                Theme.AMBER,
                new Color(0x2B, 0x24, 0x06)
        );
    }

    private static JPanel filaAccionesCentrada(JButton... botones) {
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        fila.setOpaque(false);
        for (JButton b : botones) {
            fila.add(b);
        }
        return fila;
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
            DialogoApp.error(this, "Error de inventario", e.getMessage());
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

                JButton reponer = botonCircularAmbar("box", "Reponer stock");
                JButton edit = botonCircularVerde("edit", "Editar");
                JButton del = botonCircularVerde("trash", "Eliminar");

                reponer.addActionListener(e -> reponerProducto(p));
                edit.addActionListener(e -> abrirModalProducto(p));
                del.addActionListener(e -> eliminarProducto(p));

                tabla.addRow(
                        Ui.twoLine(p.getNombre(), p.getCodigo() != null ? p.getCodigo() : ""),
                        p.getCategoria() != null ? p.getCategoria() : "",
                        stockComp,
                        textoMin,
                        Ui.estado(estadoCalc),
                        filaAccionesCentrada(reponer, edit, del)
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
            DialogoApp.error(this, "Error al cargar productos", e.getMessage());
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
        JSpinner spCant = new JSpinner(new SpinnerNumberModel(1, 1, 9999, 1));
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.setOpaque(false);
        panel.add(Ui.label("Producto: " + p.getNombre() + " (Stock actual: " + p.getStockActual() + ")",
                Font.PLAIN, 12, Theme.MUTED));
        panel.add(Ui.label("Cantidad a agregar *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(spCant);

        boolean ok = DialogoApp.formulario(
                this,
                "Reponer stock",
                "Suma unidades al inventario disponible",
                panel,
                "Reponer"
        );
        if (!ok) {
            return;
        }
        try {
            int cant = (Integer) spCant.getValue();
            if (cant <= 0) {
                throw new NumberFormatException();
            }
            ejecutarConCarga("Reponiendo stock...", () -> {
                try {
                    p.setStockActual(p.getStockActual() + cant);
                    productoDAO.actualizar(p);
                    refrescarTodo();
                    DialogoApp.info(this, "Stock repuesto",
                            "Se agregaron " + cant + " unidades a " + p.getNombre() + ".");
                } catch (DaoException ex) {
                    DialogoApp.error(this, "Error", ex.getMessage());
                }
            });
        } catch (NumberFormatException ex) {
            DialogoApp.aviso(this, "Aviso", "Ingresa una cantidad válida mayor que 0.");
        }
    }

    private void abrirModalProducto(Producto existente) {
        List<Categoria> cats;
        try {
            cats = productoDAO.listarCategorias();
        } catch (DaoException ex) {
            DialogoApp.error(this, "Error", ex.getMessage());
            return;
        }
        if (cats.isEmpty()) {
            DialogoApp.aviso(this, "Aviso", "No hay categorías registradas.");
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
        panel.setOpaque(false);
        panel.add(Ui.label("Nombre *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtNombre);
        panel.add(Ui.label("Categoría *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(cmbCat);
        panel.add(Ui.label("Stock actual:", Font.BOLD, 12, Theme.TEXT));
        panel.add(spStock);
        panel.add(Ui.label("Stock mínimo:", Font.BOLD, 12, Theme.TEXT));
        panel.add(spMin);
        panel.add(Ui.label("Precio costo:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtCosto);

        boolean esNuevo = (existente == null);
        boolean ok = DialogoApp.formulario(
                this,
                esNuevo ? "Nuevo producto" : "Editar producto",
                esNuevo ? "Registra un producto en el inventario" : "Actualiza los datos del producto",
                panel,
                esNuevo ? "Guardar producto" : "Guardar cambios"
        );

        if (ok) {
            String nombre = txtNombre.getText().trim();
            if (nombre.isEmpty()) {
                DialogoApp.aviso(this, "Aviso", "Ingresa el nombre del producto.");
                return;
            }
            BigDecimal costoVal;
            try {
                costoVal = new BigDecimal(txtCosto.getText().trim().replace(",", ""));
            } catch (NumberFormatException ex) {
                DialogoApp.aviso(this, "Aviso", "Ingresa un costo válido.");
                return;
            }

            Categoria catSel = (Categoria) cmbCat.getSelectedItem();
            int stockVal = (Integer) spStock.getValue();
            int minVal = (Integer) spMin.getValue();

            ejecutarConCarga(esNuevo ? "Guardando producto..." : "Actualizando producto...", () -> {
                try {
                    Producto prod = existente != null ? existente : new Producto();
                    prod.setNombre(nombre);
                    prod.setCategoriaId(catSel != null ? catSel.getId() : 0);
                    prod.setStockActual(stockVal);
                    prod.setStockMinimo(minVal);
                    prod.setPrecioCosto(costoVal);

                    if (esNuevo) {
                        productoDAO.insertar(prod);
                        refrescarTodo();
                        DialogoApp.info(this, "Producto creado", "El producto se registró correctamente.");
                    } else {
                        productoDAO.actualizar(prod);
                        refrescarTodo();
                        DialogoApp.info(this, "Producto actualizado", "Los cambios se guardaron correctamente.");
                    }
                } catch (DaoException ex) {
                    DialogoApp.error(this, "Error", ex.getMessage());
                }
            });
        }
    }

    private void eliminarProducto(Producto p) {
        boolean conf = DialogoApp.confirmar(
                this,
                "Confirmar eliminación",
                "¿Eliminar el producto " + p.getNombre() + "?",
                "Eliminar",
                true
        );
        if (conf) {
            ejecutarConCarga("Eliminando producto...", () -> {
                try {
                    productoDAO.eliminar(p.getId());
                    refrescarTodo();
                    DialogoApp.info(this, "Producto eliminado", "El producto se eliminó del inventario.");
                } catch (DaoException ex) {
                    DialogoApp.error(this, "No se pudo eliminar", ex.getMessage());
                }
            });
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
            JTextArea area = new JTextArea(sb.toString(), 10, 50);
            area.setEditable(false);
            area.setFont(Theme.font(Font.PLAIN, 12));
            area.setForeground(Theme.TEXT);
            JScrollPane sp = new JScrollPane(area);
            sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
            DialogoApp.formulario(this, "Exportar inventario (CSV)", "Copia o revisa los registros exportados",
                    sp, "Cerrar");
        } catch (DaoException ex) {
            DialogoApp.error(this, "Error", ex.getMessage());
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