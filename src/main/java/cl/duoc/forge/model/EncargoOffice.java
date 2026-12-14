package cl.duoc.forge.model;

public class EncargoOffice extends Encargo {

    // Características específicas.
    private int cantidadMonitores;
    private boolean wifi;

    // Constructores: nuevo y recuperado desde persistencia.
    public EncargoOffice(Cliente cliente, String procesador, int ram, int almacenamiento,
                         long costoBase, int cantidadMonitores, boolean wifi) {
        super(cliente, procesador, ram, almacenamiento, costoBase);
        Validador.validarRango(cantidadMonitores, 1, 3, "cantidad de monitores");
        this.cantidadMonitores = cantidadMonitores;
        this.wifi = wifi;
    }

    public EncargoOffice(String codigo, Cliente cliente, String procesador, int ram,
                         int almacenamiento, long costoBase, EstadoEncargo estado,
                         int cantidadMonitores, boolean wifi) {
        super(codigo, cliente, procesador, ram, almacenamiento, costoBase, estado);
        Validador.validarRango(cantidadMonitores, 1, 3, "cantidad de monitores");
        this.cantidadMonitores = cantidadMonitores;
        this.wifi = wifi;
    }

    // Getters y setters.
    public int getCantidadMonitores() { return cantidadMonitores; }
    public boolean isWifi() { return wifi; }

    public void setCantidadMonitores(int cantidadMonitores) {
        Validador.validarRango(cantidadMonitores, 1, 3, "cantidad de monitores");
        this.cantidadMonitores = cantidadMonitores;
    }

    public void setWifi(boolean wifi) {
        this.wifi = wifi;
    }

    // Comportamientos especializados.
    @Override
    public long calcularPrecio() {
        long recargoMonitores = (cantidadMonitores - 1) * 5_000L;
        long recargoWifi = wifi ? 5_000L : 0L;
        return getCostoBase() + 30_000L + recargoMonitores + recargoWifi;
    }

    @Override
    public TipoEncargo getTipo() {
        return TipoEncargo.OFFICE;
    }

    @Override
    public String generarResumen() {
        return generarResumenComun()
                + "\nTipo: " + getTipo()
                + "\nCantidad de monitores: " + cantidadMonitores
                + "\nWi-Fi: " + (wifi ? "Sí" : "No")
                + "\nPrecio final: " + formatearClp(calcularPrecio());
    }
}