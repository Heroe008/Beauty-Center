package view;

import dao.CitaDAO;
import dao.ClienteDAO;
import dao.DaoException;
import dao.ServicioDAO;
import modelo.Cita;
import modelo.CitaStats;
import modelo.Cliente;
import modelo.Servicio;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import javax.swing.border.EmptyBorder;

public class CitasPage extends Page {

    private static final int TAMANO_PAGINA = 6;
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("h:mm a");

    private final CitaDAO citaDAO = new CitaDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final ServicioDAO servicioDAO = new ServicioDAO();

    private final Ui.DataTable tabla;
    private final Ui.SearchField buscador;
    private final Ui.Badge badgeTotal;
    private final JLabel lblInfoPaginacion;
    private final JLabel lblTotalCitas;
    private final JLabel lblCanceladas;
    private final JLabel lblConfirmadas;
    private final JLabel lblPendientes;
    private final JButton btnFiltrar;
    private final JPanel panelPaginacion;

    private String filtroEstado = "Todos";
    private int paginaActual = 1;
    private int totalPaginas = 1;

    public CitasPage() {
        super("Citas", false);

        JButton exportar = Ui.outline("Exportar");
        JButton nueva = Ui.primary("+ Nueva cita");
        nueva.addActionListener(e -> abrirModalCita(null));
        put(Ui.pageHeader("Citas", "calendar", Ui.row(10, exportar, nueva)));

        JPanel stats = Ui.transparent(new GridLayout(1, 4, 16, 0));
        JPanel cardTotalCitas = Ui.miniStat("Total de citas", "0", "calendar", Theme.TEXT);
        JPanel cardCancel = Ui.miniStat("Citas canceladas", "0", "user-x", Theme.RED);
        JPanel cardConf = Ui.miniStat("Citas confirmadas", "0", "user-check", Theme.PRIMARY);
        JPanel cardPend = Ui.miniStat("Citas pendientes", "0", "user-minus", new Color(0xD4, 0xC4, 0x2E));

        lblTotalCitas = extraerValorMiniStat(cardTotalCitas);
        lblCanceladas = extraerValorMiniStat(cardCancel);
        lblConfirmadas = extraerValorMiniStat(cardConf);
        lblPendientes = extraerValorMiniStat(cardPend);

        stats.add(cardTotalCitas);
        stats.add(cardCancel);
        stats.add(cardConf);
        stats.add(cardPend);
        put(stats);
        gap(16);

        RoundedPanel c = Ui.card(18);
        c.setLayout(new BorderLayout(0, 12));

        btnFiltrar = Ui.outline("Filtrar");
        btnFiltrar.setFont(Theme.font(Font.PLAIN, 12));
        btnFiltrar.setIcon(Icons.of("chevron", 12, Theme.MUTED));
        btnFiltrar.setHorizontalTextPosition(SwingConstants.LEFT);
        btnFiltrar.addActionListener(e -> abrirMenuFiltroEstado());

        buscador = new Ui.SearchField("Buscar clientes...", 200);
        buscador.onChange(() -> {
            paginaActual = 1;
            cargarTabla();
        });

        badgeTotal = Ui.badge("0 citas", Theme.BG, Theme.MUTED);

        c.add(Ui.cardHeader(
                Ui.row(10, Ui.label("Lista de citas", Font.BOLD, 15, Theme.TEXT), badgeTotal),
                Ui.row(10, buscador, btnFiltrar)), BorderLayout.NORTH);

        tabla = new Ui.DataTable(
                new String[]{"CLIENTE", "SERVICIO", "FECHA", "HORA", "ESTADO", "ACCIONES"},
                new double[]{1.6, 1.8, 1.2, 1.0, 1.2, 1.3});
        c.add(tabla, BorderLayout.CENTER);

        panelPaginacion = Ui.pager("Mostrando citas", "<", "1", ">");
        lblInfoPaginacion = (JLabel) panelPaginacion.getComponent(0);
        c.add(panelPaginacion, BorderLayout.SOUTH);
        put(c);

        refrescarTodo();
    }

    private void abrirMenuFiltroEstado() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        List<String> estados = Arrays.asList("Todos", "Pendiente", "Confirmada", "Cancelada");
        for (int i = 0; i < estados.size(); i++) {
            final String estado = estados.get(i);
            JMenuItem item = new JMenuItem(estado);
            item.setFont(Theme.font(Font.PLAIN, 12));
            item.addActionListener(ev -> {
                filtroEstado = estado;
                btnFiltrar.setText("Todos".equals(estado) ? "Filtrar" : estado);
                paginaActual = 1;
                cargarTabla();
            });
            menu.add(item);
        }
        menu.show(btnFiltrar, 0, btnFiltrar.getHeight() + 4);
    }

    public void refrescarTodo() {
        try {
            int totalGeneralCitas = citaDAO.contar("", "Todos");
            CitaStats st = citaDAO.estadisticas();

            lblTotalCitas.setText(String.valueOf(totalGeneralCitas));
            lblCanceladas.setText(String.valueOf(st.getCanceladas()));
            lblConfirmadas.setText(String.valueOf(st.getConfirmadas()));
            lblPendientes.setText(String.valueOf(st.getPendientes()));

            lblTotalCitas.getParent().repaint();
            lblCanceladas.getParent().repaint();
            lblConfirmadas.getParent().repaint();
            lblPendientes.getParent().repaint();

            cargarTabla();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarTabla() {
        try {
            String texto = buscador.getText();
            int totalFiltradas = citaDAO.contar(texto, filtroEstado);
            totalPaginas = Math.max(1, (int) Math.ceil((double) totalFiltradas / TAMANO_PAGINA));
            if (paginaActual > totalPaginas) {
                paginaActual = totalPaginas;
            }
            int offset = (paginaActual - 1) * TAMANO_PAGINA;

            List<Cita> citas = citaDAO.listar(texto, filtroEstado, TAMANO_PAGINA, offset);
            badgeTotal.setText(totalFiltradas + (totalFiltradas == 1 ? " cita" : " citas"));
            tabla.clearRows();

            for (int i = 0; i < citas.size(); i++) {
                final Cita ct = citas.get(i);
                String fechaStr = ct.getFecha() != null ? ct.getFecha().format(FMT_FECHA) : "";
                String horaStr = ct.getHora() != null ? ct.getHora().format(FMT_HORA) : "";

                JButton ver = Ui.iconButton("eye", "Ver");
                JButton edit = Ui.iconButton("edit", "Editar");
                JButton del = Ui.iconButton("trash", "Eliminar");

                ver.addActionListener(e -> mostrarDetalleCita(ct));
                edit.addActionListener(e -> abrirModalCita(ct));
                del.addActionListener(e -> eliminarCita(ct));

                tabla.addRow(
                        Ui.label(ct.getCliente(), Font.BOLD, 12, Theme.TEXT),
                        ct.getServicio(),
                        fechaStr,
                        horaStr,
                        Ui.estado(ct.getEstado()),
                        Ui.row(8, ver, edit, del)
                );
            }

            if (totalFiltradas == 0) {
                lblInfoPaginacion.setText("Mostrando 0 citas");
            } else {
                int desde = offset + 1;
                int hasta = offset + citas.size();
                lblInfoPaginacion.setText("Mostrando " + desde + "-" + hasta + " de " + totalFiltradas + " citas");
            }

            actualizarBotonesPaginacion();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error al cargar citas", JOptionPane.ERROR_MESSAGE);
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

    private void mostrarDetalleCita(Cita ct) {
        String notasStr = (ct.getNotas() != null && !ct.getNotas().trim().isEmpty())
                ? ct.getNotas() : "Sin notas";
        String msg = "Cliente: " + ct.getCliente() + "\n"
                + "Servicio: " + ct.getServicio() + "\n"
                + "Fecha: " + (ct.getFecha() != null ? ct.getFecha().format(FMT_FECHA) : "-") + "\n"
                + "Hora: " + (ct.getHora() != null ? ct.getHora().format(FMT_HORA) : "-") + "\n"
                + "Duración: " + ct.getDuracionMin() + " min\n"
                + "Estado: " + ct.getEstado() + "\n"
                + "Notas: " + notasStr;
        JOptionPane.showMessageDialog(this, msg, "Detalle de cita", JOptionPane.INFORMATION_MESSAGE);
    }

    private void abrirModalCita(Cita existente) {
        try {
            List<Cliente> clientes = clienteDAO.listar(500, 0);
            List<Servicio> servicios = servicioDAO.listarTodos();

            if (clientes.isEmpty() || servicios.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Debe haber al menos un cliente y un servicio registrado.",
                        "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }

            JComboBox<Cliente> cmbCliente = new JComboBox<>(clientes.toArray(new Cliente[0]));
            JComboBox<Servicio> cmbServicio = new JComboBox<>(servicios.toArray(new Servicio[0]));
            JTextField txtFecha = new JTextField(
                    existente != null && existente.getFecha() != null
                            ? existente.getFecha().toString() : LocalDate.now().toString(), 12);
            JTextField txtHora = new JTextField(
                    existente != null && existente.getHora() != null
                            ? existente.getHora().toString().substring(0, 5) : "09:00", 12);
            JSpinner spDuracion = new JSpinner(new SpinnerNumberModel(
                    existente != null && existente.getDuracionMin() > 0 ? existente.getDuracionMin() : 60,
                    5, 480, 5));
            JComboBox<String> cmbEstado = new JComboBox<>(
                    new String[]{"Pendiente", "Confirmada", "Cancelada", "Completada"});
            JTextField txtNotas = new JTextField(
                    existente != null && existente.getNotas() != null ? existente.getNotas() : "", 22);

            if (existente != null) {
                for (int i = 0; i < clientes.size(); i++) {
                    if (clientes.get(i).getId() == existente.getClienteId()) {
                        cmbCliente.setSelectedIndex(i);
                        break;
                    }
                }
                for (int i = 0; i < servicios.size(); i++) {
                    if (servicios.get(i).getId() == existente.getServicioId()) {
                        cmbServicio.setSelectedIndex(i);
                        break;
                    }
                }
                cmbEstado.setSelectedItem(existente.getEstado() != null ? existente.getEstado() : "Pendiente");
            } else {
                Servicio primerServ = (Servicio) cmbServicio.getSelectedItem();
                if (primerServ != null && primerServ.getDuracionMin() > 0) {
                    spDuracion.setValue(primerServ.getDuracionMin());
                }
            }

            cmbServicio.addActionListener(ev -> {
                Servicio sel = (Servicio) cmbServicio.getSelectedItem();
                if (sel != null && sel.getDuracionMin() > 0) {
                    spDuracion.setValue(sel.getDuracionMin());
                }
            });

            JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
            panel.add(new JLabel("Cliente *:"));
            panel.add(cmbCliente);
            panel.add(new JLabel("Servicio *:"));
            panel.add(cmbServicio);
            panel.add(new JLabel("Fecha (AAAA-MM-DD) *:"));
            panel.add(txtFecha);
            panel.add(new JLabel("Hora (HH:MM, 24h) *:"));
            panel.add(txtHora);
            panel.add(new JLabel("Duración (minutos) *:"));
            panel.add(spDuracion);
            panel.add(new JLabel("Estado:"));
            panel.add(cmbEstado);
            panel.add(new JLabel("Notas:"));
            panel.add(txtNotas);

            String titulo = existente == null ? "Nueva cita" : "Editar cita";
            int res = JOptionPane.showConfirmDialog(
                    this, panel, titulo, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

            if (res == JOptionPane.OK_OPTION) {
                Cliente cliSel = (Cliente) cmbCliente.getSelectedItem();
                Servicio srvSel = (Servicio) cmbServicio.getSelectedItem();
                LocalDate fecha = LocalDate.parse(txtFecha.getText().trim());
                LocalTime hora = LocalTime.parse(txtHora.getText().trim());
                int duracion = (Integer) spDuracion.getValue();
                String estado = (String) cmbEstado.getSelectedItem();
                String notas = txtNotas.getText().trim();

                if (existente == null) {
                    Cita nuevaCita = new Cita(
                            cliSel != null ? cliSel.getId() : 0,
                            srvSel != null ? srvSel.getId() : 0,
                            fecha, hora, duracion, estado, notas);
                    citaDAO.insertar(nuevaCita);
                    JOptionPane.showMessageDialog(this, "Cita creada correctamente.");
                } else {
                    existente.setClienteId(cliSel != null ? cliSel.getId() : 0);
                    existente.setServicioId(srvSel != null ? srvSel.getId() : 0);
                    existente.setFecha(fecha);
                    existente.setHora(hora);
                    existente.setDuracionMin(duracion);
                    existente.setEstado(estado);
                    existente.setNotas(notas);
                    citaDAO.actualizar(existente);
                    JOptionPane.showMessageDialog(this, "Cita actualizada correctamente.");
                }
                refrescarTodo();
            }
        } catch (DateTimeParseException dtpe) {
            JOptionPane.showMessageDialog(this,
                    "Revisa el formato de fecha (AAAA-MM-DD) y hora (HH:MM, por ejemplo 09:00 o 14:30).",
                    "Formato inválido", JOptionPane.WARNING_MESSAGE);
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException iae) {
            JOptionPane.showMessageDialog(this, iae.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void eliminarCita(Cita ct) {
        int conf = JOptionPane.showConfirmDialog(
                this,
                "¿Eliminar la cita de " + ct.getCliente() + " (" + ct.getServicio() + ")?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (conf == JOptionPane.YES_OPTION) {
            try {
                citaDAO.eliminar(ct.getId());
                refrescarTodo();
                JOptionPane.showMessageDialog(this, "Cita eliminada.");
            } catch (DaoException ex) {
                JOptionPane.showMessageDialog(this,
                        ex.getMessage() + "\nSi tiene un pago asociado, cámbiala a 'Cancelada' en lugar de eliminarla.",
                        "No se pudo eliminar", JOptionPane.ERROR_MESSAGE);
            }
        }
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