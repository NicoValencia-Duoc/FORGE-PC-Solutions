package cl.duoc.forge.repository;
import java.util.Objects;

public class ResultadoInciertoException extends PersistenciaException {
    private static final long serialVersionUID = 1L;
    private final DatosReconciliacion datos;
    public ResultadoInciertoException(String mensaje, Throwable causa, DatosReconciliacion datos) {
        super(mensaje, causa, Estado.COMMIT_INCIERTO);
        this.datos = Objects.requireNonNull(datos);
    }
    public DatosReconciliacion getDatos() { return datos; }
}
