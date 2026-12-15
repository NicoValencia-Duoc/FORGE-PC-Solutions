package cl.duoc.forge.dao;
import cl.duoc.forge.model.Cliente;
import java.sql.*;
import java.util.List;
import java.util.Optional;

public interface ClienteDAO {
    Cliente insertar(Connection conexion, Cliente cliente) throws SQLException;
    Optional<Cliente> buscarPorId(Connection conexion, int id) throws SQLException;
    Optional<Cliente> buscarPorRut(Connection conexion, String rut) throws SQLException;
    List<Cliente> listarTodos(Connection conexion) throws SQLException;
    boolean actualizar(Connection conexion, Cliente cliente) throws SQLException;
    boolean eliminar(Connection conexion, int id) throws SQLException;
}
