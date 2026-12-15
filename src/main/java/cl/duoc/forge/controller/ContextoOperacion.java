package cl.duoc.forge.controller;

import cl.duoc.forge.repository.DatosReconciliacion;
import cl.duoc.forge.repository.PersistenciaException;
import cl.duoc.forge.repository.ResultadoInciertoException;
import java.util.Objects;
import java.util.Optional;

// Una instancia por aplicación; se utiliza en el hilo de JavaFX.
public final class ContextoOperacion {
    public record Incidencia(PersistenciaException.Estado estado, DatosReconciliacion datos) {
        public Incidencia {
            Objects.requireNonNull(datos);
            if (estado != PersistenciaException.Estado.COMMIT_INCIERTO
                    && estado != PersistenciaException.Estado.REVERSION_NO_CONFIRMADA) {
                throw new IllegalArgumentException("Estado de incidencia no permitido.");
            }
        }
    }

    private boolean escrituraEnCurso;
    private Incidencia incidenciaPendiente;

    public boolean puedeEscribir() {
        return !escrituraEnCurso && incidenciaPendiente == null;
    }

    public boolean iniciarEscritura() {
        if (!puedeEscribir()) return false;
        escrituraEnCurso = true;
        return true;
    }

    public void finalizarEscritura() {
        escrituraEnCurso = false;
    }

    // Ante COMMIT incierto prevalece la instantánea del Repository.
    public void registrarIncidencia(PersistenciaException fallo, DatosReconciliacion solicitud) {
        Objects.requireNonNull(fallo);
        if (!escrituraEnCurso || incidenciaPendiente != null) {
            throw new IllegalStateException("No hay una escritura disponible para registrar la incidencia.");
        }
        DatosReconciliacion datos = fallo instanceof ResultadoInciertoException incierto
                ? incierto.getDatos() : Objects.requireNonNull(solicitud);
        incidenciaPendiente = new Incidencia(fallo.getEstado(), datos);
    }

    public Optional<Incidencia> getIncidencia() {
        return Optional.ofNullable(incidenciaPendiente);
    }

    // Solo llamar tras una revisión manual justificada; nunca al cerrar una ventana.
    public void liberarTrasRevision(Incidencia revisada, String justificacion) {
        if (escrituraEnCurso || incidenciaPendiente == null || incidenciaPendiente != revisada) {
            throw new IllegalStateException("La incidencia revisada no es la vigente.");
        }
        if (justificacion == null || justificacion.isBlank()) {
            throw new IllegalArgumentException("Se requiere una justificación de la revisión.");
        }
        incidenciaPendiente = null;
    }
}
