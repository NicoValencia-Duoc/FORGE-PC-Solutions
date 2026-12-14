package cl.duoc.forge.model;

public class EncargoWorkstation extends Encargo {

    // Características específicas.
    private CargaTrabajo cargaTrabajo;
    private boolean memoriaECC;

    // Constructores: nuevo y recuperado desde persistencia.
    public EncargoWorkstation(Cliente cliente, String procesador, int ram, int almacenamiento,
                              long costoBase, CargaTrabajo cargaTrabajo, boolean memoriaECC) {
        super(cliente, procesador, ram, almacenamiento, costoBase);
        Validador.validarNoNulo(cargaTrabajo, "carga de trabajo");
        this.cargaTrabajo = cargaTrabajo;
        this.memoriaECC = memoriaECC;
    }

    public EncargoWorkstation(String codigo, Cliente cliente, String procesador, int ram,
                              int almacenamiento, long costoBase, EstadoEncargo estado,
                              CargaTrabajo cargaTrabajo, boolean memoriaECC) {
        super(codigo, cliente, procesador, ram, almacenamiento, costoBase, estado);
        Validador.validarNoNulo(cargaTrabajo, "carga de trabajo");
        this.cargaTrabajo = cargaTrabajo;
        this.memoriaECC = memoriaECC;
    }

    // Getters y setters.
    public CargaTrabajo getCargaTrabajo() { return cargaTrabajo; }
    public boolean isMemoriaECC() { return memoriaECC; }

    public void setCargaTrabajo(CargaTrabajo cargaTrabajo) {
        Validador.validarNoNulo(cargaTrabajo, "carga de trabajo");
        this.cargaTrabajo = cargaTrabajo;
    }

    public void setMemoriaECC(boolean memoriaECC) {
        this.memoriaECC = memoriaECC;
    }

    // Comportamientos especializados.
    @Override
    public long calcularPrecio() {
        long recargoCarga = switch (cargaTrabajo) {
            case EDICION_AUDIOVISUAL -> 10_000L;
            case RENDERIZADO_3D -> 20_000L;
            case CALCULO_CIENTIFICO -> 30_000L;
        };
        long recargoECC = memoriaECC ? 15_000L : 0L;
        return getCostoBase() + 50_000L + recargoCarga + recargoECC;
    }

    @Override
    public TipoEncargo getTipo() {
        return TipoEncargo.WORKSTATION;
    }

    @Override
    public String generarResumen() {
        return generarResumenComun()
                + "\nTipo: " + getTipo()
                + "\nCarga de trabajo: " + cargaTrabajo
                + "\nMemoria ECC: " + (memoriaECC ? "Sí" : "No")
                + "\nPrecio final: " + formatearClp(calcularPrecio());
    }
}