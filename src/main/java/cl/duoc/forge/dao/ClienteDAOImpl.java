package cl.duoc.forge.dao;

import cl.duoc.forge.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public final class ClienteDAOImpl implements ClienteDAO {
    private static final String SQL_INSERTAR = "INSERT INTO clientes "
            + "(nombre, apellido, correo, telefono, rut, direccion, fecha_registro) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_BUSCAR_ID = "SELECT id, nombre, apellido, correo, telefono, rut, direccion, fecha_registro FROM clientes WHERE id = ?";
    private static final String SQL_BUSCAR_RUT = "SELECT id, nombre, apellido, correo, telefono, rut, direccion, fecha_registro FROM clientes WHERE rut = ?";
    private static final String SQL_LISTAR = "SELECT id, nombre, apellido, correo, telefono, rut, direccion, fecha_registro FROM clientes ORDER BY id ASC";
    private static final String SQL_ACTUALIZAR = "UPDATE clientes SET nombre = ?, apellido = ?, correo = ?, telefono = ?, rut = ?, direccion = ? WHERE id = ?";
    private static final String SQL_ELIMINAR = "DELETE FROM clientes WHERE id = ?";

    // La conexión pertenece al Repository; solo se cierran recursos propios.
    @Override
    public Cliente insertar(Connection conexion, Cliente cliente) throws SQLException {
        Validador.validarNoNulo(cliente, "cliente");
        if (cliente.getId() != 0) throw new ValidacionException("El cliente debe ser nuevo.");
        if (conexion.getAutoCommit()) throw new SQLException("El registro requiere una transacción.");
        try (PreparedStatement ps = conexion.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            vincularDatosMutables(ps, cliente);
            ps.setObject(7, cliente.getFechaRegistro());
            if (ps.executeUpdate() != 1) throw new SQLException("No se insertó exactamente un cliente.");
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (!claves.next()) throw new SQLException("MySQL no devolvió el ID del cliente.");
                long id = claves.getLong(1);
                if (claves.wasNull() || id < 1 || id > Integer.MAX_VALUE)
                    throw new SQLException("ID generado fuera de rango.");
                if (claves.next()) throw new SQLException("Se recibió más de un ID generado.");
                return reconstruirConId(cliente, (int) id);
            }
        }
    }

    @Override
    public Optional<Cliente> buscarPorId(Connection conexion, int id) throws SQLException {
        Validador.validarRango(id, 1, Integer.MAX_VALUE, "ID del cliente");
        try (PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(reconstruirCliente(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Cliente> buscarPorRut(Connection conexion, String rut) throws SQLException {
        String canonico = Validador.validarRut(rut);
        try (PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_RUT)) {
            ps.setString(1, canonico);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(reconstruirCliente(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Cliente> listarTodos(Connection conexion) throws SQLException {
        List<Cliente> clientes = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) clientes.add(reconstruirCliente(rs));
        }
        return clientes;
    }

    @Override
    public boolean actualizar(Connection conexion, Cliente cliente) throws SQLException {
        Validador.validarNoNulo(cliente, "cliente");
        Validador.validarRango(cliente.getId(), 1, Integer.MAX_VALUE, "ID del cliente");
        try (PreparedStatement ps = conexion.prepareStatement(SQL_ACTUALIZAR)) {
            vincularDatosMutables(ps, cliente);
            ps.setInt(7, cliente.getId());
            return interpretarResultado(ps.executeUpdate());
        }
    }

    @Override
    public boolean eliminar(Connection conexion, int id) throws SQLException {
        Validador.validarRango(id, 1, Integer.MAX_VALUE, "ID del cliente");
        try (PreparedStatement ps = conexion.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            return interpretarResultado(ps.executeUpdate());
        }
    }

    private void vincularDatosMutables(PreparedStatement ps, Cliente cliente) throws SQLException {
        ps.setString(1, cliente.getNombre());
        ps.setString(2, cliente.getApellido());
        ps.setString(3, cliente.getCorreo());
        ps.setString(4, cliente.getTelefono());
        ps.setString(5, cliente.getRut());
        ps.setString(6, cliente.getDireccion());
    }

    private Cliente reconstruirCliente(ResultSet rs) throws SQLException {
        try {
            return new Cliente(rs.getInt("id"), rs.getString("nombre"), rs.getString("apellido"),
                    rs.getString("correo"), rs.getString("telefono"), rs.getString("rut"),
                    rs.getString("direccion"), rs.getObject("fecha_registro", LocalDate.class));
        } catch (ValidacionException e) {
            throw new SQLException("Cliente almacenado incompatible con el modelo.", e);
        }
    }

    private Cliente reconstruirConId(Cliente cliente, int id) {
        return new Cliente(id, cliente.getNombre(), cliente.getApellido(), cliente.getCorreo(),
                cliente.getTelefono(), cliente.getRut(), cliente.getDireccion(), cliente.getFechaRegistro());
    }

    private boolean interpretarResultado(int filas) throws SQLException {
        if (filas == 0) return false;
        if (filas == 1) return true;
        throw new SQLException("Cantidad inesperada de filas procesadas.");
    }
}
