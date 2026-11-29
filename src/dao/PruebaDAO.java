package dao;

import modelo.Cliente;
import modelo.Describible;
import modelo.GastoCategoria;
import modelo.Movimiento;
import modelo.ResumenMensual;

import java.util.ArrayList;
import java.util.List;

public class PruebaDAO {

    public static void main(String[] args) {
        boolean ok = Conexion.probar();
        System.out.println("Conexión: " + (ok ? "OK" : "FALLÓ, revisa Conexion.java"));
        if (!ok) {
            return;
        }

        try {
            ClienteDAO clientes = new ClienteDAO();
            System.out.println("Clientes: " + clientes.contar() + " en total");
            System.out.println("  " + clientes.estadisticas());
            for (Cliente c : clientes.listar(3, 0)) {
                System.out.println("  " + c.descripcion() + " · " + c.getVisitas() + " visitas · " + c.getEstado());
            }

            System.out.println("Citas: " + new CitaDAO().estadisticas());
            System.out.println("Inventario: " + new ProductoDAO().estadisticas());

            ReporteDAO reportes = new ReporteDAO();
            ResumenMensual nov = reportes.resumenMes(2026, 11);
            System.out.println("Noviembre: ingresos " + nov.getIngresos() + ", gastos " + nov.getGastos()
                    + ", neto " + nov.getBeneficioNeto() + ", por cobrar " + nov.getPorCobrar()
                    + " (" + nov.getPagosPendientes() + " pagos), margen " + nov.margen() + "%");
            for (GastoCategoria g : reportes.gastosPorCategoria(2026, 11)) {
                System.out.println("  " + g.getCategoria() + ": " + g.getTotal() + " (" + g.getPorcentaje() + "%)");
            }

            MovimientoDAO movimientos = new MovimientoDAO();
            System.out.println("Movimientos nov: " + movimientos.contar(2026, 11, MovimientoDAO.Filtro.TODOS));

            for (Movimiento m : movimientos.listar(2026, 11, 4, 0)) {
                System.out.println("  " + m.getClass().getSimpleName() + " -> " + m.descripcion()
                        + " | con signo: " + m.getImporteConSigno());
            }

            List<Describible> cosas = new ArrayList<>();
            cosas.addAll(clientes.listar(1, 0));
            cosas.addAll(new ProductoDAO().listar(1, 0));
            cosas.addAll(new CitaDAO().listar(1, 0));
            for (Describible d : cosas) {
                System.out.println("  Describible: " + d.descripcion());
            }

            System.out.println("¿Hay usuarios? " + new UsuarioDAO().hayUsuarios());
        } catch (DaoException e) {
            System.out.println("Error DAO: " + e.getMessage());
        } finally {
            Conexion.cerrarTodas();
        }
    }
}