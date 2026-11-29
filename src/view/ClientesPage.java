package view;

import dao.ClienteDAO;
import dao.DaoException;
import modelo.Cliente;
import modelo.ClienteStats;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;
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

    private void abrirMenuFiltroEstado() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        String[] estados = {"Todos", "Activos", "Inactivos"};
        for (final String est : estados) {
            JMenuItem item = new JMenuItem(est);
            item.setFont(Theme.font(Font.PLAIN, 12));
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
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error al cargar clientes", JOptionPane.ERROR_MESSAGE);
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

                JButton ver = Ui.iconButton("eye", "Ver");
                JButton edit = Ui.iconButton("edit", "Editar");
                JButton del = Ui.iconButton("trash", "Eliminar");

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
                        Ui.row(8, ver, edit, del)
                );
            }

            if (totalFil == 0) {
                lblInfoPaginacion.setText("Mostrando 0 clientes");
            } else {
                lblInfoPaginacion.setText("Mostrando " + (offset + 1) + "-" + fin + " de " + totalFil + " clientes");
            }

            actualizarBotonesPaginacion();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error al cargar clientes", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrarDetalleCliente(Cliente cl) {
        JOptionPane.showMessageDialog(
                this,
                "Código: " + (cl.getCodigo() != null ? cl.getCodigo() : "-") + "\n"
                        + "Nombre: " + cl.getNombre() + "\n"
                        + "Teléfono: " + (cl.getTelefono() != null ? cl.getTelefono() : "-") + "\n"
                        + "Correo: " + (cl.getEmail() != null ? cl.getEmail() : "-") + "\n"
                        + "Visitas: " + cl.getVisitas() + "\n"
                        + "Estado: " + (cl.getEstado() != null ? cl.getEstado() : "Activo") + "\n"
                        + "Notas: " + (cl.getNotas() != null && !cl.getNotas().isBlank() ? cl.getNotas() : "Sin notas"),
                "Detalle del cliente",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void abrirModalCliente(Cliente existente) {
        JTextField txtNombre = new JTextField(existente != null && existente.getNombre() != null ? existente.getNombre() : "", 20);
        JTextField txtTel = new JTextField(existente != null && existente.getTelefono() != null ? existente.getTelefono() : "", 16);
        JTextField txtEmail = new JTextField(existente != null && existente.getEmail() != null ? existente.getEmail() : "", 20);
        JTextField txtNotas = new JTextField(existente != null && existente.getNotas() != null ? existente.getNotas() : "", 22);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Nombre *:"));
        panel.add(txtNombre);
        panel.add(new JLabel("Teléfono:"));
        panel.add(txtTel);
        panel.add(new JLabel("Correo:"));
        panel.add(txtEmail);
        panel.add(new JLabel("Notas:"));
        panel.add(txtNotas);

        int res = JOptionPane.showConfirmDialog(
                this, panel, existente == null ? "Nuevo cliente" : "Editar cliente",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (res == JOptionPane.OK_OPTION) {
            String nombre = txtNombre.getText().trim();
            if (nombre.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Ingresa el nombre del cliente.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                Cliente cli = existente != null ? existente : new Cliente();
                cli.setNombre(nombre);
                cli.setTelefono(txtTel.getText().trim());
                cli.setEmail(txtEmail.getText().trim());
                cli.setNotas(txtNotas.getText().trim());

                if (existente == null) {
                    clienteDAO.insertar(cli);
                } else {
                    clienteDAO.actualizar(cli);
                }
                refrescarTodo();
            } catch (DaoException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void eliminarCliente(Cliente cl) {
        int conf = JOptionPane.showConfirmDialog(
                this,
                "¿Eliminar al cliente " + cl.getNombre() + "?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (conf == JOptionPane.YES_OPTION) {
            try {
                clienteDAO.eliminar(cl.getId());
                refrescarTodo();
            } catch (DaoException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo eliminar", JOptionPane.ERROR_MESSAGE);
            }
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
            JTextArea area = new JTextArea(sb.toString(), 12, 55);
            area.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Exportar clientes (CSV)", JOptionPane.PLAIN_MESSAGE);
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