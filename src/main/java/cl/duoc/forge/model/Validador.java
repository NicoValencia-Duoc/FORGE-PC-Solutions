package cl.duoc.forge.model;

// Comprobaciones reutilizables del modelo.
public final class Validador {

    private Validador() {
    }

    // Textos y datos de contacto.
    public static String validarTexto(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException("El campo " + campo + " es obligatorio.");
        }
        String limpio = valor.strip();
        if (limpio.length() > maximo) {
            throw new ValidacionException("El campo " + campo
                    + " no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }

    public static String validarCorreo(String valor) {
        String correo = validarTexto(valor, "correo", 100);
        // Formato básico local@dominio; no comprueba existencia del buzón.
        if (!correo.matches("[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}")) {
            throw new ValidacionException("Introduzca un correo electrónico válido.");
        }
        return correo;
    }

    public static String validarTelefono(String valor) {
        if (valor == null || !valor.strip().matches("[0-9]{9}")) {
            throw new ValidacionException("El teléfono debe contener exactamente 9 dígitos.");
        }
        return valor.strip();
    }

    // RUT: formato canónico y comprobación por módulo 11.
    public static String normalizarRut(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException("El RUT es obligatorio.");
        }
        String rut = valor.strip().toUpperCase(java.util.Locale.ROOT);
        if (!rut.matches("(?:[1-9][0-9]*|[1-9][0-9]{0,2}(?:\\.[0-9]{3})+)-[0-9K]")) {
            throw new ValidacionException("El RUT debe tener cuerpo numérico, guion y dígito verificador.");
        }
        String canonico = rut.replace(".", "");
        if (canonico.indexOf('-') > 8) {
            throw new ValidacionException("El cuerpo del RUT no puede superar los 8 dígitos.");
        }
        return canonico;
    }

    // Comprueba el dígito verificador mediante el algoritmo módulo 11.
    public static String validarRut(String valor) {
        String rut = normalizarRut(valor);
        int separador = rut.indexOf('-');
        int resto = 0;
        int multiplicador = 2;
        for (int i = separador - 1; i >= 0; i--) {
            int digito = rut.charAt(i) - '0';
            resto = (resto + digito * multiplicador) % 11;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resultado = 11 - resto;
        char esperado = resultado == 11 ? '0' : resultado == 10 ? 'K' : (char) ('0' + resultado);
        if (rut.charAt(separador + 1) != esperado) {
            throw new ValidacionException("El RUT o su dígito verificador no es válido.");
        }
        return rut;
    }

    // Rangos, opciones cerradas y referencias obligatorias.
    public static void validarRango(long valor, long minimo, long maximo, String campo) {
        if (valor < minimo || valor > maximo) {
            throw new ValidacionException("El campo " + campo + " debe estar entre "
                    + minimo + " y " + maximo + ".");
        }
    }

    // Recorre las opciones válidas y rechaza cualquier otra.
    public static void validarOpcion(int valor, String campo, int... permitidas) {
        for (int opcion : permitidas) {
            if (valor == opcion) {
                return;
            }
        }
        throw new ValidacionException("Seleccione una opción permitida para " + campo + ".");
    }

    public static void validarNoNulo(Object valor, String campo) {
        if (valor == null) {
            throw new ValidacionException("El campo " + campo + " es obligatorio.");
        }
    }

    // Código persistente: el correlativo global no puede ser cero.
    public static String validarCodigo(String valor) {
        if (valor == null || !valor.matches("FRG-[GWO]-[0-9]{5}")
                || valor.endsWith("-00000")) {
            throw new ValidacionException("El código debe tener formato FRG-G/W/O-00001 a FRG-G/W/O-99999.");
        }
        return valor;
    }
}