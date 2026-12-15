package cl.duoc.forge.database;

import cl.duoc.forge.model.ValidacionException;
import java.sql.*;
import java.util.*;

public final class ConexionBD {
    private final String host;
    private final int puerto;
    private final String baseDatos;
    private final String usuario;
    private final String contrasena;

    // Configuración local sin credenciales en el código.
    public ConexionBD(String host, int puerto, String baseDatos,
                      String usuario, String contrasena) {
        if (host == null || !host.matches("[A-Za-z0-9.-]+"))
            throw new ValidacionException("Servidor MySQL inválido.");
        if (puerto < 1 || puerto > 65535)
            throw new ValidacionException("Puerto MySQL inválido.");
        if (baseDatos == null || !baseDatos.matches("[A-Za-z0-9_]+"))
            throw new ValidacionException("Nombre de base de datos inválido.");
        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isEmpty())
            throw new ValidacionException("Configure el usuario y la contraseña MySQL.");
        this.host = host;
        this.puerto = puerto;
        this.baseDatos = baseDatos;
        this.usuario = usuario;
        this.contrasena = contrasena;
    }

    public static ConexionBD desdeEntorno() {
        Map<String, String> env = System.getenv();
        int puerto;
        try {
            puerto = Integer.parseInt(env.getOrDefault("FORGE_DB_PORT", "3306"));
        } catch (NumberFormatException e) {
            throw new ValidacionException("El puerto MySQL debe ser entero.");
        }
        return new ConexionBD(env.getOrDefault("FORGE_DB_HOST", "localhost"), puerto,
                env.getOrDefault("FORGE_DB_NAME", "forge_pc_solutions"),
                env.get("FORGE_DB_USER"), env.get("FORGE_DB_PASSWORD"));
    }

    public Connection abrirConexion() throws SQLException {
        Properties props = new Properties();
        props.setProperty("user", usuario);
        props.setProperty("password", contrasena);
        props.setProperty("connectTimeout", "5000");
        props.setProperty("socketTimeout", "30000");
        props.setProperty("sslMode", "REQUIRED");
        props.setProperty("allowPublicKeyRetrieval", "false");
        props.setProperty("autoReconnect", "false");
        props.setProperty("useAffectedRows", "false");
        Connection conexion = DriverManager.getConnection(construirUrl(), props);
        try {
            if (!conexion.getAutoCommit())
                throw new SQLException("La conexión nueva debe usar autocommit.");
            verificarSesion(conexion);
            return conexion;
        } catch (SQLException | RuntimeException e) {
            try { cerrarConexion(conexion); }
            catch (SQLException | RuntimeException cierre) {
                if (cierre != e) e.addSuppressed(cierre);
            }
            throw e;
        }
    }

    // El propietario de la conexion decide cuando cerrarla; no confirma ni revierte.
    public void cerrarConexion(Connection conexion) throws SQLException {
        if (conexion != null) conexion.close();
    }

    public void verificarConexion() throws SQLException {
        try (Connection conexion = abrirConexion()) {
            if (!conexion.isValid(5)) throw new SQLException("Conexión MySQL inválida.");
        }
    }

    public void configurarSesionEscritura(Connection conexion) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(
                "SET SESSION innodb_lock_wait_timeout = 10")) {
            ps.executeUpdate();
        }
    }

    private String construirUrl() {
        return "jdbc:mysql://" + host + ":" + puerto + "/" + baseDatos;
    }

    // No se cambia la configuración global del servidor.
    private void verificarSesion(Connection conexion) throws SQLException {
        String sql = "SELECT @@session.sql_mode AS modos, "
                + "@@session.foreign_key_checks AS fk, "
                + "@@session.character_set_client AS cs_cliente, "
                + "@@session.character_set_connection AS cs_conexion, "
                + "@@session.character_set_results AS cs_resultados";
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new SQLException("No se pudo verificar la sesión MySQL.");
            String modos = rs.getString("modos");
            List<String> lista = modos == null ? List.of() : Arrays.asList(modos.split(","));
            String resultados = rs.getString("cs_resultados");
            if (!(lista.contains("STRICT_ALL_TABLES") || lista.contains("STRICT_TRANS_TABLES"))
                    || !lista.contains("NO_ZERO_DATE") || !lista.contains("NO_ZERO_IN_DATE")
                    || lista.contains("ALLOW_INVALID_DATES") || rs.getInt("fk") != 1
                    || !"utf8mb4".equalsIgnoreCase(rs.getString("cs_cliente"))
                    || !"utf8mb4".equalsIgnoreCase(rs.getString("cs_conexion"))
                    || (resultados != null && !"utf8mb4".equalsIgnoreCase(resultados))) {
                throw new SQLException("La sesión MySQL no cumple la configuración FORGE.");
            }
        }
    }
}
