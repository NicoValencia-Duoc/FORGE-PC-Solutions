package cl.duoc.forge.dao;
import java.sql.*;

public interface SecuenciaDAO {
    int bloquearYLeer(Connection conexion) throws SQLException;
    void incrementar(Connection conexion, int valorEsperado) throws SQLException;
}
