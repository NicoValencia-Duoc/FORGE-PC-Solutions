package cl.duoc.forge.model;

public class EncargoGaming extends Encargo {

    // Características específicas.
    private Resolucion resolucion;
    private GamaGrafica gamaGrafica;

    // Constructores: nuevo y recuperado desde persistencia.
    public EncargoGaming(Cliente cliente, String procesador, int ram, int almacenamiento,
                         long costoBase, Resolucion resolucion, GamaGrafica gamaGrafica) {
        super(cliente, procesador, ram, almacenamiento, costoBase);
        Validador.validarNoNulo(resolucion, "resolución");
        Validador.validarNoNulo(gamaGrafica, "gama gráfica");
        this.resolucion = resolucion;
        this.gamaGrafica = gamaGrafica;
    }

    public EncargoGaming(String codigo, Cliente cliente, String procesador, int ram,
                         int almacenamiento, long costoBase, EstadoEncargo estado,
                         Resolucion resolucion, GamaGrafica gamaGrafica) {
        super(codigo, cliente, procesador, ram, almacenamiento, costoBase, estado);
        Validador.validarNoNulo(resolucion, "resolución");
        Validador.validarNoNulo(gamaGrafica, "gama gráfica");
        this.resolucion = resolucion;
        this.gamaGrafica = gamaGrafica;
    }

    // Getters y setters.
    public Resolucion getResolucion() { return resolucion; }
    public GamaGrafica getGamaGrafica() { return gamaGrafica; }

    public void setResolucion(Resolucion resolucion) {
        Validador.validarNoNulo(resolucion, "resolución");
        this.resolucion = resolucion;
    }

    public void setGamaGrafica(GamaGrafica gamaGrafica) {
        Validador.validarNoNulo(gamaGrafica, "gama gráfica");
        this.gamaGrafica = gamaGrafica;
    }

    // Comportamientos especializados.
    @Override
    public long calcularPrecio() {
        long recargoResolucion = switch (resolucion) {
            case FULL_HD -> 0L;
            case QHD -> 10_000L;
            case UHD -> 20_000L;
        };
        long recargoGama = switch (gamaGrafica) {
            case ENTRADA -> 0L;
            case MEDIA -> 10_000L;
            case ALTA -> 20_000L;
        };
        return getCostoBase() + 40_000L + recargoResolucion + recargoGama;
    }

    @Override
    public TipoEncargo getTipo() {
        return TipoEncargo.GAMING;
    }

    @Override
    public String generarResumen() {
        return generarResumenComun()
                + "\nTipo: " + getTipo()
                + "\nResolución: " + resolucion
                + "\nGama gráfica: " + gamaGrafica
                + "\nPrecio final: " + formatearClp(calcularPrecio());
    }
}