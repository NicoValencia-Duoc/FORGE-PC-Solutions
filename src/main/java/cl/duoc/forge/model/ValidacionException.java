package cl.duoc.forge.model;

// Excepción para datos que incumplen las reglas del modelo.
public class ValidacionException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
