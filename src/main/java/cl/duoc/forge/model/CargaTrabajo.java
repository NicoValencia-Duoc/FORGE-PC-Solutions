package cl.duoc.forge.model;

// Opciones cerradas y etiquetas visibles.
public enum CargaTrabajo {
    EDICION_AUDIOVISUAL,
    RENDERIZADO_3D,
    CALCULO_CIENTIFICO;

    @Override
    public String toString() {
        return switch (this) {
            case EDICION_AUDIOVISUAL -> "Edición audiovisual";
            case RENDERIZADO_3D -> "Renderizado 3D";
            case CALCULO_CIENTIFICO -> "Cálculo científico";
        };
    }
}