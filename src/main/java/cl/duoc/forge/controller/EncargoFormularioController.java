package cl.duoc.forge.controller;

import cl.duoc.forge.model.*;
import cl.duoc.forge.repository.*;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.StringConverter;

public final class EncargoFormularioController {
    @FXML private Label lblTitulo;
    @FXML private TextField txtCodigo;
    @FXML private ComboBox<Cliente> cmbCliente;
    @FXML private Button btnNuevoCliente;
    @FXML private ComboBox<TipoEncargo> cmbTipo;
    @FXML private TextField txtProcesador;
    @FXML private ComboBox<Integer> cmbRam;
    @FXML private ComboBox<Integer> cmbAlmacenamiento;
    @FXML private TextField txtCostoBase;
    @FXML private ComboBox<EstadoEncargo> cmbEstado;
    @FXML private GridPane pnlGaming;
    @FXML private ComboBox<Resolucion> cmbResolucion;
    @FXML private ComboBox<GamaGrafica> cmbGamaGrafica;
    @FXML private GridPane pnlWorkstation;
    @FXML private ComboBox<CargaTrabajo> cmbCargaTrabajo;
    @FXML private CheckBox chkMemoriaECC;
    @FXML private GridPane pnlOffice;
    @FXML private ComboBox<Integer> cmbCantidadMonitores;
    @FXML private CheckBox chkWifi;
    @FXML private Label lblPrecio;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;

    private enum Modo { REGISTRO, EDICION }
    private Modo modo;
    private EncargoRepository encargoRepository;
    private ClienteRepository clienteRepository;
    private ContextoOperacion contexto;
    private Stage ventana;
    private String codigoOriginal;
    private TipoEncargo tipoOriginal;
    private Cliente clienteTransitorio;
    private List<Object> datosIniciales;
    private Control campoInvalido;
    private ResultadoVentana resultado = ResultadoVentana.CANCELADO;

    @FXML
    private void initialize() {
        txtCodigo.setEditable(false);
        cmbTipo.getItems().setAll(TipoEncargo.values());
        cmbEstado.getItems().setAll(EstadoEncargo.values());
        cmbRam.getItems().setAll(8, 16, 32, 64, 128);
        cmbAlmacenamiento.getItems().setAll(256, 512, 1024, 2048, 4096);
        cmbResolucion.getItems().setAll(Resolucion.values());
        cmbGamaGrafica.getItems().setAll(GamaGrafica.values());
        cmbCargaTrabajo.getItems().setAll(CargaTrabajo.values());
        cmbCantidadMonitores.getItems().setAll(1, 2, 3);
        cmbCliente.setConverter(new StringConverter<Cliente>() {
            @Override public String toString(Cliente cliente) {
                if (cliente == null) return "";
                return cliente.getNombreCompleto() + " — " + cliente.getRut()
                        + (cliente.getId() == 0 ? " (pendiente de registro)" : "");
            }
            @Override public Cliente fromString(String texto) { return null; }
        });
        // Los cambios de campos solo actualizan la vista previa; nunca guardan.
        cmbTipo.valueProperty().addListener((obs, anterior, actual) -> {
            actualizarPaneles();
            actualizarPrecio();
        });
        ChangeListener<Object> cambio = (obs, anterior, actual) -> actualizarPrecio();
        cmbCliente.valueProperty().addListener(cambio);
        txtProcesador.textProperty().addListener(cambio);
        cmbRam.valueProperty().addListener(cambio);
        cmbAlmacenamiento.valueProperty().addListener(cambio);
        txtCostoBase.textProperty().addListener(cambio);
        cmbEstado.valueProperty().addListener(cambio);
        cmbResolucion.valueProperty().addListener(cambio);
        cmbGamaGrafica.valueProperty().addListener(cambio);
        cmbCargaTrabajo.valueProperty().addListener(cambio);
        chkMemoriaECC.selectedProperty().addListener(cambio);
        cmbCantidadMonitores.valueProperty().addListener(cambio);
        chkWifi.selectedProperty().addListener(cambio);
        actualizarPaneles();
        actualizarAcciones();
    }

    public void configurarRegistro(EncargoRepository encargos, ClienteRepository clientes,
                                   ContextoOperacion contexto) {
        configurar(Modo.REGISTRO, encargos, clientes, contexto, null);
    }

    public void configurarEdicion(EncargoRepository encargos, ClienteRepository clientes,
                                  ContextoOperacion contexto, Encargo encargo) {
        Objects.requireNonNull(encargo);
        Validador.validarCodigo(encargo.getCodigo());
        configurar(Modo.EDICION, encargos, clientes, contexto, encargo);
    }

    private void configurar(Modo nuevoModo, EncargoRepository encargos, ClienteRepository clientes,
                            ContextoOperacion ctx, Encargo encargo) {
        if (modo != null) throw new IllegalStateException("El formulario ya está configurado.");
        encargoRepository = Objects.requireNonNull(encargos);
        clienteRepository = Objects.requireNonNull(clientes);
        contexto = Objects.requireNonNull(ctx);
        // Si falla la lectura inicial, el propietario informa el fallo y no abre V02.
        List<Cliente> disponibles = clienteRepository.listarTodos();
        modo = nuevoModo;
        cmbCliente.getItems().setAll(disponibles);
        cmbEstado.setValue(EstadoEncargo.SOLICITADO);
        cmbEstado.setDisable(modo == Modo.REGISTRO);
        cmbTipo.setDisable(modo == Modo.EDICION);
        lblTitulo.setText(modo == Modo.EDICION ? "Editar encargo" : "Nuevo encargo");
        btnGuardar.setText(modo == Modo.EDICION ? "Guardar cambios" : "Registrar");
        if (encargo != null) cargarDatos(encargo);
        datosIniciales = datosFormulario();
        actualizarPaneles();
        actualizarPrecio();
        actualizarAcciones();
    }

    private void cargarDatos(Encargo encargo) {
        // Precargar valores, sin modificar el encargo seleccionado.
        codigoOriginal = encargo.getCodigo();
        tipoOriginal = encargo.getTipo();
        txtCodigo.setText(codigoOriginal);
        cmbCliente.setValue(cmbCliente.getItems().stream()
                .filter(c -> c.getId() == encargo.getCliente().getId()).findFirst().orElse(null));
        cmbTipo.setValue(tipoOriginal);
        txtProcesador.setText(encargo.getProcesador());
        cmbRam.setValue(encargo.getRam());
        cmbAlmacenamiento.setValue(encargo.getAlmacenamiento());
        txtCostoBase.setText(Long.toString(encargo.getCostoBase()));
        cmbEstado.setValue(encargo.getEstado());
        switch (encargo) {
            case EncargoGaming g -> {
                cmbResolucion.setValue(g.getResolucion());
                cmbGamaGrafica.setValue(g.getGamaGrafica());
            }
            case EncargoWorkstation w -> {
                cmbCargaTrabajo.setValue(w.getCargaTrabajo());
                chkMemoriaECC.setSelected(w.isMemoriaECC());
            }
            case EncargoOffice o -> {
                cmbCantidadMonitores.setValue(o.getCantidadMonitores());
                chkWifi.setSelected(o.isWifi());
            }
            default -> throw new ValidacionException("Subtipo no admitido.");
        }
    }

    public void vincularVentana(Stage stage) {
        Objects.requireNonNull(stage);
        if (modo == null || ventana != null || btnGuardar.getScene() == null
                || btnGuardar.getScene().getWindow() != stage) {
            throw new IllegalStateException("Configure el formulario y su ventana antes de vincularlo.");
        }
        ventana = stage;
        ventana.setOnCloseRequest(evento -> {
            if (!solicitarCierre()) evento.consume();
        });
        actualizarAcciones();
    }

    public ResultadoVentana getResultado() { return resultado; }

    private void actualizarPaneles() {
        TipoEncargo tipo = cmbTipo.getValue();
        activarPanel(pnlGaming, tipo == TipoEncargo.GAMING);
        activarPanel(pnlWorkstation, tipo == TipoEncargo.WORKSTATION);
        activarPanel(pnlOffice, tipo == TipoEncargo.OFFICE);
    }

    private void activarPanel(GridPane panel, boolean activo) {
        panel.setVisible(activo);
        panel.setManaged(activo);
        panel.setDisable(!activo);
    }

    private <T> T seleccionar(ComboBox<T> campo, String nombre) {
        campoInvalido = campo;
        T valor = campo.getValue();
        Validador.validarNoNulo(valor, nombre);
        if (!campo.getItems().contains(valor)) throw new ValidacionException("Seleccione " + nombre + " válido.");
        campoInvalido = null;
        return valor;
    }

    private long leerCosto() {
        campoInvalido = txtCostoBase;
        String texto = txtCostoBase.getText();
        if (texto == null || !texto.strip().matches("[0-9]+")) {
            throw new ValidacionException("Ingrese un costo base entero, sin separadores.");
        }
        long costo;
        try { costo = Long.parseLong(texto.strip()); }
        catch (NumberFormatException fallo) { throw new ValidacionException("Ingrese un costo base válido."); }
        Validador.validarRango(costo, 100_000L, 10_000_000L, "costo base");
        campoInvalido = null;
        return costo;
    }

    private Encargo construirEncargo() {
        Cliente cliente = seleccionar(cmbCliente, "cliente");
        if (cliente.getId() == 0 && (modo == Modo.EDICION || cliente != clienteTransitorio)) {
            campoInvalido = cmbCliente;
            throw new ValidacionException("Seleccione un cliente registrado o un cliente nuevo válido.");
        }
        TipoEncargo tipo = seleccionar(cmbTipo, "tipo de encargo");
        if (modo == Modo.EDICION && tipo != tipoOriginal) {
            campoInvalido = cmbTipo;
            throw new ValidacionException("No se puede modificar el tipo de encargo.");
        }
        campoInvalido = txtProcesador;
        String procesador = Validador.validarTexto(txtProcesador.getText(), "procesador", 100);
        int ram = seleccionar(cmbRam, "RAM");
        int almacenamiento = seleccionar(cmbAlmacenamiento, "almacenamiento");
        long costo = leerCosto();
        EstadoEncargo estado = modo == Modo.EDICION ? seleccionar(cmbEstado, "estado") : EstadoEncargo.SOLICITADO;
        // Construir solo el subtipo activo, reutilizando los constructores del modelo.
        Encargo encargo = switch (tipo) {
            case GAMING -> {
                Resolucion resolucion = seleccionar(cmbResolucion, "resolución");
                GamaGrafica gama = seleccionar(cmbGamaGrafica, "gama gráfica");
                yield modo == Modo.REGISTRO
                        ? new EncargoGaming(cliente, procesador, ram, almacenamiento, costo, resolucion, gama)
                        : new EncargoGaming(codigoOriginal, cliente, procesador, ram, almacenamiento, costo, estado, resolucion, gama);
            }
            case WORKSTATION -> {
                CargaTrabajo carga = seleccionar(cmbCargaTrabajo, "carga de trabajo");
                yield modo == Modo.REGISTRO
                        ? new EncargoWorkstation(cliente, procesador, ram, almacenamiento, costo, carga, chkMemoriaECC.isSelected())
                        : new EncargoWorkstation(codigoOriginal, cliente, procesador, ram, almacenamiento, costo, estado, carga, chkMemoriaECC.isSelected());
            }
            case OFFICE -> {
                int monitores = seleccionar(cmbCantidadMonitores, "cantidad de monitores");
                yield modo == Modo.REGISTRO
                        ? new EncargoOffice(cliente, procesador, ram, almacenamiento, costo, monitores, chkWifi.isSelected())
                        : new EncargoOffice(codigoOriginal, cliente, procesador, ram, almacenamiento, costo, estado, monitores, chkWifi.isSelected());
            }
        };
        campoInvalido = null;
        return encargo;
    }

    private void actualizarPrecio() {
        if (modo == null) return;
        try {
            long precio = construirEncargo().calcularPrecio();
            lblPrecio.setText("$" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(precio));
        } catch (ValidacionException fallo) {
            lblPrecio.setText("—");
        } finally {
            campoInvalido = null;
        }
    }

    @FXML
    private void nuevoCliente() {
        if (modo != Modo.REGISTRO || ventana == null || resultado != ResultadoVentana.CANCELADO
                || !contexto.puedeEscribir()) return;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/cl/duoc/forge/view/cliente-formulario.fxml"));
            Scene escena = new Scene(loader.load());
            ClienteFormularioController controller = loader.getController();
            controller.configurarTransitorio();
            Stage stage = new Stage();
            stage.initOwner(ventana);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle("Forge - PC Solutions");
            stage.setScene(escena);
            Rectangle2D area = Screen.getScreensForRectangle(ventana.getX(), ventana.getY(),
                            ventana.getWidth(), ventana.getHeight()).stream().findFirst()
                    .orElse(Screen.getPrimary()).getVisualBounds();
            stage.setMinWidth(Math.min(460, area.getWidth()));
            stage.setMinHeight(Math.min(440, area.getHeight()));
            stage.setWidth(Math.min(560, area.getWidth()));
            stage.setHeight(Math.min(560, area.getHeight()));
            controller.vincularVentana(stage);
            stage.showAndWait();
            if (controller.getResultado() == ResultadoVentana.CLIENTE_TRANSITORIO) {
                Cliente nuevo = controller.getClienteTransitorio();
                if (clienteTransitorio != null) cmbCliente.getItems().remove(clienteTransitorio);
                clienteTransitorio = nuevo;
                cmbCliente.getItems().add(nuevo);
                cmbCliente.setValue(nuevo);
            }
        } catch (IOException | RuntimeException fallo) {
            Dialogos.error(ventana, "Error de formulario", "No fue posible abrir o recuperar el formulario de cliente.");
        }
    }

    @FXML
    private void guardarEncargo() {
        if (modo == null || ventana == null || resultado != ResultadoVentana.CANCELADO) return;
        if (!contexto.puedeEscribir()) {
            actualizarAcciones();
            Dialogos.advertir(ventana, "Escritura no disponible", "Revise la operación pendiente.");
            return;
        }
        Encargo encargo;
        campoInvalido = null;
        try { encargo = construirEncargo(); }
        catch (ValidacionException fallo) {
            Control campo = campoInvalido;
            Dialogos.advertir(ventana, "Datos incorrectos", fallo.getMessage());
            if (campo != null) campo.requestFocus();
            return;
        }
        guardarPersistente(encargo);
    }

    private void guardarPersistente(Encargo encargo) {
        DatosReconciliacion solicitud = instantanea(encargo);
        if (!contexto.iniciarEscritura()) {
            actualizarAcciones();
            Dialogos.advertir(ventana, "Escritura no disponible", "Revise la operación pendiente.");
            return;
        }
        actualizarAcciones();
        PersistenciaException falloPersistencia = null;
        ValidacionException falloValidacion = null;
        try {
            boolean confirmado;
            if (modo == Modo.REGISTRO) {
                encargoRepository.registrar(encargo);
                confirmado = true;
            } else {
                confirmado = encargoRepository.actualizar(encargo);
            }
            resultado = confirmado ? ResultadoVentana.CONFIRMADO : ResultadoVentana.SIN_REGISTRO;
        } catch (ResultadoInciertoException fallo) {
            contexto.registrarIncidencia(fallo, solicitud);
            resultado = ResultadoVentana.INCIERTO;
            falloPersistencia = fallo;
        } catch (PersistenciaException fallo) {
            if (fallo.getEstado() == PersistenciaException.Estado.REVERSION_NO_CONFIRMADA
                    || fallo.getEstado() == PersistenciaException.Estado.COMMIT_INCIERTO) {
                contexto.registrarIncidencia(fallo, solicitud);
                resultado = ResultadoVentana.INCIERTO;
            }
            falloPersistencia = fallo;
        } catch (ValidacionException fallo) {
            falloValidacion = fallo;
        } catch (RuntimeException fallo) {
            // Categoría conservadora: no demuestra que se haya intentado un rollback.
            falloPersistencia = new PersistenciaException("Resultado no determinado.", fallo,
                    PersistenciaException.Estado.REVERSION_NO_CONFIRMADA);
            contexto.registrarIncidencia(falloPersistencia, solicitud);
            resultado = ResultadoVentana.INCIERTO;
        } finally {
            contexto.finalizarEscritura();
            actualizarAcciones();
        }
        // Los diálogos no forman parte de la transacción.
        if (falloPersistencia != null) comunicarFallo(falloPersistencia);
        else if (falloValidacion != null) {
            Dialogos.advertir(ventana, "Datos incorrectos", falloValidacion.getMessage());
            cmbCliente.requestFocus();
        } else if (resultado == ResultadoVentana.SIN_REGISTRO) {
            Dialogos.advertir(ventana, "Encargo no disponible", "El encargo ya no existe. Actualice los registros.");
            ventana.hide();
        } else if (resultado == ResultadoVentana.CONFIRMADO) {
            Dialogos.informar(ventana, "Operación completada", "El encargo se guardó correctamente.");
            ventana.hide();
        }
    }

    // Instantánea previa, con los mismos nombres de campos que Repository.
    private DatosReconciliacion instantanea(Encargo encargo) {
        Map<String, String> datos = new HashMap<>();
        datos.put("tipo", encargo.getTipo().name());
        datos.put("procesador", encargo.getProcesador());
        datos.put("ram", Integer.toString(encargo.getRam()));
        datos.put("almacenamiento", Integer.toString(encargo.getAlmacenamiento()));
        datos.put("costo_base", Long.toString(encargo.getCostoBase()));
        datos.put("estado", encargo.getEstado().name());
        switch (encargo) {
            case EncargoGaming g -> {
                datos.put("resolucion", g.getResolucion().name());
                datos.put("gama_grafica", g.getGamaGrafica().name());
            }
            case EncargoWorkstation w -> {
                datos.put("carga_trabajo", w.getCargaTrabajo().name());
                datos.put("memoria_ecc", w.isMemoriaECC() ? "1" : "0");
            }
            case EncargoOffice o -> {
                datos.put("cantidad_monitores", Integer.toString(o.getCantidadMonitores()));
                datos.put("wifi", o.isWifi() ? "1" : "0");
            }
            default -> throw new ValidacionException("Subtipo no admitido.");
        }
        Cliente cliente = encargo.getCliente();
        if (cliente.getId() == 0) {
            datos.put("cliente_nombre", cliente.getNombre());
            datos.put("cliente_apellido", cliente.getApellido());
            datos.put("cliente_correo", cliente.getCorreo());
            datos.put("cliente_telefono", cliente.getTelefono());
            datos.put("cliente_direccion", cliente.getDireccion());
            datos.put("cliente_fecha_registro", cliente.getFechaRegistro().toString());
        }
        return new DatosReconciliacion(modo == Modo.REGISTRO ? "REGISTRAR_ENCARGO" : "ACTUALIZAR_ENCARGO",
                encargo.getCodigo(), cliente.getId() == 0 ? null : cliente.getId(), cliente.getRut(), datos);
    }

    private void comunicarFallo(PersistenciaException fallo) {
        if (resultado == ResultadoVentana.INCIERTO) {
            lblTitulo.setText("Resultado incierto — cierre para revisar");
            Dialogos.advertir(ventana, "Resultado incierto",
                    "No fue posible confirmar la operación o su reversión. No vuelva a guardar. "
                            + "La incidencia se conserva al cerrar el formulario.");
        } else {
            String mensaje = switch (fallo.getEstado()) {
                case NO_INICIADA -> "La escritura no se inició. ";
                case REVERTIDA -> "La escritura se revirtió. ";
                default -> "No fue posible completar la operación. ";
            };
            Dialogos.error(ventana, "Error de persistencia", mensaje + fallo.getMessage());
        }
    }

    private void actualizarAcciones() {
        boolean disponible = modo != null && ventana != null && resultado == ResultadoVentana.CANCELADO
                && contexto.puedeEscribir();
        btnGuardar.setDisable(!disponible);
        btnNuevoCliente.setDisable(!disponible || modo != Modo.REGISTRO);
    }

    private List<Object> datosFormulario() {
        // Arrays.asList admite selecciones aún vacías.
        Cliente cliente = cmbCliente.getValue();
        return Arrays.asList(cliente == null ? null : cliente.getId(),
                cliente != null && cliente.getId() == 0 ? cliente : null,
                cmbTipo.getValue(), txtProcesador.getText(), cmbRam.getValue(), cmbAlmacenamiento.getValue(),
                txtCostoBase.getText(), cmbEstado.getValue(), cmbResolucion.getValue(), cmbGamaGrafica.getValue(),
                cmbCargaTrabajo.getValue(), chkMemoriaECC.isSelected(), cmbCantidadMonitores.getValue(), chkWifi.isSelected());
    }

    private boolean solicitarCierre() {
        if (resultado == ResultadoVentana.INCIERTO) {
            return Dialogos.confirmar(ventana, "Cerrar formulario",
                    "La incidencia seguirá pendiente. ¿Desea cerrar el formulario?");
        }
        if (resultado != ResultadoVentana.CANCELADO || datosIniciales == null) return true;
        return datosIniciales.equals(datosFormulario()) || Dialogos.confirmar(ventana,
                "Descartar cambios", "¿Desea cerrar sin guardar los cambios?");
    }

    @FXML
    private void cancelar() {
        if (ventana != null && solicitarCierre()) ventana.hide();
    }
}
