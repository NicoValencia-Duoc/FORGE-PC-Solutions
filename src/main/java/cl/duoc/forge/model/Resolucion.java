package cl.duoc.forge.model;

// Opciones cerradas y etiquetas visibles.
public enum Resolucion {
    FULL_HD,
    QHD,
    UHD;

    @Override
    public String toString() {
        return switch (this) {
            case FULL_HD -> "1080p";
            case QHD -> "1440p";
            case UHD -> "2160p";
        };
    }
}