package cl.duoc.forge.repository;

import cl.duoc.forge.database.ConexionBD;
import cl.duoc.forge.dao.*;
import cl.duoc.forge.model.*;
import java.sql.*;
import java.util.*;
import cl.duoc.forge.repository.TransaccionesRepository.ResultadoEscritura;

public final class ClienteRepository {
    private final ConexionBD conexionBD;
    private final ClienteDAO clienteDAO;
    private final SecuenciaDAO secuenciaDAO;

    public ClienteRepository(ConexionBD conexionBD, ClienteDAO clienteDAO, SecuenciaDAO secuenciaDAO) {
        this.conexionBD = Objects.requireNonNull(conexionBD);
        this.clienteDAO = Objects.requireNonNull(clienteDAO);
        this.secuenciaDAO = Objects.requireNonNull(secuenciaDAO);
    }

    // Cada escritura adquiere BL02 dentro del auxiliar compartido.
    public Cliente registrar(Cliente cliente) {
        validarClienteNuevo(cliente);
        return TransaccionesRepository.escribir(conexionBD, secuenciaDAO, "REGISTRAR_CLIENTE", (conexion, ultimo) -> {
            validarRutDisponible(conexion, cliente);
            Cliente nuevo = clienteDAO.insertar(conexion, cliente);
            return new ResultadoEscritura<>(nuevo, new DatosReconciliacion("REGISTRAR_CLIENTE", null,
                    nuevo.getId(), nuevo.getRut(), Map.of("nombre", nuevo.getNombre(), "apellido", nuevo.getApellido(),
                    "correo", nuevo.getCorreo(), "telefono", nuevo.getTelefono(), "direccion", nuevo.getDireccion(),
                    "fecha_registro", nuevo.getFechaRegistro().toString())));
        });
    }

    public Optional<Cliente> buscarPorId(int id) {
        Validador.validarRango(id, 1, Integer.MAX_VALUE, "ID del cliente");
        return TransaccionesRepository.leer(conexionBD, "BUSCAR_CLIENTE", c -> clienteDAO.buscarPorId(c, id));
    }

    public Optional<Cliente> buscarPorRut(String rut) {
        String canonico = Validador.validarRut(rut);
        return TransaccionesRepository.leer(conexionBD, "BUSCAR_RUT", c -> clienteDAO.buscarPorRut(c, canonico));
    }

    public List<Cliente> listarTodos() {
        return TransaccionesRepository.leer(conexionBD, "LISTAR_CLIENTES", clienteDAO::listarTodos);
    }

    public boolean actualizar(Cliente cliente) {
        validarClientePersistido(cliente);
        return TransaccionesRepository.escribir(conexionBD, secuenciaDAO, "ACTUALIZAR_CLIENTE", (conexion, ultimo) -> {
            Optional<Cliente> vigente = clienteDAO.buscarPorId(conexion, cliente.getId());
            DatosReconciliacion datos = new DatosReconciliacion("ACTUALIZAR_CLIENTE", null, cliente.getId(), cliente.getRut(),
                    Map.of("nombre", cliente.getNombre(), "apellido", cliente.getApellido(), "correo", cliente.getCorreo(),
                            "telefono", cliente.getTelefono(), "direccion", cliente.getDireccion()));
            if (vigente.isEmpty()) return new ResultadoEscritura<>(false, datos);
            validarRutDisponible(conexion, cliente);
            return new ResultadoEscritura<>(clienteDAO.actualizar(conexion, cliente), datos);
        });
    }

    public boolean eliminar(int id) {
        Validador.validarRango(id, 1, Integer.MAX_VALUE, "ID del cliente");
        return TransaccionesRepository.escribir(conexionBD, secuenciaDAO, "ELIMINAR_CLIENTE", (conexion, ultimo) ->
                new ResultadoEscritura<>(clienteDAO.eliminar(conexion, id),
                        new DatosReconciliacion("ELIMINAR_CLIENTE", null, id, null, Map.of())));
    }

    private void validarClienteNuevo(Cliente cliente) {
        Validador.validarNoNulo(cliente, "cliente");
        if (cliente.getId() != 0) throw new ValidacionException("El cliente debe ser nuevo.");
    }

    private void validarClientePersistido(Cliente cliente) {
        Validador.validarNoNulo(cliente, "cliente");
        Validador.validarRango(cliente.getId(), 1, Integer.MAX_VALUE, "ID del cliente");
    }

    private void validarRutDisponible(Connection conexion, Cliente cliente) throws SQLException {
        Optional<Cliente> existente = clienteDAO.buscarPorRut(conexion, cliente.getRut());
        if (existente.isPresent() && existente.get().getId() != cliente.getId())
            throw new ValidacionException("Ya existe un cliente registrado con ese RUT.");
    }
}
