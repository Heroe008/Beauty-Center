package dao;

import modelo.MovimientoStock;

import java.util.List;

public class MovimientoStockDAO extends BaseDAO {

    public int reponer(int productoId, int cantidad, String nota) {
        return registrar(productoId, "Entrada", cantidad, nota);
    }

    public int reponer(int productoId, int cantidad) {
        return reponer(productoId, cantidad, "Reposición");
    }

    public int consumir(int productoId, int cantidad, String nota) {
        return registrar(productoId, "Salida", cantidad, nota);
    }

    public int consumir(int productoId, int cantidad) {
        return consumir(productoId, cantidad, null);
    }

    private int registrar(int productoId, String tipo, int cantidad, String nota) {
        exigir(productoId > 0, "Elige un producto.");
        exigir(cantidad > 0, "La cantidad debe ser mayor que cero.");

        String notaFinal = vacioANull(nota);
        int idMov = insertar("INSERT INTO movimientos_stock (producto_id, tipo, cantidad, nota) VALUES (?, ?, ?, ?)",
                productoId, tipo, cantidad, notaFinal);

        if ("Entrada".equalsIgnoreCase(tipo)) {
            ejecutar("UPDATE productos SET stock_actual = stock_actual + ? WHERE id = ? AND eliminado = 0",
                    cantidad, productoId);
        } else if ("Salida".equalsIgnoreCase(tipo)) {
            int actualizadas = ejecutar("UPDATE productos SET stock_actual = stock_actual - ? "
                            + "WHERE id = ? AND eliminado = 0 AND stock_actual >= ?",
                    cantidad, productoId, cantidad);
            exigir(actualizadas > 0, "Stock insuficiente para registrar la salida.");
        }
        return idMov;
    }

    public List<MovimientoStock> historial(int productoId, int limite) {
        return consultar("SELECT id, producto_id, tipo, cantidad, fecha, nota FROM movimientos_stock "
                        + "WHERE producto_id = ? ORDER BY fecha DESC, id DESC LIMIT ?",
                rs -> new MovimientoStock(rs.getInt("id"), rs.getInt("producto_id"), rs.getString("tipo"),
                        rs.getInt("cantidad"), fechaHora(rs, "fecha"), rs.getString("nota")),
                productoId, limite);
    }
}