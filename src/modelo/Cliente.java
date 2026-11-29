package modelo;

import java.sql.Date;
import java.sql.Timestamp;

public class Cliente extends Persona {

    private String codigo;
    private String telefono;
    private String email;
    private String notas;
    private Date ultimaVisita;
    private int visitas;
    private String estado;
    private Timestamp creadoEn;

    public Cliente() {
    }

    public Cliente(int id, String codigo, String nombre, String telefono, String email,
                   String notas, Date ultimaVisita, int visitas, String estado, Timestamp creadoEn) {
        super(id, nombre);
        this.codigo = codigo;
        this.telefono = telefono;
        this.email = email;
        this.notas = notas;
        this.ultimaVisita = ultimaVisita;
        this.visitas = visitas;
        this.estado = estado;
        this.creadoEn = creadoEn;
    }

    @Override
    public String getTipo() {
        return "Cliente";
    }

    @Override
    public String descripcion() {
        String cod = (codigo != null && !codigo.isBlank()) ? codigo + " · " : "";
        return cod + getNombre();
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas;
    }

    public Date getUltimaVisita() {
        return ultimaVisita;
    }

    public void setUltimaVisita(Date ultimaVisita) {
        this.ultimaVisita = ultimaVisita;
    }

    public int getVisitas() {
        return visitas;
    }

    public void setVisitas(int visitas) {
        this.visitas = visitas;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Timestamp getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(Timestamp creadoEn) {
        this.creadoEn = creadoEn;
    }
}