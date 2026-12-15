package cl.duoc.forge.dao;

import cl.duoc.forge.model.ValidacionException;
import java.sql.*;

public final class SecuenciaDAOImpl implements SecuenciaDAO {
    private static final String SQL_BLOQUEAR = "SELECT ultimo_valor FROM secuencias WHERE nombre = ? FOR UPDATE";
    private static final String SQL_INCREMENTAR = "UPDATE secuencias SET ultimo_valor = ultimo_valor + 1 WHERE nombre = ? AND ultimo_valor = ? AND ultimo_valor < 99999";

    // El bloqueo se mantiene hasta finalizar la transacción del Repository.
    @Override
    public int bloquearYLeer(Connection conexion) throws SQLException {
        exigirTransaccion(conexion);
        try (PreparedStatement ps = conexion.prepareStatement(SQL_BLOQUEAR)) {
            ps.setString(1, "ENCARGOS");
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("No existe la secuencia de encargos.");
                int valor = rs.getInt("ultimo_valor");
                if (rs.wasNull() || valor < 0 || valor > 99999)
                    throw new SQLException("Contador inválido.");
                return valor;
            }
        }
    }

    @Override
    public void incrementar(Connection conexion, int valorEsperado) throws SQLException {
        exigirTransaccion(conexion);
        if (valorEsperado < 0 || valorEsperado >= 99999)
            throw new ValidacionException("No existe un correlativo disponible.");
        try (PreparedStatement ps = conexion.prepareStatement(SQL_INCREMENTAR)) {
            ps.setString(1, "ENCARGOS");
            ps.setInt(2, valorEsperado);
            if (ps.executeUpdate() != 1) throw new SQLException("No se pudo incrementar la secuencia.");
        }
    }

    private void exigirTransaccion(Connection conexion) throws SQLException {
        if (conexion == null || conexion.isClosed() || conexion.getAutoCommit())
            throw new SQLException("La operación requiere una conexión transaccional.");
    }
}
