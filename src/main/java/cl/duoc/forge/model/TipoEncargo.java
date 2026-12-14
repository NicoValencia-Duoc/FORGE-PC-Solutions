package cl.duoc.forge.model;

// Opciones cerradas y etiquetas visibles.
public enum TipoEncargo {
    GAMING,
    WORKSTATION,
    OFFICE;

    @Override
    public String toString() {
        return switch (this) {
            case GAMING -> "Gaming";
            case WORKSTATION -> "Workstation";
            case OFFICE -> "Office";
        };
    }
}