package cl.duoc.forge.controller;

import java.util.Objects;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Modality;
import javafx.stage.Window;

// Alertas nativas con la misma hoja CSS que las vistas.
public final class Dialogos {
    private Dialogos() {}

    public static void informar(Window propietario, String titulo, String mensaje) {
        crear(propietario, Alert.AlertType.INFORMATION, titulo, mensaje).showAndWait();
    }

    public static boolean confirmar(Window propietario, String titulo, String mensaje) {
        Alert alerta = crear(propietario, Alert.AlertType.CONFIRMATION, titulo, mensaje);
        ButtonType aceptar = new ButtonType("Aceptar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        alerta.getButtonTypes().setAll(aceptar, cancelar);
        Button botonAceptar = (Button) alerta.getDialogPane().lookupButton(aceptar);
        Button botonCancelar = (Button) alerta.getDialogPane().lookupButton(cancelar);
        botonAceptar.setDefaultButton(false);
        botonCancelar.setDefaultButton(true);
        botonCancelar.setCancelButton(true);
        return alerta.showAndWait().filter(aceptar::equals).isPresent();
    }

    public static void advertir(Window propietario, String titulo, String mensaje) {
        crear(propietario, Alert.AlertType.WARNING, titulo, mensaje).showAndWait();
    }

    public static void error(Window propietario, String titulo, String mensaje) {
        crear(propietario, Alert.AlertType.ERROR, titulo, mensaje).showAndWait();
    }

    private static Alert crear(Window propietario, Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje, ButtonType.OK);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.initOwner(Objects.requireNonNull(propietario));
        alerta.initModality(Modality.WINDOW_MODAL);
        String css = Objects.requireNonNull(Dialogos.class.getResource(
                "/cl/duoc/forge/css/forge.css")).toExternalForm();
        alerta.getDialogPane().getStylesheets().add(css);
        return alerta;
    }
}
