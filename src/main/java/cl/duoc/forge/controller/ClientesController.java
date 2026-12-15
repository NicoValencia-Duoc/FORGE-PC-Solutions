package cl.duoc.forge.controller;

import cl.duoc.forge.model.Cliente;
import cl.duoc.forge.model.ValidacionException;
import cl.duoc.forge.repository.ClienteRepository;
import cl.duoc.forge.repository.DatosReconciliacion;
import cl.duoc.forge.repository.PersistenciaException;
import cl.duoc.forge.repository.ResultadoInciertoException;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class ClientesController {
    @FXML private TextField txtBuscar;
    @FXML private TableView<Cliente> tblClientes;
    @FXML private TableColumn<Cliente,Integer> colId;
    @FXML private TableColumn<Cliente,String> colNombreCompleto;
    @FXML private TableColumn<Cliente,String> colRut;
    @FXML private TableColumn<Cliente,String> colTelefono;
    @FXML private TableColumn<Cliente,String> colCorreo;
    @FXML private Button btnNuevo;
    @FXML private Button btnActualizar;
    @FXML private Button btnEditar;
    @FXML private Button btnEliminar;
    @FXML private Button btnCerrar;
    @FXML private Label lblSeleccion;

    private ClienteRepository repository;
    private ContextoOperacion contexto;
    private final ObservableList<Cliente> clientes = FXCollections.observableArrayList();
    private final FilteredList<Cliente> filtrados = new FilteredList<>(clientes);
    private boolean datosVigentes;
    private boolean ocupado;

    @FXML
    private void initialize() {
        colId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getId()));
        colNombreCompleto.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombreCompleto()));
        colRut.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getRut()));
        colTelefono.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTelefono()));
        colCorreo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCorreo()));
        SortedList<Cliente> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tblClientes.comparatorProperty());
        tblClientes.setItems(ordenados);
        tblClientes.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        txtBuscar.setPromptText("ID, nombre, apellido, RUT, teléfono o correo");
        txtBuscar.textProperty().addListener((obs, antes, ahora) -> filtrar());
        tblClientes.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> actualizarAcciones());
        actualizarAcciones();
    }

    // La lectura inicial se propaga al propietario si falla antes de mostrar V03.
    public void configurar(ClienteRepository repo, ContextoOperacion ctx) {
        if (repository != null) throw new IllegalStateException("La vista ya está configurada.");
        repository = Objects.requireNonNull(repo);
        contexto = Objects.requireNonNull(ctx);
        cargarDatos(null);
    }

    private void filtrar() {
        Cliente seleccionado = seleccionado();
        Integer id = seleccionado == null ? null : seleccionado.getId();
        String criterio = normalizar(txtBuscar.getText());
        filtrados.setPredicate(c -> coincide(c, criterio));
        restaurarSeleccion(id);
        actualizarAcciones();
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : texto.strip().toLowerCase(Locale.ROOT);
    }

    // Búsqueda parcial, sin consultas JDBC; solo el RUT ignora los puntos.
    private static boolean coincide(Cliente c, String criterio) {
        String rut = criterio.replace(".", "");
        return criterio.isEmpty()
                || Integer.toString(c.getId()).contains(criterio)
                || normalizar(c.getNombreCompleto()).contains(criterio)
                || normalizar(c.getNombre()).contains(criterio)
                || normalizar(c.getApellido()).contains(criterio)
                || (!rut.isEmpty() && normalizar(c.getRut()).replace(".", "").contains(rut))
                || c.getTelefono().contains(criterio)
                || normalizar(c.getCorreo()).contains(criterio);
    }

    private Cliente seleccionado() { return tblClientes.getSelectionModel().getSelectedItem(); }

    private void restaurarSeleccion(Integer id) {
        tblClientes.getSelectionModel().clearSelection();
        if (id != null) {
            for (int i = 0; i < tblClientes.getItems().size(); i++) {
                if (tblClientes.getItems().get(i).getId() == id) {
                    tblClientes.getSelectionModel().select(i);
                    break;
                }
            }
        }
    }

    private void cargarDatos(Integer id) {
        datosVigentes = false;
        actualizarAcciones();
        List<Cliente> nuevos = repository.listarTodos();
        clientes.setAll(nuevos);
        datosVigentes = true;
        restaurarSeleccion(id);
        actualizarAcciones();
    }

    private void recargar(Integer id) {
        try {
            cargarDatos(id);
        } catch (RuntimeException fallo) {
            datosVigentes = false;
            actualizarAcciones();
            Dialogos.error(propietario(), "Actualización fallida",
                    "No fue posible actualizar los clientes. Los datos visibles pueden estar desactualizados. "
                    + "Pulse Actualizar para repetir únicamente la lectura.");
        }
    }

    @FXML
    private void actualizarDatos() {
        if (repository == null || ocupado) return;
        Cliente cliente = seleccionado();
        recargar(cliente == null ? null : cliente.getId());
    }

    private void actualizarAcciones() {
        Cliente cliente = seleccionado();
        boolean disponible = repository != null && contexto != null && datosVigentes
                && !ocupado && contexto.puedeEscribir();
        btnNuevo.setDisable(!disponible);
        btnEditar.setDisable(!disponible || cliente == null);
        btnEliminar.setDisable(!disponible || cliente == null);
        btnActualizar.setDisable(repository == null || ocupado);
        btnCerrar.setDisable(ocupado);
        txtBuscar.setDisable(ocupado);
        String estado = cliente == null ? "Sin selección" : "Seleccionado: " + cliente.getNombreCompleto();
        if (repository != null && !datosVigentes) estado += " | Datos desactualizados";
        if (contexto != null && contexto.getIncidencia().isPresent()) estado += " | Incidencia pendiente";
        lblSeleccion.setText(estado);
        tblClientes.setPlaceholder(new Label(clientes.isEmpty()
                ? (datosVigentes ? "No hay clientes registrados." : "Datos no disponibles.")
                : "No se encontraron coincidencias."));
    }

    private boolean permitirEscritura() {
        actualizarAcciones();
        return repository != null && contexto != null && datosVigentes
                && !ocupado && contexto.puedeEscribir();
    }

    @FXML
    private void nuevoCliente() {
        if (permitirEscritura()) abrirFormulario(null);
    }

    @FXML
    private void editarCliente() {
        Cliente cliente = seleccionado();
        if (cliente != null && permitirEscritura()) abrirFormulario(cliente);
    }

    private void abrirFormulario(Cliente cliente) {
        ocupado = true;
        actualizarAcciones();
        ResultadoVentana resultado = ResultadoVentana.CANCELADO;
        Integer id = cliente == null ? null : cliente.getId();
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource(
                    "/cl/duoc/forge/view/cliente-formulario.fxml")));
            Scene escena = new Scene(loader.load());
            ClienteFormularioController controller = loader.getController();
            if (cliente == null) controller.configurarRegistro(repository, contexto);
            else controller.configurarEdicion(repository, contexto, cliente);
            Stage stage = new Stage();
            stage.initOwner(propietario());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle("Forge - PC Solutions");
            stage.setScene(escena);
            // Mantener la ventana dentro del área útil, incluso con escalado.
            Rectangle2D area = Screen.getScreensForRectangle(propietario().getX(), propietario().getY(),
                    propietario().getWidth(), propietario().getHeight()).stream().findFirst()
                    .orElse(Screen.getPrimary()).getVisualBounds();
            stage.setMinWidth(Math.min(460, area.getWidth()));
            stage.setMinHeight(Math.min(440, area.getHeight()));
            stage.setWidth(Math.min(560, area.getWidth()));
            stage.setHeight(Math.min(560, area.getHeight()));
            controller.vincularVentana(stage);
            stage.showAndWait();
            resultado = controller.getResultado();
            if (resultado != ResultadoVentana.CANCELADO) datosVigentes = false;
        } catch (IOException | RuntimeException fallo) {
            Dialogos.error(propietario(), "Formulario no disponible", "No fue posible abrir o completar el formulario.");
            // Una excepción de interfaz no justifica repetir una escritura.
            datosVigentes = false;
        } finally {
            ocupado = false;
            actualizarAcciones();
        }
        if (resultado == ResultadoVentana.CONFIRMADO || resultado == ResultadoVentana.SIN_REGISTRO
                || resultado == ResultadoVentana.INCIERTO || !datosVigentes) {
            recargar(id);
        }
    }

    @FXML
    private void eliminarCliente() {
        Cliente cliente = seleccionado();
        if (cliente == null || !permitirEscritura()) return;
        int id = cliente.getId();
        if (!Dialogos.confirmar(propietario(), "Eliminar cliente",
                "¿Desea eliminar a " + cliente.getNombreCompleto() + "? Esta acción no se puede deshacer.")) return;
        // MySQL y Repository aplican P09-A; no se eliminan encargos en cascada.
        DatosReconciliacion solicitud = new DatosReconciliacion("ELIMINAR_CLIENTE", null, id,
                cliente.getRut(), Map.of());
        if (!contexto.iniciarEscritura()) {
            actualizarAcciones();
            Dialogos.advertir(propietario(), "Escritura no disponible", "Revise la incidencia pendiente.");
            return;
        }
        ocupado = true;
        actualizarAcciones();
        Boolean eliminado = null;
        PersistenciaException error = null;
        ValidacionException validacion = null;
        try {
            eliminado = repository.eliminar(id);
            datosVigentes = false;
        } catch (ResultadoInciertoException fallo) {
            contexto.registrarIncidencia(fallo, solicitud);
            error = fallo;
        } catch (PersistenciaException fallo) {
            if (fallo.getEstado() == PersistenciaException.Estado.REVERSION_NO_CONFIRMADA
                    || fallo.getEstado() == PersistenciaException.Estado.COMMIT_INCIERTO) {
                contexto.registrarIncidencia(fallo, solicitud);
            }
            error = fallo;
        } catch (ValidacionException fallo) {
            validacion = fallo;
        } catch (RuntimeException fallo) {
            error = new PersistenciaException("Resultado no determinado.", fallo,
                    PersistenciaException.Estado.REVERSION_NO_CONFIRMADA);
            contexto.registrarIncidencia(error, solicitud);
        } finally {
            contexto.finalizarEscritura();
            ocupado = false;
            actualizarAcciones();
        }
        // La comunicación y recarga no forman parte de la escritura confirmada.
        if (error != null) {
            if (contexto.getIncidencia().isPresent()) {
                Dialogos.advertir(propietario(), "Resultado incierto",
                        "No fue posible confirmar la eliminación o su reversión. No repita la operación. "
                        + "La incidencia seguirá pendiente al regresar a Encargos.");
                recargar(id);
            } else {
                String prefijo = switch (error.getEstado()) {
                    case NO_INICIADA -> "La escritura no se inició. ";
                    case REVERTIDA -> "La escritura se revirtió. ";
                    default -> "No fue posible completar la operación. ";
                };
                Dialogos.error(propietario(), "Error de persistencia", prefijo + error.getMessage());
            }
        } else if (validacion != null) {
            Dialogos.advertir(propietario(), "Datos incorrectos", validacion.getMessage());
        } else if (eliminado != null) {
            if (eliminado) Dialogos.informar(propietario(), "Cliente eliminado", "La eliminación se confirmó.");
            else Dialogos.advertir(propietario(), "Cliente no disponible", "El cliente ya no existe.");
            recargar(id);
        }
    }

    @FXML
    private void cerrar() {
        if (!ocupado && propietario() != null) propietario().hide();
    }

    private Window propietario() {
        return tblClientes.getScene() == null ? null : tblClientes.getScene().getWindow();
    }
}
