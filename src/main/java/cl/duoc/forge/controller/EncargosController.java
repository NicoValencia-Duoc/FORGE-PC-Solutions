package cl.duoc.forge.controller;

import cl.duoc.forge.model.*;
import cl.duoc.forge.repository.*;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class EncargosController {
    @FXML private TextField txtBuscar;
    @FXML private TableView<Encargo> tblEncargos;
    @FXML private TableColumn<Encargo,String> colCodigo;
    @FXML private TableColumn<Encargo,TipoEncargo> colTipo;
    @FXML private TableColumn<Encargo,String> colCliente;
    @FXML private TableColumn<Encargo,EstadoEncargo> colEstado;
    @FXML private TableColumn<Encargo,Long> colPrecio;
    @FXML private Button btnNuevo;
    @FXML private Button btnClientes;
    @FXML private Button btnActualizar;
    @FXML private Button btnEditar;
    @FXML private Button btnEliminar;
    @FXML private Label lblSeleccion;

    private EncargoRepository encargoRepository;
    private ClienteRepository clienteRepository;
    private ContextoOperacion contexto;
    private List<Encargo> encargos = List.of();
    private final ObservableList<Encargo> visibles = FXCollections.observableArrayList();
    private boolean datosVigentes;
    private boolean ocupado;

    @FXML
    private void initialize() {
        colCodigo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCodigo()));
        colTipo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTipo()));
        colCliente.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCliente().getNombreCompleto()));
        colEstado.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEstado()));
        colPrecio.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().calcularPrecio()));
        // El formato visual no cambia el tipo Long utilizado para ordenar.
        colPrecio.setCellFactory(col -> new TableCell<Encargo,Long>() {
            @Override protected void updateItem(Long monto, boolean vacio) {
                super.updateItem(monto, vacio);
                setText(vacio || monto == null ? null : "$" + NumberFormat.getIntegerInstance(
                        Locale.forLanguageTag("es-CL")).format(monto));
            }
        });
        SortedList<Encargo> ordenados = new SortedList<>(visibles);
        ordenados.comparatorProperty().bind(tblEncargos.comparatorProperty());
        tblEncargos.setItems(ordenados);
        tblEncargos.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        txtBuscar.textProperty().addListener((obs, antes, ahora) -> filtrar(codigoSeleccionado()));
        tblEncargos.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> actualizarAcciones());
        actualizarAcciones();
    }

    public void configurar(EncargoRepository encargosRepo, ClienteRepository clientesRepo, ContextoOperacion ctx) {
        if (encargoRepository != null) throw new IllegalStateException("La vista ya está configurada.");
        encargoRepository = Objects.requireNonNull(encargosRepo);
        clienteRepository = Objects.requireNonNull(clientesRepo);
        contexto = Objects.requireNonNull(ctx);
        recargar(null);
    }

    // ForgeApplication debe invocar este método antes de mostrar V01.
    public void vincularVentana(Stage stage) {
        Objects.requireNonNull(stage);
        // La primera lectura puede fallar antes de que exista una ventana visible.
        if (encargoRepository != null && !datosVigentes) {
            stage.setOnShown(evento -> {
                stage.setOnShown(null);
                Platform.runLater(() -> {
                    if (stage.isShowing() && !datosVigentes) informarFalloLectura();
                });
            });
        }
        stage.setOnCloseRequest(evento -> {
            if (ocupado) evento.consume();
            else if (contexto != null && contexto.getIncidencia().isPresent()
                    && !Dialogos.confirmar(stage, "Incidencia pendiente",
                    "La incidencia se conserva solo en memoria. Al salir se perderá su contexto. "
                            + "Cerrar no confirma ni revierte la operación. ¿Desea salir igualmente?")) {
                evento.consume();
            }
        });
    }

    private Encargo seleccionado() { return tblEncargos.getSelectionModel().getSelectedItem(); }
    private String codigoSeleccionado() {
        Encargo e = seleccionado();
        return e == null ? null : e.getCodigo();
    }

    private void filtrar(String codigo) {
        if (encargoRepository == null) return;
        visibles.setAll(encargoRepository.filtrar(encargos, txtBuscar.getText()));
        tblEncargos.getSelectionModel().clearSelection();
        if (codigo != null) {
            for (int i = 0; i < tblEncargos.getItems().size(); i++) {
                if (codigo.equals(tblEncargos.getItems().get(i).getCodigo())) {
                    tblEncargos.getSelectionModel().select(i);
                    break;
                }
            }
        }
        actualizarAcciones();
    }

    private void recargar(String codigo) {
        datosVigentes = false;
        actualizarAcciones();
        try {
            List<Encargo> nuevos = encargoRepository.listarTodos();
            encargos = List.copyOf(nuevos);
            filtrar(codigo);
            datosVigentes = true;
        } catch (RuntimeException fallo) {
            if (propietario() != null && propietario().isShowing()) informarFalloLectura();
        } finally {
            actualizarAcciones();
        }
    }

    private void informarFalloLectura() {
        Dialogos.error(propietario(), "Actualización fallida",
                "No fue posible actualizar los encargos. Los datos visibles pueden estar desactualizados. "
                        + "Pulse Actualizar para repetir únicamente la lectura.");
    }

    private void actualizarAcciones() {
        boolean configurado = encargoRepository != null && clienteRepository != null && contexto != null;
        boolean disponible = configurado && datosVigentes && !ocupado && contexto.puedeEscribir();
        Encargo e = seleccionado();
        btnNuevo.setDisable(!disponible);
        btnEditar.setDisable(!disponible || e == null);
        btnEliminar.setDisable(!disponible || e == null);
        btnClientes.setDisable(!configurado || ocupado);
        btnActualizar.setDisable(!configurado || ocupado);
        txtBuscar.setDisable(ocupado);
        String estado = e == null ? "Sin selección" : "Seleccionado: " + e.getCodigo();
        if (configurado && !datosVigentes) estado += " | Datos desactualizados";
        if (contexto != null && contexto.getIncidencia().isPresent()) estado += " | Incidencia: pulse Actualizar";
        lblSeleccion.setText(estado);
        tblEncargos.setPlaceholder(new Label(encargos.isEmpty()
                ? (datosVigentes ? "No hay encargos registrados." : "Datos no disponibles.")
                : "No se encontraron coincidencias."));
    }

    private boolean permitirEscritura() {
        actualizarAcciones();
        return encargoRepository != null && contexto != null && datosVigentes && !ocupado && contexto.puedeEscribir();
    }

    @FXML private void nuevoEncargo() {
        if (permitirEscritura()) abrirFormulario(null);
    }
    @FXML private void editarEncargo() {
        Encargo e = seleccionado();
        if (e != null && permitirEscritura()) abrirFormulario(e);
    }

    private void abrirFormulario(Encargo e) {
        String codigo = e == null ? null : e.getCodigo();
        ocupado = true;
        actualizarAcciones();
        ResultadoVentana resultado = ResultadoVentana.CANCELADO;
        try {
            FXMLLoader loader = cargador("encargo-formulario.fxml");
            Scene escena = new Scene(loader.load());
            EncargoFormularioController controller = loader.getController();
            if (e == null) controller.configurarRegistro(encargoRepository, clienteRepository, contexto);
            else controller.configurarEdicion(encargoRepository, clienteRepository, contexto, e);
            Stage stage = secundaria(escena, 760, 700, 600, 500);
            controller.vincularVentana(stage);
            stage.showAndWait();
            resultado = controller.getResultado();
            if (resultado != ResultadoVentana.CANCELADO) datosVigentes = false;
        } catch (IOException | RuntimeException fallo) {
            datosVigentes = false;
            Dialogos.error(propietario(), "Formulario no disponible", "No fue posible abrir o completar el formulario.");
        } finally {
            ocupado = false;
            actualizarAcciones();
        }
        if (resultado != ResultadoVentana.CANCELADO || !datosVigentes) recargar(codigo);
        revisarSiPendiente();
    }

    @FXML private void gestionarClientes() {
        if (clienteRepository == null || ocupado) return;
        String codigo = codigoSeleccionado();
        ocupado = true;
        actualizarAcciones();
        try {
            FXMLLoader loader = cargador("clientes.fxml");
            Scene escena = new Scene(loader.load());
            ClientesController controller = loader.getController();
            controller.configurar(clienteRepository, contexto);
            Stage stage = secundaria(escena, 1000, 620, 760, 450);
            stage.showAndWait();
        } catch (IOException | RuntimeException fallo) {
            Dialogos.error(propietario(), "Clientes no disponibles", "No fue posible abrir o completar la gestión de clientes.");
        } finally {
            ocupado = false;
            actualizarAcciones();
        }
        // Un cliente editado puede cambiar los datos mostrados en los encargos.
        recargar(codigo);
        revisarSiPendiente();
    }

    private FXMLLoader cargador(String archivo) {
        return new FXMLLoader(Objects.requireNonNull(getClass().getResource("/cl/duoc/forge/view/" + archivo)));
    }
    private Stage secundaria(Scene escena, double ancho, double alto, double minAncho, double minAlto) {
        Window owner = propietario();
        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Forge - PC Solutions");
        stage.setScene(escena);
        Rectangle2D area = Screen.getScreensForRectangle(owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight())
                .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
        stage.setMinWidth(Math.min(minAncho, area.getWidth()));
        stage.setMinHeight(Math.min(minAlto, area.getHeight()));
        stage.setWidth(Math.min(ancho, area.getWidth()));
        stage.setHeight(Math.min(alto, area.getHeight()));
        return stage;
    }

    @FXML private void eliminarEncargo() {
        Encargo e = seleccionado();
        if (e == null || !permitirEscritura()) return;
        String codigo = e.getCodigo();
        if (!Dialogos.confirmar(propietario(), "Eliminar encargo", "¿Desea eliminar el encargo " + codigo
                + "? Esta acción no se puede deshacer.")) return;
        DatosReconciliacion solicitud = new DatosReconciliacion("ELIMINAR_ENCARGO", codigo,
                e.getCliente().getId(), e.getCliente().getRut(), Map.of());
        if (!contexto.iniciarEscritura()) return;
        ocupado = true;
        actualizarAcciones();
        Boolean eliminado = null;
        PersistenciaException error = null;
        ValidacionException validacion = null;
        try {
            eliminado = encargoRepository.eliminar(codigo);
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
        // Las alertas y lecturas posteriores no forman parte de la escritura.
        if (contexto.getIncidencia().isPresent()) {
            recargar(codigo);
            revisarSiPendiente();
        } else if (error != null) {
            String mensaje = switch (error.getEstado()) {
                case NO_INICIADA -> "La escritura no se inició. ";
                case REVERTIDA -> "La escritura se revirtió. ";
                default -> "No fue posible completar la operación. ";
            };
            Dialogos.error(propietario(), "Error de persistencia", mensaje + error.getMessage());
        } else if (validacion != null) {
            Dialogos.advertir(propietario(), "Datos incorrectos", validacion.getMessage());
        } else if (eliminado != null) {
            if (eliminado) Dialogos.informar(propietario(), "Encargo eliminado", "La eliminación se confirmó.");
            else Dialogos.advertir(propietario(), "Encargo no disponible", "El encargo ya no existe.");
            recargar(codigo);
        }
    }

    @FXML private void actualizarDatos() {
        if (encargoRepository == null || ocupado) return;
        recargar(codigoSeleccionado());
        revisarSiPendiente();
    }

    // RI01: consulta de solo lectura. Una coincidencia no prueba el COMMIT.
    private void revisarSiPendiente() {
        if (contexto == null || ocupado || propietario() == null) return;
        contexto.getIncidencia().ifPresent(this::revisarIncidencia);
    }

    private void revisarIncidencia(ContextoOperacion.Incidencia incidencia) {
        String observacion;
        boolean lecturaCorrecta;
        ocupado = true;
        actualizarAcciones();
        try {
            try {
                observacion = consultarIncidencia(incidencia.datos());
                lecturaCorrecta = true;
            } catch (RuntimeException fallo) {
                observacion = "No fue posible completar la consulta. La incidencia sigue sin resolverse.";
                lecturaCorrecta = false;
            }
            Dialog<String> dialogo = new Dialog<>();
            dialogo.initOwner(propietario());
            dialogo.initModality(Modality.WINDOW_MODAL);
            dialogo.setTitle("Revisión de resultado incierto");
            dialogo.setHeaderText("Operación: " + incidencia.datos().operacion());
            dialogo.getDialogPane().getStylesheets().add(Objects.requireNonNull(getClass().getResource(
                    "/cl/duoc/forge/css/forge.css")).toExternalForm());
            // Mostrar identidad y diferencias sin registrar datos personales en archivos.
            TextArea detalle = new TextArea(identidadIncidencia(incidencia.datos()) + "\n\n" + observacion
                    + "\n\nLa lectura refleja el estado actual, no demuestra el resultado original. "
                    + "No se repetirá ninguna escritura. Mantenga el bloqueo si no tiene una verificación independiente.");
            detalle.setEditable(false);
            detalle.setWrapText(true);
            detalle.setPrefRowCount(8);
            TextArea justificacion = new TextArea();
            justificacion.setPromptText("Justificación de la resolución manual");
            justificacion.setPrefRowCount(3);
            CheckBox verificada = new CheckBox("He verificado la incidencia por medios independientes.");
            verificada.setWrapText(true);
            ButtonType resolver = new ButtonType("Resolver manualmente", ButtonBar.ButtonData.OK_DONE);
            ButtonType cerrar = new ButtonType("Mantener bloqueo", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialogo.getDialogPane().setContent(new VBox(10, detalle, verificada, justificacion));
            dialogo.getDialogPane().setPrefWidth(520);
            dialogo.getDialogPane().getButtonTypes().setAll(resolver, cerrar);
            Button boton = (Button) dialogo.getDialogPane().lookupButton(resolver);
            boton.setDefaultButton(false);
            ((Button) dialogo.getDialogPane().lookupButton(cerrar)).setDefaultButton(true);
            boton.setDisable(true);
            final boolean lecturaDisponible = lecturaCorrecta;
            Runnable habilitar = () -> boton.setDisable(!lecturaDisponible || !verificada.isSelected()
                    || justificacion.getText().isBlank());
            verificada.selectedProperty().addListener((obs, antes, ahora) -> habilitar.run());
            justificacion.textProperty().addListener((obs, antes, ahora) -> habilitar.run());
            dialogo.setResultConverter(b -> b == resolver && !boton.isDisabled() ? justificacion.getText().strip() : null);
            Optional<String> resolucion = dialogo.showAndWait();
            if (resolucion.isPresent() && Dialogos.confirmar(propietario(), "Confirmar revisión manual",
                    "Se levantará el bloqueo local. FORGE no puede certificar el COMMIT original. ¿Continuar?")) {
                contexto.liberarTrasRevision(incidencia, resolucion.get());
                recargar(codigoSeleccionado());
            }
        } finally {
            ocupado = false;
            actualizarAcciones();
        }
    }

    private String consultarIncidencia(DatosReconciliacion d) {
        return switch (d.operacion()) {
            case "REGISTRAR_CLIENTE", "ACTUALIZAR_CLIENTE", "ELIMINAR_CLIENTE" -> revisarCliente(d);
            case "REGISTRAR_ENCARGO", "ACTUALIZAR_ENCARGO", "ELIMINAR_ENCARGO" -> revisarEncargo(d);
            default -> throw new IllegalArgumentException("Operación no reconocida.");
        };
    }

    private String revisarCliente(DatosReconciliacion d) {
        if (d.clienteId() == null && d.rut() == null) throw new IllegalArgumentException("Identidad no disponible.");
        Optional<Cliente> porId = d.clienteId() == null ? Optional.empty() : clienteRepository.buscarPorId(d.clienteId());
        Optional<Cliente> porRut = d.rut() == null ? Optional.empty() : clienteRepository.buscarPorRut(d.rut());
        Optional<Cliente> encontrado = d.clienteId() == null ? porRut : porId;
        if (encontrado.isEmpty()) return porRut.isPresent()
                ? "No se encontró el ID esperado; existe otro registro con el RUT (ID observado: " + porRut.get().getId() + ")."
                : "No se encontró el cliente con la identidad disponible. La ausencia no prueba reversión.";
        Cliente c = encontrado.get();
        if (d.operacion().equals("ELIMINAR_CLIENTE")) return "El cliente sigue presente en la consulta (ID observado: " + c.getId() + ").";
        boolean coincide = (d.rut() == null || d.rut().equals(c.getRut()))
                && (d.rut() == null || porRut.filter(r -> r.getId() == c.getId()).isPresent())
                && coinciden(d.datosEnviados(), datosCliente(c, ""));
        if (coincide) return "Cliente con datos compatibles con los enviados. ID observado: " + c.getId();
        String identidad = "";
        if (d.rut() != null && !d.rut().equals(c.getRut())) identidad += "\n- RUT diferente (valor omitido).";
        if (d.rut() != null && porRut.filter(r -> r.getId() == c.getId()).isEmpty()) {
            identidad += "\n- La búsqueda por RUT no confirma el mismo ID.";
        }
        return "Cliente encontrado con diferencias respecto de los datos enviados. ID observado: " + c.getId() + identidad
                + diferencias(d.datosEnviados(), datosCliente(c, ""));
    }

    private String revisarEncargo(DatosReconciliacion d) {
        if (d.codigo() == null) {
            Integer id = d.clienteId();
            if (id == null && d.rut() != null) id = clienteRepository.buscarPorRut(d.rut()).map(Cliente::getId).orElse(null);
            if (id == null) {
                if (d.rut() == null) throw new IllegalArgumentException("Identidad no disponible.");
                return "No se encontró el cliente por RUT; sin código no se puede individualizar el encargo.";
            }
            int cantidad = encargoRepository.listarPorCliente(id).size();
            return "Se encontraron " + cantidad + " encargos del cliente ID " + id
                    + ", pero sin código no se puede individualizar la operación.";
        }
        Optional<Encargo> encontrado = encargoRepository.buscarPorCodigo(d.codigo());
        String adicional = "";
        if (d.datosEnviados().containsKey("cliente_nombre")) {
            Optional<Cliente> c = d.clienteId() != null ? clienteRepository.buscarPorId(d.clienteId())
                    : d.rut() != null ? clienteRepository.buscarPorRut(d.rut()) : Optional.empty();
            adicional = c.isPresent() ? " El cliente del registro conjunto también aparece en una consulta separada."
                    : " No se encontró el cliente del registro conjunto en la consulta separada.";
            if (c.isPresent()) {
                Cliente actual = c.get();
                boolean identidad = (d.rut() == null || d.rut().equals(actual.getRut()));
                Map<String,String> campos = datosCliente(actual, "cliente_");
                boolean compatibles = d.datosEnviados().entrySet().stream().filter(x -> x.getKey().startsWith("cliente_"))
                        .allMatch(x -> x.getValue().equals(campos.get(x.getKey())));
                if (!identidad || !compatibles) {
                    adicional += " Los datos del cliente presentan diferencias.";
                    if (!identidad) adicional += "\n- RUT diferente (valor omitido).";
                    Map<String,String> enviadosCliente = new HashMap<>();
                    d.datosEnviados().forEach((clave, valor) -> {
                        if (clave.startsWith("cliente_")) enviadosCliente.put(clave, valor);
                    });
                    adicional += diferencias(enviadosCliente, campos);
                }
            }
        }
        if (encontrado.isEmpty()) return "No se encontró el código del encargo. Su ausencia no prueba el resultado original." + adicional;
        Encargo e = encontrado.get();
        if (d.operacion().equals("ELIMINAR_ENCARGO")) return "El encargo sigue presente en la consulta.";
        boolean coincide = (d.clienteId() == null || d.clienteId() == e.getCliente().getId())
                && (d.rut() == null || d.rut().equals(e.getCliente().getRut()))
                && coinciden(d.datosEnviados(), datosEncargo(e));
        if (coincide) return "Encargo con datos compatibles con los enviados." + adicional;
        String identidad = "";
        if (d.clienteId() != null && d.clienteId() != e.getCliente().getId()) {
            identidad += "\n- ID cliente: esperado " + d.clienteId() + "; observado " + e.getCliente().getId();
        }
        if (d.rut() != null && !d.rut().equals(e.getCliente().getRut())) identidad += "\n- RUT asociado diferente (valor omitido).";
        return "Encargo encontrado con diferencias respecto de los datos enviados." + identidad
                + diferencias(d.datosEnviados(), datosEncargo(e)) + adicional;
    }

    private static String identidadIncidencia(DatosReconciliacion d) {
        String codigo = d.codigo() == null ? "No disponible" : d.codigo();
        String id = d.clienteId() == null ? "No disponible" : d.clienteId().toString();
        String rut = d.rut() == null ? "No disponible"
                : d.rut().length() <= 3 ? "…" : "…" + d.rut().substring(d.rut().length() - 3);
        return "Código candidato: " + codigo + "\nID cliente: " + id + "\nRUT (parcial): " + rut;
    }

    // Los campos personales y el procesador libre se identifican, pero no se reproducen.
    private static String diferencias(Map<String,String> enviados, Map<String,String> actuales) {
        Set<String> visibles = Set.of("tipo", "ram", "almacenamiento", "costo_base", "estado",
                "resolucion", "gama_grafica", "carga_trabajo", "memoria_ecc", "cantidad_monitores", "wifi");
        StringBuilder detalle = new StringBuilder();
        enviados.keySet().stream().sorted().forEach(clave -> {
            String esperado = enviados.get(clave);
            String observado = actuales.get(clave);
            if (!Objects.equals(esperado, observado)) {
                detalle.append("\n- ").append(clave.replace('_', ' ')).append(": ");
                if (observado == null) detalle.append("atributo no disponible en la lectura");
                else if (visibles.contains(clave)) detalle.append("esperado ").append(esperado)
                        .append("; observado ").append(observado);
                else detalle.append("valor diferente (omitido por privacidad)");
            }
        });
        if (enviados.isEmpty()) detalle.append("\nNo hay atributos enviados para comparar.");
        return detalle.toString();
    }

    // Comparar todos los atributos enviados, incluidos los específicos, no solo el precio.
    private static boolean coinciden(Map<String,String> enviados, Map<String,String> actuales) {
        return !enviados.isEmpty() && enviados.entrySet().stream().allMatch(x -> x.getValue().equals(actuales.get(x.getKey())));
    }
    private static Map<String,String> datosCliente(Cliente c, String prefijo) {
        return Map.of(prefijo + "nombre", c.getNombre(), prefijo + "apellido", c.getApellido(),
                prefijo + "correo", c.getCorreo(), prefijo + "telefono", c.getTelefono(),
                prefijo + "direccion", c.getDireccion(), prefijo + "fecha_registro", c.getFechaRegistro().toString());
    }
    private static Map<String,String> datosEncargo(Encargo e) {
        Map<String,String> datos = new HashMap<>(datosCliente(e.getCliente(), "cliente_"));
        datos.put("tipo", e.getTipo().name());
        datos.put("procesador", e.getProcesador());
        datos.put("ram", Integer.toString(e.getRam()));
        datos.put("almacenamiento", Integer.toString(e.getAlmacenamiento()));
        datos.put("costo_base", Long.toString(e.getCostoBase()));
        datos.put("estado", e.getEstado().name());
        switch (e) {
            case EncargoGaming g -> { datos.put("resolucion", g.getResolucion().name()); datos.put("gama_grafica", g.getGamaGrafica().name()); }
            case EncargoWorkstation w -> { datos.put("carga_trabajo", w.getCargaTrabajo().name()); datos.put("memoria_ecc", w.isMemoriaECC() ? "1" : "0"); }
            case EncargoOffice o -> { datos.put("cantidad_monitores", Integer.toString(o.getCantidadMonitores())); datos.put("wifi", o.isWifi() ? "1" : "0"); }
            default -> { }
        }
        return datos;
    }

    private Window propietario() {
        return tblEncargos.getScene() == null ? null : tblEncargos.getScene().getWindow();
    }
}