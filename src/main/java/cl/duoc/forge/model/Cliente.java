package cl.duoc.forge.model;

import java.time.LocalDate;

public class Cliente {

    // Atributos privados e identidad inmutable.
    private final int id;
    private String nombre;
    private String apellido;
    private String correo;
    private String telefono;
    private String rut;
    private String direccion;
    private final LocalDate fechaRegistro;

    // Constructor de un cliente nuevo, todavía sin ID persistente.
    public Cliente(String nombre, String apellido, String correo, String telefono,
                   String rut, String direccion) {
        this.id = 0;
        this.fechaRegistro = LocalDate.now();
        this.nombre = Validador.validarTexto(nombre, "nombre", 50);
        this.apellido = Validador.validarTexto(apellido, "apellido", 50);
        this.correo = Validador.validarCorreo(correo);
        this.telefono = Validador.validarTelefono(telefono);
        this.rut = Validador.validarRut(rut);
        this.direccion = Validador.validarTexto(direccion, "dirección", 200);
    }

    // Constructor para recuperar un registro existente.
    public Cliente(int id, String nombre, String apellido, String correo, String telefono,
                   String rut, String direccion, LocalDate fechaRegistro) {
        Validador.validarRango(id, 1, Integer.MAX_VALUE, "ID del cliente");
        Validador.validarNoNulo(fechaRegistro, "fecha de registro");
        this.id = id;
        this.fechaRegistro = fechaRegistro;
        this.nombre = Validador.validarTexto(nombre, "nombre", 50);
        this.apellido = Validador.validarTexto(apellido, "apellido", 50);
        this.correo = Validador.validarCorreo(correo);
        this.telefono = Validador.validarTelefono(telefono);
        this.rut = Validador.validarRut(rut);
        this.direccion = Validador.validarTexto(direccion, "dirección", 200);
    }

    // Getters: consulta de los atributos.
    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public String getApellido() { return apellido; }
    public String getCorreo() { return correo; }
    public String getTelefono() { return telefono; }
    public String getRut() { return rut; }
    public String getDireccion() { return direccion; }
    public LocalDate getFechaRegistro() { return fechaRegistro; }

    // Setters: validación antes de modificar el valor.
    public void setNombre(String nombre) {
        this.nombre = Validador.validarTexto(nombre, "nombre", 50);
    }

    public void setApellido(String apellido) {
        this.apellido = Validador.validarTexto(apellido, "apellido", 50);
    }

    public void setCorreo(String correo) {
        this.correo = Validador.validarCorreo(correo);
    }

    public void setTelefono(String telefono) {
        this.telefono = Validador.validarTelefono(telefono);
    }

    public void setRut(String rut) {
        this.rut = Validador.validarRut(rut);
    }

    public void setDireccion(String direccion) {
        this.direccion = Validador.validarTexto(direccion, "dirección", 200);
    }

    // Comportamiento del cliente.
    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }
}