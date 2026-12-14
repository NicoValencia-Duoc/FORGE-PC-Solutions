package cl.duoc.forge.model;

// Opciones cerradas y etiquetas visibles.
public enum EstadoEncargo {
    SOLICITADO,
    EN_ENSAMBLAJE,
    LISTO,
    ENTREGADO;

    @Override
    public String toString() {
        return switch (this) {
            case SOLICITADO -> "Solicitado";
            case EN_ENSAMBLAJE -> "En ensamblaje";
            case LISTO -> "Listo";
            case ENTREGADO -> "Entregado";
        };
    }
}