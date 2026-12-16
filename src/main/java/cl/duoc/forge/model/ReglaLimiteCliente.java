package cl.duoc.forge.model;

import java.util.List;

/** R2: máximo cinco encargos por cliente, de cualquier tipo o estado. */
public final class ReglaLimiteCliente {
    // Constante compartida por todas las comprobaciones de la regla.
    public static final int MAXIMO = 5;

    // Clase de utilidad: no necesita instancias.
    private ReglaLimiteCliente() { }

    public static void validarNuevoVinculo(List<Encargo> asociados) {
        // La lista contiene todos los encargos, incluso los entregados.
        // Solo se llama cuando se intenta añadir un vínculo nuevo.
        if (asociados.size() >= MAXIMO) {
            throw new ValidacionException("El cliente ya tiene el máximo de 5 encargos asociados.");
        }
    }
}