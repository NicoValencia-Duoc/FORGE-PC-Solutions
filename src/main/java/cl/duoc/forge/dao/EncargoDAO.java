package cl.duoc.forge.dao;
import cl.duoc.forge.model.Encargo;
import java.sql.*;
import java.util.List;
import java.util.Optional;

public interface EncargoDAO {
    void insertar(Connection conexion, Encargo encargo) throws SQLException;
    Optional<Encargo> buscarPorCodigo(Connection conexion, String codigo) throws SQLException;
    List<Encargo> listarTodos(Connection conexion) throws SQLException;
    List<Encargo> listarPorCliente(Connection conexion, int clienteId) throws SQLException;
    boolean actualizar(Connection conexion, Encargo encargo) throws SQLException;
    boolean eliminar(Connection conexion, String codigo) throws SQLException;
}
