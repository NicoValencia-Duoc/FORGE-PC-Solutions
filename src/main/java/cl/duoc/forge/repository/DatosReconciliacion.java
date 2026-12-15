package cl.duoc.forge.repository;
import java.io.Serializable;
import java.util.Map;
import java.util.Objects;

// Instantánea inmutable; no se guarda en archivos ni en MySQL.
public record DatosReconciliacion(String operacion, String codigo, Integer clienteId,
                                  String rut, Map<String, String> datosEnviados) implements Serializable {
    private static final long serialVersionUID = 1L;
    public DatosReconciliacion {
        Objects.requireNonNull(operacion);
        datosEnviados = Map.copyOf(datosEnviados);
    }
    @Override
    public String toString() { return "DatosReconciliacion[datos reservados]"; }
}
