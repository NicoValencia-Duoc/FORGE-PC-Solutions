package cl.duoc.forge.controller;

import cl.duoc.forge.model.Cliente;
import cl.duoc.forge.model.ValidacionException;
import cl.duoc.forge.model.Validador;
import cl.duoc.forge.repository.ClienteRepository;
import cl.duoc.forge.repository.DatosReconciliacion;
import cl.duoc.forge.repository.PersistenciaException;
import cl.duoc.forge.repository.ResultadoInciertoException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class ClienteFormularioController {
    @FXML private Label lblTitulo;
    @FXML private TextField txtId;
    @FXML private TextField txtNombre;
    @FXML private TextField txtApellido;
    @FXML private TextField txtRut;
    @FXML private TextField txtCorreo;
    @FXML private TextField txtTelefono;
    @FXML private TextArea txtDireccion;
    @FXML private TextField txtFechaRegistro;
    @FXML private Label lblInformacion;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;

    private enum Modo { MC01, MC02, MC03 }
    private Modo modo;
    private ClienteRepository repository;
    private ContextoOperacion contexto;
    private int idOriginal;
    private LocalDate fechaOriginal;
    private List<String> datosIniciales;
    private TextInputControl campoInvalido;
    private ResultadoVentana resultado = ResultadoVentana.CANCELADO;
    private Cliente clienteTransitorio;
    private Stage ventana;

    @FXML
    private void initialize() {
        txtId.setEditable(false);
        txtFechaRegistro.setEditable(false);
        btnGuardar.setDisable(true);
    }

    public void configurarRegistro(ClienteRepository repository, ContextoOperacion contexto) {
        configurar(Modo.MC01, Objects.requireNonNull(repository), Objects.requireNonNull(contexto), null);
    }

    public void configurarEdicion(ClienteRepository repository, ContextoOperacion contexto, Cliente cliente) {
        Objects.requireNonNull(cliente);
        Validador.validarRango(cliente.getId(), 1, Integer.MAX_VALUE, "ID del cliente");
        configurar(Modo.MC02, Objects.requireNonNull(repository), Objects.requireNonNull(contexto), cliente);
    }

    public void configurarTransitorio() {
        configurar(Modo.MC03, null, null, null);
    }

    private void configurar(Modo nuevoModo, ClienteRepository repo, ContextoOperacion ctx, Cliente cliente) {
        if (modo != null) throw new IllegalStateException("El formulario ya está configurado.");
        modo = nuevoModo;
        repository = repo;
        contexto = ctx;
        lblTitulo.setText(modo == Modo.MC02 ? "Editar cliente"
                : modo == Modo.MC03 ? "Cliente para nuevo encargo" : "Nuevo cliente");
        btnGuardar.setText(modo == Modo.MC02 ? "Guardar cambios"
                : modo == Modo.MC03 ? "Usar cliente" : "Registrar");
        lblInformacion.setText(modo == Modo.MC03
                ? "El cliente se registrará al guardar el encargo." : "");
        lblInformacion.setVisible(modo == Modo.MC03);
        lblInformacion.setManaged(modo == Modo.MC03);
        if (cliente != null) {
            // Copiar los valores, sin modificar el objeto seleccionado.
            idOriginal = cliente.getId();
            fechaOriginal = cliente.getFechaRegistro();
            txtId.setText(Integer.toString(idOriginal));
            txtFechaRegistro.setText(fechaOriginal.toString());
            txtNombre.setText(cliente.getNombre());
            txtApellido.setText(cliente.getApellido());
            txtRut.setText(cliente.getRut());
            txtCorreo.setText(cliente.getCorreo());
            txtTelefono.setText(cliente.getTelefono());
            txtDireccion.setText(cliente.getDireccion());
        }
        datosIniciales = datosFormulario();
        actualizarGuardar();
    }

    // El propietario llama después de asignar la Scene y antes de showAndWait().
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
        actualizarGuardar();
    }

    public ResultadoVentana getResultado() { return resultado; }
    public Cliente getClienteTransitorio() { return clienteTransitorio; }

    @FXML
    private void guardarCliente() {
        if (modo == null || ventana == null || resultado != ResultadoVentana.CANCELADO) return;
        if (modo != Modo.MC03 && !contexto.puedeEscribir()) {
            actualizarGuardar();
            Dialogos.advertir(propietario(), "Escritura no disponible", "Revise la operación pendiente.");
            return;
        }
        Cliente cliente;
        campoInvalido = null;
        try {
            cliente = construirCliente();
        } catch (ValidacionException fallo) {
            Dialogos.advertir(propietario(), "Datos incorrectos", fallo.getMessage());
            if (campoInvalido != null) campoInvalido.requestFocus();
            return;
        }
        if (modo == Modo.MC03) {
            clienteTransitorio = cliente;
            resultado = ResultadoVentana.CLIENTE_TRANSITORIO;
            ventana.hide();
            return;
        }
        guardarPersistente(cliente);
    }

    private Cliente construirCliente() {
        // Reutilizar las comprobaciones del modelo para identificar el campo inválido.
        String nombre = validarCampo(txtNombre, v -> Validador.validarTexto(v, "nombre", 50));
        String apellido = validarCampo(txtApellido, v -> Validador.validarTexto(v, "apellido", 50));
        String rut = validarCampo(txtRut, Validador::validarRut);
        String correo = validarCampo(txtCorreo, Validador::validarCorreo);
        String telefono = validarCampo(txtTelefono, Validador::validarTelefono);
        String direccion = validarCampo(txtDireccion, v -> Validador.validarTexto(v, "dirección", 200));
        return modo == Modo.MC02
                ? new Cliente(idOriginal, nombre, apellido, correo, telefono, rut, direccion, fechaOriginal)
                : new Cliente(nombre, apellido, correo, telefono, rut, direccion);
    }

    private String validarCampo(TextInputControl campo, Function<String, String> validar) {
        campoInvalido = campo;
        String valor = validar.apply(campo.getText());
        campoInvalido = null;
        return valor;
    }

    private void guardarPersistente(Cliente cliente) {
        DatosReconciliacion solicitud = instantanea(cliente);
        if (!contexto.iniciarEscritura()) {
            actualizarGuardar();
            Dialogos.advertir(propietario(), "Escritura no disponible", "Revise la operación pendiente.");
            return;
        }
        actualizarGuardar();
        PersistenciaException falloPersistencia = null;
        ValidacionException falloValidacion = null;
        try {
            boolean confirmado;
            if (modo == Modo.MC01) {
                repository.registrar(cliente);
                confirmado = true;
            } else {
                confirmado = repository.actualizar(cliente);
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
            // Un fallo inesperado no autoriza a repetir una escritura sin revisarla.
            falloPersistencia = new PersistenciaException("Resultado no determinado.", fallo,
                    PersistenciaException.Estado.REVERSION_NO_CONFIRMADA);
            contexto.registrarIncidencia(falloPersistencia, solicitud);
            resultado = ResultadoVentana.INCIERTO;
        } finally {
            contexto.finalizarEscritura();
            actualizarGuardar();
        }
        // Comunicar resultados fuera de la escritura, sin confundirlos con el COMMIT.
        if (falloPersistencia != null) {
            comunicarFallo(falloPersistencia);
        } else if (falloValidacion != null) {
            Dialogos.advertir(propietario(), "Datos incorrectos", falloValidacion.getMessage());
            if (falloValidacion.getMessage().contains("RUT")) txtRut.requestFocus();
        } else if (resultado == ResultadoVentana.SIN_REGISTRO) {
            Dialogos.advertir(propietario(), "Cliente no disponible", "El cliente ya no existe. Actualice los registros.");
            ventana.hide();
        } else if (resultado == ResultadoVentana.CONFIRMADO) {
            Dialogos.informar(propietario(), "Operación completada", "Los datos del cliente se guardaron correctamente.");
            ventana.hide();
        }
    }

    private DatosReconciliacion instantanea(Cliente cliente) {
        return new DatosReconciliacion(modo == Modo.MC01 ? "REGISTRAR_CLIENTE" : "ACTUALIZAR_CLIENTE",
                null, cliente.getId() == 0 ? null : cliente.getId(), cliente.getRut(),
                Map.of("nombre", cliente.getNombre(), "apellido", cliente.getApellido(),
                        "correo", cliente.getCorreo(), "telefono", cliente.getTelefono(),
                        "direccion", cliente.getDireccion(), "fecha_registro", cliente.getFechaRegistro().toString()));
    }

    private void comunicarFallo(PersistenciaException fallo) {
        if (resultado == ResultadoVentana.INCIERTO) {
            lblInformacion.setText("Resultado incierto. Cierre el formulario para revisar los registros.");
            lblInformacion.setVisible(true);
            lblInformacion.setManaged(true);
            Dialogos.advertir(propietario(), "Resultado incierto",
                    "No fue posible confirmar la operación o su reversión. No vuelva a guardar. "
                    + "La incidencia se conserva al cerrar el formulario.");
        } else {
            String mensaje = switch (fallo.getEstado()) {
                case NO_INICIADA -> "La escritura no se inició. ";
                case REVERTIDA -> "La escritura se revirtió. ";
                default -> "No fue posible completar la operación. ";
            };
            Dialogos.error(propietario(), "Error de persistencia", mensaje + fallo.getMessage());
            if (fallo.getMessage().contains("RUT")) txtRut.requestFocus();
        }
    }

    private void actualizarGuardar() {
        btnGuardar.setDisable(modo == null || ventana == null || resultado != ResultadoVentana.CANCELADO
                || (modo != Modo.MC03 && !contexto.puedeEscribir()));
    }

    private List<String> datosFormulario() {
        return List.of(txtNombre.getText(), txtApellido.getText(), txtRut.getText(),
                txtCorreo.getText(), txtTelefono.getText(), txtDireccion.getText());
    }

    private boolean solicitarCierre() {
        if (resultado == ResultadoVentana.INCIERTO) {
            return Dialogos.confirmar(propietario(), "Cerrar formulario",
                    "La incidencia seguirá pendiente. ¿Desea cerrar el formulario?");
        }
        if (resultado != ResultadoVentana.CANCELADO || datosIniciales == null) return true;
        return datosIniciales.equals(datosFormulario()) || Dialogos.confirmar(propietario(),
                "Descartar cambios", "¿Desea cerrar sin guardar los cambios?");
    }

    @FXML
    private void cancelar() {
        if (ventana != null && solicitarCierre()) ventana.hide();
    }

    private Window propietario() { return ventana; }
}
