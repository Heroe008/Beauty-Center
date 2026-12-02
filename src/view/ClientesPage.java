package view;

import dao.ClienteDAO;
import dao.DaoException;
import modelo.Cliente;
import modelo.ClienteStats;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

public class ClientesPage extends Page {

    private static final int TAMANO_PAGINA = 6;

    private final ClienteDAO clienteDAO = new ClienteDAO();

    private final JLabel lblTotalClientes;
    private final JLabel lblActivos;
    private final JLabel lblNuevosMes;
    private final JLabel lblInactivos;

    private final Ui.Badge badgeTotal;
    private final Ui.SearchField buscador;
    private final JButton btnFiltrar;
    private final Ui.DataTable tabla;
    private final JLabel lblInfoPaginacion;
    private final JPanel panelPaginacion;

    private String filtroEstado = "Todos";
    private int paginaActual = 1;
    private int totalPaginas = 1;

    public ClientesPage() {
        super("Clientes", false);

        JButton exportar = Ui.outline("Exportar");
        exportar.addActionListener(e -> exportarCsv());

        JButton nuevo = Ui.primary("+ Nuevo cliente");
        nuevo.addActionListener(e -> abrirModalCliente(null));

        put(Ui.pageHeader("Clientes", "users", Ui.row(10, exportar, nuevo)));

        JPanel stats = Ui.transparent(new GridLayout(1, 4, 16, 0));
        JPanel cardTotal = Ui.miniStat("Clientes registrados", "0", "users", Theme.TEXT);
        JPanel cardActivos = Ui.miniStat("Clientes activos", "0", "user-check", Theme.PRIMARY);
        JPanel cardNuevos = Ui.miniStat("Nuevos este mes", "0", "user", new Color(0x2B, 0x6C, 0xB0));
        JPanel cardInact = Ui.miniStat("Clientes inactivos", "0", "user-minus", Theme.AMBER);

        lblTotalClientes = extraerValorMiniStat(cardTotal);
        lblActivos = extraerValorMiniStat(cardActivos);
        lblNuevosMes = extraerValorMiniStat(cardNuevos);
        lblInactivos = extraerValorMiniStat(cardInact);

        stats.add(cardTotal);
        stats.add(cardActivos);
        stats.add(cardNuevos);
        stats.add(cardInact);
        put(stats);
        gap(16);

        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 12));

        badgeTotal = Ui.badge("0 clientes", Theme.BG, Theme.MUTED);

        btnFiltrar = Ui.outline("Filtrar");
        btnFiltrar.setFont(Theme.font(Font.PLAIN, 12));
        btnFiltrar.setIcon(Icons.of("chevron", 12, Theme.MUTED));
        btnFiltrar.setHorizontalTextPosition(SwingConstants.LEFT);
        btnFiltrar.addActionListener(e -> abrirMenuFiltroEstado());

        buscador = new Ui.SearchField("Buscar cliente, teléfono o código...", 230);
        buscador.onChange(() -> {
            paginaActual = 1;
            cargarTabla();
        });

        c.add(Ui.cardHeader(
                Ui.row(10, Ui.label("Lista de clientes", Font.BOLD, 15, Theme.TEXT), badgeTotal),
                Ui.row(10, buscador, btnFiltrar)
        ), BorderLayout.NORTH);

        tabla = new Ui.DataTable(
                new String[]{"CLIENTE", "TELÉFONO", "CORREO", "VISITAS", "ESTADO", "ACCIONES"},
                new double[]{1.8, 1.2, 1.8, 0.9, 1.0, 1.2}
        );
        c.add(tabla, BorderLayout.CENTER);

        panelPaginacion = Ui.pager("Mostrando clientes", "<", "1", ">");
        lblInfoPaginacion = (JLabel) panelPaginacion.getComponent(0);
        c.add(panelPaginacion, BorderLayout.SOUTH);

        put(c);
        refrescarTodo();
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

    private static JButton botonCircularAccion(String iconName, String tooltip) {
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

    private static JPanel filaAccionesCentrada(JButton... botones) {
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        fila.setOpaque(false);
        for (JButton b : botones) {
            fila.add(b);
        }
        return fila;
    }

    private void abrirMenuFiltroEstado() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        String[] estados = {"Todos", "Activos", "Inactivos"};
        for (final String est : estados) {
            JMenuItem item = new JMenuItem(est);
            item.setFont(Theme.font(Font.PLAIN, 12));
            item.setBackground(Color.WHITE);
            item.addActionListener(ev -> {
                filtroEstado = est;
                btnFiltrar.setText("Todos".equals(est) ? "Filtrar" : est);
                paginaActual = 1;
                cargarTabla();
            });
            menu.add(item);
        }
        menu.show(btnFiltrar, 0, btnFiltrar.getHeight() + 4);
    }

    public void refrescarTodo() {
        try {
            ClienteStats st = clienteDAO.estadisticas();
            lblTotalClientes.setText(String.valueOf(st.getRegistrados()));
            lblActivos.setText(String.valueOf(st.getActivos()));
            lblNuevosMes.setText(String.valueOf(st.getNuevosEsteMes()));
            lblInactivos.setText(String.valueOf(st.getInactivos()));

            cargarTabla();
        } catch (DaoException e) {
            DialogoApp.error(this, "Error al cargar clientes", e.getMessage());
        }
    }

    private void cargarTabla() {
        try {
            String q = buscador.getText() == null ? "" : buscador.getText().trim();
            List<Cliente> filtrados = clienteDAO.listar(filtroEstado, q);

            int totalFil = filtrados.size();
            totalPaginas = Math.max(1, (int) Math.ceil((double) totalFil / TAMANO_PAGINA));
            if (paginaActual > totalPaginas) {
                paginaActual = totalPaginas;
            }

            int offset = (paginaActual - 1) * TAMANO_PAGINA;
            int fin = Math.min(totalFil, offset + TAMANO_PAGINA);

            badgeTotal.setText(totalFil + (totalFil == 1 ? " cliente" : " clientes"));
            tabla.clearRows();

            for (int i = offset; i < fin; i++) {
                final Cliente cl = filtrados.get(i);
                String estado = cl.getEstado() != null ? cl.getEstado() : "Activo";

                JButton ver = botonCircularAccion("eye", "Ver");
                JButton edit = botonCircularAccion("edit", "Editar");
                JButton del = botonCircularAccion("trash", "Eliminar");

                ver.addActionListener(e -> mostrarDetalleCliente(cl));
                edit.addActionListener(e -> abrirModalCliente(cl));
                del.addActionListener(e -> eliminarCliente(cl));

                String subCliente = (cl.getCodigo() != null && !cl.getCodigo().isBlank())
                        ? cl.getCodigo() : "";

                tabla.addRow(
                        subCliente.isEmpty()
                                ? Ui.label(cl.getNombre(), Font.BOLD, 12, Theme.TEXT)
                                : Ui.twoLine(cl.getNombre(), subCliente),
                        cl.getTelefono() != null ? cl.getTelefono() : "",
                        cl.getEmail() != null ? cl.getEmail() : "",
                        String.valueOf(cl.getVisitas()),
                        Ui.estado(estado),
                        filaAccionesCentrada(ver, edit, del)
                );
            }

            if (totalFil == 0) {
                lblInfoPaginacion.setText("Mostrando 0 clientes");
            } else {
                lblInfoPaginacion.setText("Mostrando " + (offset + 1) + "-" + fin + " de " + totalFil + " clientes");
            }

            actualizarBotonesPaginacion();
        } catch (DaoException e) {
            DialogoApp.error(this, "Error al cargar clientes", e.getMessage());
        }
    }

    private void mostrarDetalleCliente(Cliente cl) {
        DialogoApp.info(
                this,
                "Detalle del cliente",
                "Código: " + (cl.getCodigo() != null ? cl.getCodigo() : "-") + "\n"
                        + "Nombre: " + cl.getNombre() + "\n"
                        + "Teléfono: " + (cl.getTelefono() != null ? cl.getTelefono() : "-") + "\n"
                        + "Correo: " + (cl.getEmail() != null ? cl.getEmail() : "-") + "\n"
                        + "Visitas: " + cl.getVisitas() + "\n"
                        + "Estado: " + (cl.getEstado() != null ? cl.getEstado() : "Activo") + "\n"
                        + "Notas: " + (cl.getNotas() != null && !cl.getNotas().isBlank() ? cl.getNotas() : "Sin notas")
        );
    }

    private void abrirModalCliente(Cliente existente) {
        JTextField txtNombre = new JTextField(existente != null && existente.getNombre() != null ? existente.getNombre() : "", 20);
        JTextField txtTel = new JTextField(existente != null && existente.getTelefono() != null ? existente.getTelefono() : "", 16);
        JTextField txtEmail = new JTextField(existente != null && existente.getEmail() != null ? existente.getEmail() : "", 20);
        JTextField txtNotas = new JTextField(existente != null && existente.getNotas() != null ? existente.getNotas() : "", 22);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.setOpaque(false);
        panel.add(Ui.label("Nombre *:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtNombre);
        panel.add(Ui.label("Teléfono:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtTel);
        panel.add(Ui.label("Correo:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtEmail);
        panel.add(Ui.label("Notas:", Font.BOLD, 12, Theme.TEXT));
        panel.add(txtNotas);

        boolean esNuevo = (existente == null);
        boolean ok = DialogoApp.formulario(
                this,
                esNuevo ? "Nuevo cliente" : "Editar cliente",
                esNuevo ? "Registra un nuevo cliente en el sistema" : "Modifica la información del cliente",
                panel,
                esNuevo ? "Guardar cliente" : "Guardar cambios"
        );

        if (ok) {
            String nombre = txtNombre.getText().trim();
            if (nombre.isEmpty()) {
                DialogoApp.aviso(this, "Aviso", "Ingresa el nombre del cliente.");
                return;
            }
            String tel = txtTel.getText().trim();
            String email = txtEmail.getText().trim();
            String notas = txtNotas.getText().trim();

            ejecutarConCarga(esNuevo ? "Guardando cliente..." : "Actualizando cliente...", () -> {
                try {
                    Cliente cli = existente != null ? existente : new Cliente();
                    cli.setNombre(nombre);
                    cli.setTelefono(tel);
                    cli.setEmail(email);
                    cli.setNotas(notas);

                    if (esNuevo) {
                        clienteDAO.insertar(cli);
                        refrescarTodo();
                        DialogoApp.info(this, "Cliente creado", "El cliente se registró correctamente.");
                    } else {
                        clienteDAO.actualizar(cli);
                        refrescarTodo();
                        DialogoApp.info(this, "Cliente actualizado", "Los datos se actualizaron correctamente.");
                    }
                } catch (DaoException ex) {
                    DialogoApp.error(this, "Error", ex.getMessage());
                }
            });
        }
    }

    private void eliminarCliente(Cliente cl) {
        boolean conf = DialogoApp.confirmar(
                this,
                "Confirmar eliminación",
                "¿Eliminar al cliente " + cl.getNombre() + "?",
                "Eliminar",
                true
        );
        if (conf) {
            ejecutarConCarga("Eliminando cliente...", () -> {
                try {
                    clienteDAO.eliminar(cl.getId());
                    refrescarTodo();
                    DialogoApp.info(this, "Cliente eliminado", "El cliente se eliminó correctamente.");
                } catch (DaoException ex) {
                    DialogoApp.error(this, "No se pudo eliminar", ex.getMessage());
                }
            });
        }
    }

    private void exportarCsv() {
        try {
            String q = buscador.getText() == null ? "" : buscador.getText().trim();
            List<Cliente> lista = clienteDAO.listar(filtroEstado, q);
            StringBuilder sb = new StringBuilder("Codigo,Nombre,Telefono,Email,Visitas,Estado\n");
            for (Cliente cl : lista) {
                sb.append(cl.getCodigo() != null ? cl.getCodigo() : "").append(",")
                  .append("\"").append(cl.getNombre().replace("\"", "")).append("\",")
                  .append(cl.getTelefono() != null ? cl.getTelefono() : "").append(",")
                  .append(cl.getEmail() != null ? cl.getEmail() : "").append(",")
                  .append(cl.getVisitas()).append(",")
                  .append(cl.getEstado() != null ? cl.getEstado() : "Activo").append("\n");
            }
            JTextArea area = new JTextArea(sb.toString(), 10, 50);
            area.setEditable(false);
            area.setFont(Theme.font(Font.PLAIN, 12));
            area.setForeground(Theme.TEXT);
            JScrollPane sp = new JScrollPane(area);
            sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
            DialogoApp.formulario(this, "Exportar clientes (CSV)", "Copia o revisa los registros exportados",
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