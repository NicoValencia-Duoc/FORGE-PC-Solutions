package cl.duoc.forge.model;

import java.text.NumberFormat;
import java.util.Locale;

public abstract class Encargo implements Resumible {

    // Atributos comunes de todos los tipos de encargo.
    private final String codigo;
    private Cliente cliente;
    private String procesador;
    private int ram;
    private int almacenamiento;
    private long costoBase;
    private EstadoEncargo estado;

    // Nuevo encargo: código pendiente y estado inicial obligatorio.
    protected Encargo(Cliente cliente, String procesador, int ram, int almacenamiento,
                      long costoBase) {
        this.codigo = null;
        this.estado = EstadoEncargo.SOLICITADO;
        validarDatosComunes(cliente, procesador, ram, almacenamiento, costoBase);
    }

    // Encargo recuperado: conserva código y estado registrados.
    protected Encargo(String codigo, Cliente cliente, String procesador, int ram,
                      int almacenamiento, long costoBase, EstadoEncargo estado) {
        this.codigo = Validador.validarCodigo(codigo);
        Validador.validarNoNulo(estado, "estado");
        this.estado = estado;
        validarDatosComunes(cliente, procesador, ram, almacenamiento, costoBase);
    }

    // Getters de los datos comunes.
    public String getCodigo() { return codigo; }
    public Cliente getCliente() { return cliente; }
    public String getProcesador() { return procesador; }
    public int getRam() { return ram; }
    public int getAlmacenamiento() { return almacenamiento; }
    public long getCostoBase() { return costoBase; }
    public EstadoEncargo getEstado() { return estado; }

    // Setters con validación local; las reglas colectivas quedan en Repository.
    public void setCliente(Cliente cliente) {
        Validador.validarNoNulo(cliente, "cliente");
        this.cliente = cliente;
    }

    public void setProcesador(String procesador) {
        this.procesador = Validador.validarTexto(procesador, "procesador", 100);
    }

    public void setRam(int ram) {
        Validador.validarOpcion(ram, "RAM", 8, 16, 32, 64, 128);
        this.ram = ram;
    }

    public void setAlmacenamiento(int almacenamiento) {
        Validador.validarOpcion(almacenamiento, "almacenamiento", 256, 512, 1024, 2048, 4096);
        this.almacenamiento = almacenamiento;
    }

    public void setCostoBase(long costoBase) {
        Validador.validarRango(costoBase, 100_000L, 10_000_000L, "costo base");
        this.costoBase = costoBase;
    }

    public void setEstado(EstadoEncargo estado) {
        Validador.validarNoNulo(estado, "estado");
        this.estado = estado;
    }

    // Contratos polimórficos de las especializaciones.
    public abstract long calcularPrecio();
    public abstract TipoEncargo getTipo();

    @Override
    public abstract String generarResumen();

    // Sobrecarga funcional del resumen.
    public String generarResumen(boolean incluirDetalle) {
        return incluirDetalle ? generarResumen() : generarResumenComun();
    }

    protected String generarResumenComun() {
        return "Código: " + (codigo == null ? "Pendiente de registro" : codigo)
                + "\nCliente: " + cliente.getNombreCompleto()
                + "\nProcesador: " + procesador
                + "\nRAM: " + ram + " GB"
                + "\nAlmacenamiento: " + almacenamiento + " GB"
                + "\nCosto base: " + formatearClp(costoBase)
                + "\nEstado: " + estado;
    }

    // Auxiliares: no se invocan métodos sobrescribibles desde constructores.
    private void validarDatosComunes(Cliente cliente, String procesador, int ram,
                                     int almacenamiento, long costoBase) {
        Validador.validarNoNulo(cliente, "cliente");
        String procesadorValidado = Validador.validarTexto(procesador, "procesador", 100);
        Validador.validarOpcion(ram, "RAM", 8, 16, 32, 64, 128);
        Validador.validarOpcion(almacenamiento, "almacenamiento", 256, 512, 1024, 2048, 4096);
        Validador.validarRango(costoBase, 100_000L, 10_000_000L, "costo base");
        this.cliente = cliente;
        this.procesador = procesadorValidado;
        this.ram = ram;
        this.almacenamiento = almacenamiento;
        this.costoBase = costoBase;
    }

    protected static String formatearClp(long monto) {
        return "$" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(monto);
    }
}