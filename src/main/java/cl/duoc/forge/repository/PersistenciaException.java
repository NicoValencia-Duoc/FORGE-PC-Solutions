package cl.duoc.forge.repository;
import java.util.Objects;

public class PersistenciaException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public enum Estado {
        NO_APLICA, NO_INICIADA, REVERTIDA, REVERSION_NO_CONFIRMADA, COMMIT_INCIERTO
    }
    private final Estado estado;
    public PersistenciaException(String mensaje, Throwable causa, Estado estado) {
        super(mensaje, causa);
        this.estado = Objects.requireNonNull(estado);
    }
    public Estado getEstado() { return estado; }
}
