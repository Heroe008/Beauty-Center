package view;

import dao.ClienteDAO;
import dao.DaoException;
import modelo.Cliente;

import javax.swing.*;
import java.awt.*;
import java.sql.Date;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ClientesPage extends Page {

    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final Ui.DataTable tabla;
    private final Ui.SearchField buscador;
    private final Ui.Badge badgeTotal;
    private final JLabel lblInfoPaginacion;
    private final JLabel lblTotalValor;
    private final JLabel lblActivosValor;
    private final JLabel lblNuevosValor;
    private final JLabel lblInactivosValor;
    private final JToggleButton tabTodos;
    private final JToggleButton tabActivos;
    private final JToggleButton tabInactivos;
    private final JButton btnFiltro;

    private String filtroActual = "Todos";

    public ClientesPage() {
        super("Clientes", false);

        JButton nuevo = Ui.primary("+ Nuevo cliente");
        nuevo.addActionListener(e -> abrirModalNuevoCliente());
        put(Ui.pageHeader("Clientes", "users", Ui.row(10, Ui.outline("Exportar"), nuevo)));

        JPanel stats = Ui.transparent(new GridLayout(1, 4, 16, 0));
        RoundedPanel cardTotal = Ui.statCard("Clientes registrados", "0",
                "Tu base de clientes", Theme.MUTED, null, false, 24);
        RoundedPanel cardActivos = Ui.statCard("Clientes activos", "0 clientes",
                "Con visitas en los últimos 90 días", Theme.PRIMARY, null, false, 22);
        RoundedPanel cardNuevos = Ui.statCard("Nuevos este mes", "0 clientes",
                "Registrados en el mes actual", Theme.AMBER, null, false, 22);
        RoundedPanel cardInactivos = Ui.statCard("Clientes inactivos", "0 clientes",
                "Sin visitas en más de 90 días", Theme.RED, null, false, 22);

        lblTotalValor = extraerValorStatCard(cardTotal);
        lblActivosValor = extraerValorStatCard(cardActivos);
        lblNuevosValor = extraerValorStatCard(cardNuevos);
        lblInactivosValor = extraerValorStatCard(cardInactivos);

        stats.add(cardTotal);
        stats.add(cardActivos);
        stats.add(cardNuevos);
        stats.add(cardInactivos);
        put(stats);
        gap(16);

        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 12));

        btnFiltro = Ui.outline("Todos");
        btnFiltro.setFont(Theme.font(Font.PLAIN, 12));
        btnFiltro.setIcon(Icons.of("chevron", 12, Theme.MUTED));
        btnFiltro.setHorizontalTextPosition(SwingConstants.LEFT);

        JPopupMenu menuFiltro = new JPopupMenu();
        menuFiltro.setBackground(Color.WHITE);
        menuFiltro.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        for (String opcion : new String[]{"Todos", "Activos", "Inactivos"}) {
            JMenuItem item = new JMenuItem(opcion);
            item.setFont(Theme.font(Font.PLAIN, 12));
            item.setForeground(Theme.TEXT);
            item.setBackground(Color.WHITE);
            item.addActionListener(ev -> seleccionarFiltro(opcion));
            menuFiltro.add(item);
        }
        btnFiltro.addActionListener(e -> menuFiltro.show(btnFiltro, 0, btnFiltro.getHeight() + 4));

        buscador = new Ui.SearchField("Buscar nombre o teléfono...", 240);
        buscador.onChange(this::cargarTabla);

        badgeTotal = Ui.badge("0 clientes", Theme.BG, Theme.MUTED);

        JPanel tabsPanel = Ui.tabs("Todos (0)", "Activos (0)", "Inactivos (0)");

        tabTodos = (JToggleButton) tabsPanel.getComponent(0);
        tabActivos = (JToggleButton) tabsPanel.getComponent(1);
        tabInactivos = (JToggleButton) tabsPanel.getComponent(2);

        tabTodos.addActionListener(e -> seleccionarFiltro("Todos"));
        tabActivos.addActionListener(e -> seleccionarFiltro("Activos"));
        tabInactivos.addActionListener(e -> seleccionarFiltro("Inactivos"));

        JPanel north = Ui.transparent(new GridLayout(2, 1, 0, 10));
        north.add(Ui.cardHeader(
                Ui.row(10, Ui.label("Todos los clientes", Font.BOLD, 15, Theme.TEXT), badgeTotal),
                Ui.row(10, buscador, btnFiltro)));
        north.add(tabsPanel);
        c.add(north, BorderLayout.NORTH);

        tabla = new Ui.DataTable(
                new String[]{"CLIENTE", "CONTACTO", "ÚLTIMA VISITA", "VISITAS", "ESTADO", "ACCIÓN"},
                new double[]{2.0, 1.6, 1.4, 0.8, 1.0, 1.0});
        c.add(tabla, BorderLayout.CENTER);

        JPanel pager = Ui.pager("Mostrando clientes", "<", "1", ">");
        lblInfoPaginacion = (JLabel) pager.getComponent(0);
        c.add(pager, BorderLayout.SOUTH);
        put(c);

        refrescarTodo();
    }

    private void seleccionarFiltro(String opcion) {
        filtroActual = opcion;
        btnFiltro.setText(opcion);
        if ("Activos".equals(opcion)) {
            tabActivos.setSelected(true);
        } else if ("Inactivos".equals(opcion)) {
            tabInactivos.setSelected(true);
        } else {
            tabTodos.setSelected(true);
        }
        cargarTabla();
    }

    public void refrescarTodo() {
        try {
            ClienteDAO.ResumenClientes r = clienteDAO.obtenerResumen();
            lblTotalValor.setText(String.valueOf(r.totalRegistrados));
            lblActivosValor.setText(r.activos + " clientes");
            lblNuevosValor.setText(r.nuevosMesActual + " clientes");
            lblInactivosValor.setText(r.inactivos + " clientes");

            badgeTotal.setText(r.totalRegistrados + " clientes");
            tabTodos.setText("Todos (" + r.totalRegistrados + ")");
            tabActivos.setText("Activos (" + r.activos + ")");
            tabInactivos.setText("Inactivos (" + r.inactivos + ")");

            cargarTabla();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarTabla() {
        try {
            tabla.clearRows();
            List<Cliente> clientes = clienteDAO.listar(filtroActual, buscador.getText());
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", new Locale("es", "ES"));

            for (Cliente cl : clientes) {
                String contacto = (cl.getTelefono() == null || cl.getTelefono().isBlank())
                        ? "Sin teléfono" : cl.getTelefono();
                String ultimaVisita = (cl.getUltimaVisita() == null)
                        ? "Sin visitas" : formatearFecha(sdf, cl.getUltimaVisita());
                String estado = (cl.getEstado() == null) ? "Inactivo" : cl.getEstado();

                JButton verFicha = Ui.action("Ver ficha →", null);
                verFicha.addActionListener(e -> mostrarFichaCliente(cl));

                tabla.addRow(
                        Ui.twoLine(cl.getNombre(), cl.getCodigo()),
                        contacto,
                        Ui.label(ultimaVisita, Font.BOLD, 12, Theme.TEXT),
                        String.valueOf(cl.getVisitas()),
                        Ui.estado(estado),
                        verFicha
                );
            }

            int totalMostrados = clientes.size();
            lblInfoPaginacion.setText(totalMostrados == 0
                    ? "Mostrando 0 clientes"
                    : "Mostrando 1-" + totalMostrados + " de " + totalMostrados + " clientes");
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error al cargar clientes", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String formatearFecha(SimpleDateFormat sdf, Date fecha) {
        return sdf.format(fecha).replace(".", "");
    }

    private void abrirModalNuevoCliente() {
        JTextField txtNombre = new JTextField(22);
        JTextField txtTelefono = new JTextField(22);
        JTextField txtEmail = new JTextField(22);
        JTextField txtNotas = new JTextField(22);

        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.add(new JLabel("Nombre completo *:"));
        panel.add(txtNombre);
        panel.add(new JLabel("Teléfono:"));
        panel.add(txtTelefono);
        panel.add(new JLabel("Correo electrónico:"));
        panel.add(txtEmail);
        panel.add(new JLabel("Notas:"));
        panel.add(txtNotas);

        int res = JOptionPane.showConfirmDialog(
                this, panel, "Nuevo cliente", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (res == JOptionPane.OK_OPTION) {
            if (txtNombre.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "El nombre es obligatorio.", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Cliente nuevo = new Cliente();
            nuevo.setNombre(txtNombre.getText().trim());
            nuevo.setTelefono(txtTelefono.getText().trim());
            nuevo.setEmail(txtEmail.getText().trim());
            nuevo.setNotas(txtNotas.getText().trim());

            try {
                if (clienteDAO.guardarCliente(nuevo)) {
                    refrescarTodo();
                    JOptionPane.showMessageDialog(this, "Cliente guardado en la base de datos.");
                } else {
                    JOptionPane.showMessageDialog(this, "No se pudo guardar el cliente.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (DaoException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void mostrarFichaCliente(Cliente cl) {
        String info = "Código: " + cl.getCodigo() + "\n"
                + "Nombre: " + cl.getNombre() + "\n"
                + "Teléfono: " + (cl.getTelefono() != null ? cl.getTelefono() : "No registrado") + "\n"
                + "Email: " + (cl.getEmail() != null ? cl.getEmail() : "No registrado") + "\n"
                + "Visitas completadas: " + cl.getVisitas() + "\n"
                + "Última visita: " + (cl.getUltimaVisita() != null ? cl.getUltimaVisita().toString() : "Sin visitas") + "\n"
                + "Estado: " + cl.getEstado() + "\n"
                + "Notas: " + (cl.getNotas() != null ? cl.getNotas() : "Ninguna");

        JOptionPane.showMessageDialog(this, info, "Ficha de cliente", JOptionPane.INFORMATION_MESSAGE);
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
}