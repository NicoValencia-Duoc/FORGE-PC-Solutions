package cl.duoc.forge;

import cl.duoc.forge.controller.ContextoOperacion;
import cl.duoc.forge.controller.EncargosController;
import cl.duoc.forge.dao.ClienteDAO;
import cl.duoc.forge.dao.ClienteDAOImpl;
import cl.duoc.forge.dao.EncargoDAO;
import cl.duoc.forge.dao.EncargoDAOImpl;
import cl.duoc.forge.dao.SecuenciaDAO;
import cl.duoc.forge.dao.SecuenciaDAOImpl;
import cl.duoc.forge.database.ConexionBD;
import cl.duoc.forge.model.ValidacionException;
import cl.duoc.forge.repository.ClienteRepository;
import cl.duoc.forge.repository.EncargoRepository;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Screen;
import javafx.stage.Stage;

public final class ForgeApplication extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            // Configuración externa y comprobación de conexión de solo lectura.
            ConexionBD conexion = ConexionBD.desdeEntorno();
            conexion.verificarConexion();

            // Las dos operaciones de negocio comparten las mismas dependencias.
            ClienteDAO clienteDAO = new ClienteDAOImpl();
            EncargoDAO encargoDAO = new EncargoDAOImpl();
            SecuenciaDAO secuenciaDAO = new SecuenciaDAOImpl();
            ClienteRepository clientes = new ClienteRepository(conexion, clienteDAO, secuenciaDAO);
            EncargoRepository encargos = new EncargoRepository(conexion, encargoDAO, clienteDAO, secuenciaDAO);
            ContextoOperacion contexto = new ContextoOperacion();

            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource(
                    "/cl/duoc/forge/view/encargos.fxml")));
            Scene escena = new Scene(loader.load());
            EncargosController controller = loader.getController();
            controller.configurar(encargos, clientes, contexto);

            stage.setTitle("Forge - PC Solutions");
            stage.setScene(escena);
            configurarDimensiones(stage);
            controller.vincularVentana(stage);
            stage.show();
            stage.centerOnScreen();
        } catch (ValidacionException fallo) {
            informarFallo("Configuración MySQL inválida",
                    "Revise las variables FORGE_DB_USER, FORGE_DB_PASSWORD y la configuración de conexión.");
        } catch (SQLException fallo) {
            informarFallo("MySQL no disponible",
                    "No se pudo verificar la conexión. Revise el servidor, esquema, permisos y configuración de sesión.");
        } catch (IOException | RuntimeException fallo) {
            informarFallo("Inicio fallido",
                    "No se pudo iniciar FORGE. Revise los recursos FXML y la configuración JavaFX.");
        }
    }

    private void configurarDimensiones(Stage stage) {
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        stage.setMinWidth(Math.min(960, area.getWidth()));
        stage.setMinHeight(Math.min(600, area.getHeight()));
        stage.setWidth(Math.min(1200, area.getWidth()));
        stage.setHeight(Math.min(760, area.getHeight()));
    }

    private void informarFallo(String titulo, String mensaje) {
        // No existe una ventana propietaria visible si falla el inicio.
        // No se muestran trazas, URLs de conexión ni credenciales.
        try {
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle(titulo);
            alerta.setHeaderText(null);
            alerta.setContentText(mensaje);
            var css = getClass().getResource("/cl/duoc/forge/css/forge.css");
            if (css != null) alerta.getDialogPane().getStylesheets().add(css.toExternalForm());
            alerta.showAndWait();
        } finally {
            Platform.exit();
        }
    }
}
