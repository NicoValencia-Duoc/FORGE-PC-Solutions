package cl.duoc.forge.model;

// Opciones cerradas y etiquetas visibles.
public enum GamaGrafica {
    ENTRADA,
    MEDIA,
    ALTA;

    @Override
    public String toString() {
        return switch (this) {
            case ENTRADA -> "Entrada";
            case MEDIA -> "Media";
            case ALTA -> "Alta";
        };
    }
}