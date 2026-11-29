package dao;

import modelo.Cliente;
import modelo.ClienteStats;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClienteDAO extends DaoCrud<Cliente> {

    public static class ResumenClientes {
        public int totalRegistrados;
        public int activos;
        public int nuevosMesActual;
        public int inactivos;
    }

    @Override
    protected String consultaBase() {
        return "SELECT id, codigo, nombre, telefono, email, notas, ultima_visita, visitas, estado, creado_en "
                + "FROM vw_clientes";
    }

    @Override
    protected String orden() {
        return " ORDER BY id ASC";
    }

    @Override
    protected Cliente mapear(ResultSet rs) throws SQLException {
        return new Cliente(
                rs.getInt("id"),
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getString("telefono"),
                rs.getString("email"),
                rs.getString("notas"),
                rs.getDate("ultima_visita"),
                rs.getInt("visitas"),
                rs.getString("estado"),
                rs.getTimestamp("creado_en")
        );
    }

    @Override
    public int insertar(Cliente c) {
        exigir(c != null && hayTexto(c.getNombre()), "El nombre del cliente es obligatorio.");
        return insertar("INSERT INTO clientes (nombre, telefono, email, notas, eliminado) VALUES (?, ?, ?, ?, 0)",
                c.getNombre().trim(),
                vacioANull(c.getTelefono()),
                vacioANull(c.getEmail()),
                vacioANull(c.getNotas()));
    }

    public boolean guardarCliente(Cliente c) {
        return insertar(c) > 0;
    }

    @Override
    public boolean actualizar(Cliente c) {
        exigir(c != null && c.getId() > 0, "Cliente no válido.");
        exigir(hayTexto(c.getNombre()), "El nombre del cliente es obligatorio.");
        return ejecutar("UPDATE clientes SET nombre = ?, telefono = ?, email = ?, notas = ? WHERE id = ? AND eliminado = 0",
                c.getNombre().trim(),
                vacioANull(c.getTelefono()),
                vacioANull(c.getEmail()),
                vacioANull(c.getNotas()),
                c.getId()) > 0;
    }

    @Override
    public boolean eliminar(int id) {
        return ejecutar("UPDATE clientes SET eliminado = 1 WHERE id = ?", id) > 0;
    }

    public int contar() {
        return numero("SELECT COUNT(*) FROM vw_clientes");
    }

    public ClienteStats estadisticas() {
        String sql = "SELECT "
                + "COUNT(*), "
                + "COALESCE(SUM(CASE WHEN estado = 'Activo' THEN 1 ELSE 0 END), 0), "
                + "COALESCE(SUM(CASE WHEN estado = 'Inactivo' THEN 1 ELSE 0 END), 0), "
                + "COALESCE(SUM(CASE WHEN YEAR(creado_en) = YEAR(CURRENT_DATE()) "
                + "AND MONTH(creado_en) = MONTH(CURRENT_DATE()) THEN 1 ELSE 0 END), 0) "
                + "FROM vw_clientes";
        ClienteStats stats = uno(sql, rs -> new ClienteStats(
                rs.getInt(1),
                rs.getInt(2),
                rs.getInt(3),
                rs.getInt(4)
        ));
        return stats != null ? stats : new ClienteStats();
    }

    public ResumenClientes obtenerResumen() {
        ClienteStats s = estadisticas();
        ResumenClientes r = new ResumenClientes();
        r.totalRegistrados = s.getRegistrados();
        r.activos = s.getActivos();
        r.inactivos = s.getInactivos();
        r.nuevosMesActual = s.getNuevosEsteMes();
        return r;
    }

    public List<Cliente> listar(int limite, int offset) {
        return consultar(consultaBase() + orden() + " LIMIT ? OFFSET ?", this::mapear, limite, offset);
    }

    public List<Cliente> listar(String filtroEstado, String busqueda) {
        StringBuilder sql = new StringBuilder(consultaBase() + " WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if ("Activos".equalsIgnoreCase(filtroEstado) || "Activo".equalsIgnoreCase(filtroEstado)) {
            sql.append(" AND estado = 'Activo'");
        } else if ("Inactivos".equalsIgnoreCase(filtroEstado) || "Inactivo".equalsIgnoreCase(filtroEstado)) {
            sql.append(" AND estado = 'Inactivo'");
        }

        if (hayTexto(busqueda)) {
            String like = contiene(busqueda);
            sql.append(" AND (nombre LIKE ? OR COALESCE(telefono, '') LIKE ? OR COALESCE(codigo, '') LIKE ?)");
            params.add(like);
            params.add(like);
            params.add(like);
        }

        sql.append(orden());
        return consultar(sql.toString(), this::mapear, params.toArray());
    }
}