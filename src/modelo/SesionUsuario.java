package modelo;

public class SesionUsuario {

    private static String nombre = "Administración";
    private static String usuario = "";
    private static String rol = "";

    private SesionUsuario() {
    }

    public static void iniciar(String nombreUsuario, String loginUsuario, String rolUsuario) {
        nombre = (nombreUsuario != null && !nombreUsuario.isBlank()) ? nombreUsuario.trim() : "Administración";
        usuario = loginUsuario != null ? loginUsuario.trim() : "";
        rol = rolUsuario != null ? rolUsuario.trim() : "";
    }

    public static void cerrar() {
        nombre = "Administración";
        usuario = "";
        rol = "";
    }

    public static String getNombre() {
        return nombre;
    }

    public static String getUsuario() {
        return usuario;
    }

    public static String getRol() {
        return rol;
    }
}