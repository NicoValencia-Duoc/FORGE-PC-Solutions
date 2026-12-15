package cl.duoc.forge.dao;

import cl.duoc.forge.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public final class EncargoDAOImpl implements EncargoDAO {
    private static final String SQL_SELECT_BASE = """
            SELECT e.codigo, e.cliente_id, e.tipo, e.procesador, e.ram,
                   e.almacenamiento, e.costo_base, e.estado, e.resolucion,
                   e.gama_grafica, e.carga_trabajo, e.memoria_ecc, e.cantidad_monitores, e.wifi,
                   c.nombre AS cliente_nombre, c.apellido AS cliente_apellido,
                   c.correo AS cliente_correo, c.telefono AS cliente_telefono,
                   c.rut AS cliente_rut, c.direccion AS cliente_direccion,
                   c.fecha_registro AS cliente_fecha_registro
            FROM encargos e INNER JOIN clientes c ON e.cliente_id = c.id
            """;
    private static final String SQL_INSERTAR = """
            INSERT INTO encargos (cliente_id, procesador, ram, almacenamiento, costo_base, estado,
                resolucion, gama_grafica, carga_trabajo, memoria_ecc, cantidad_monitores, wifi, tipo, codigo)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String SQL_BUSCAR_CODIGO = SQL_SELECT_BASE + "WHERE e.codigo = ?";
    private static final String SQL_LISTAR = SQL_SELECT_BASE + "ORDER BY RIGHT(e.codigo, 5) ASC";
    private static final String SQL_LISTAR_CLIENTE = SQL_SELECT_BASE + "WHERE e.cliente_id = ? ORDER BY RIGHT(e.codigo, 5) ASC";
    private static final String SQL_ACTUALIZAR = """
            UPDATE encargos SET cliente_id = ?, procesador = ?, ram = ?, almacenamiento = ?,
                costo_base = ?, estado = ?, resolucion = ?, gama_grafica = ?, carga_trabajo = ?,
                memoria_ecc = ?, cantidad_monitores = ?, wifi = ? WHERE codigo = ?
            """;
    private static final String SQL_ELIMINAR = "DELETE FROM encargos WHERE codigo = ?";

    @Override
    public void insertar(Connection conexion, Encargo encargo) throws SQLException {
        Validador.validarNoNulo(encargo, "encargo");
        String codigo = Validador.validarCodigo(encargo.getCodigo());
        if (encargo.getEstado() != EstadoEncargo.SOLICITADO)
            throw new ValidacionException("El estado inicial debe ser Solicitado.");
        String prefijo = switch (encargo.getTipo()) {
            case GAMING -> "FRG-G-";
            case WORKSTATION -> "FRG-W-";
            case OFFICE -> "FRG-O-";
        };
        if (!codigo.startsWith(prefijo)) throw new ValidacionException("Código y subtipo inicial incompatibles.");
        if (conexion.getAutoCommit()) throw new SQLException("El registro requiere una transacción.");
        try (PreparedStatement ps = conexion.prepareStatement(SQL_INSERTAR)) {
            vincularDatosComunes(ps, encargo);
            vincularDatosEspecificos(ps, encargo);
            ps.setString(13, encargo.getTipo().name());
            ps.setString(14, codigo);
            if (ps.executeUpdate() != 1) throw new SQLException("No se insertó exactamente un encargo.");
        }
    }

    @Override
    public Optional<Encargo> buscarPorCodigo(Connection conexion, String codigo) throws SQLException {
        Validador.validarCodigo(codigo);
        try (PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_CODIGO)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(reconstruirEncargo(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Encargo> listarTodos(Connection conexion) throws SQLException {
        List<Encargo> encargos = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) encargos.add(reconstruirEncargo(rs));
        }
        return encargos;
    }

    @Override
    public List<Encargo> listarPorCliente(Connection conexion, int clienteId) throws SQLException {
        Validador.validarRango(clienteId, 1, Integer.MAX_VALUE, "ID del cliente");
        List<Encargo> encargos = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_CLIENTE)) {
            ps.setInt(1, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) encargos.add(reconstruirEncargo(rs));
            }
        }
        return encargos;
    }

    @Override
    public boolean actualizar(Connection conexion, Encargo encargo) throws SQLException {
        Validador.validarNoNulo(encargo, "encargo");
        Validador.validarCodigo(encargo.getCodigo());
        try (PreparedStatement ps = conexion.prepareStatement(SQL_ACTUALIZAR)) {
            vincularDatosComunes(ps, encargo);
            vincularDatosEspecificos(ps, encargo);
            ps.setString(13, encargo.getCodigo());
            return interpretarResultado(ps.executeUpdate());
        }
    }

    @Override
    public boolean eliminar(Connection conexion, String codigo) throws SQLException {
        Validador.validarCodigo(codigo);
        try (PreparedStatement ps = conexion.prepareStatement(SQL_ELIMINAR)) {
            ps.setString(1, codigo);
            return interpretarResultado(ps.executeUpdate());
        }
    }

    private void vincularDatosComunes(PreparedStatement ps, Encargo encargo) throws SQLException {
        Validador.validarRango(encargo.getCliente().getId(), 1, Integer.MAX_VALUE, "ID del cliente");
        ps.setInt(1, encargo.getCliente().getId());
        ps.setString(2, encargo.getProcesador());
        ps.setInt(3, encargo.getRam());
        ps.setInt(4, encargo.getAlmacenamiento());
        ps.setLong(5, encargo.getCostoBase());
        ps.setString(6, encargo.getEstado().name());
    }

    // Se escriben NULL para los atributos de los otros subtipos.
    private void vincularDatosEspecificos(PreparedStatement ps, Encargo encargo) throws SQLException {
        for (int i = 7; i <= 9; i++) ps.setNull(i, Types.VARCHAR);
        for (int i = 10; i <= 12; i++) ps.setNull(i, Types.TINYINT);
        switch (encargo.getTipo()) {
            case GAMING -> {
                if (!(encargo instanceof EncargoGaming gaming)) throw new ValidacionException("Subtipo Gaming incompatible.");
                ps.setString(7, gaming.getResolucion().name());
                ps.setString(8, gaming.getGamaGrafica().name());
            }
            case WORKSTATION -> {
                if (!(encargo instanceof EncargoWorkstation ws)) throw new ValidacionException("Subtipo Workstation incompatible.");
                ps.setString(9, ws.getCargaTrabajo().name());
                ps.setBoolean(10, ws.isMemoriaECC());
            }
            case OFFICE -> {
                if (!(encargo instanceof EncargoOffice office)) throw new ValidacionException("Subtipo Office incompatible.");
                ps.setInt(11, office.getCantidadMonitores());
                ps.setBoolean(12, office.isWifi());
            }
        }
    }

    private Cliente reconstruirCliente(ResultSet rs) throws SQLException {
        return new Cliente(rs.getInt("cliente_id"), rs.getString("cliente_nombre"),
                rs.getString("cliente_apellido"), rs.getString("cliente_correo"),
                rs.getString("cliente_telefono"), rs.getString("cliente_rut"),
                rs.getString("cliente_direccion"), rs.getObject("cliente_fecha_registro", LocalDate.class));
    }

    // El discriminador SQL, no el prefijo, selecciona el constructor.
    private Encargo reconstruirEncargo(ResultSet rs) throws SQLException {
        try {
            String codigo = rs.getString("codigo");
            Cliente cliente = reconstruirCliente(rs);
            TipoEncargo tipo = TipoEncargo.valueOf(rs.getString("tipo"));
            String procesador = rs.getString("procesador");
            int ram = rs.getInt("ram");
            int almacenamiento = rs.getInt("almacenamiento");
            long costo = rs.getLong("costo_base");
            EstadoEncargo estado = EstadoEncargo.valueOf(rs.getString("estado"));
            String resolucion = rs.getString("resolucion");
            String gama = rs.getString("gama_grafica");
            String carga = rs.getString("carga_trabajo");
            Integer ecc = leerEnteroNullable(rs, "memoria_ecc");
            Integer monitores = leerEnteroNullable(rs, "cantidad_monitores");
            Integer wifi = leerEnteroNullable(rs, "wifi");
            validarEspecificos(tipo, resolucion, gama, carga, ecc, monitores, wifi);
            return switch (tipo) {
                case GAMING -> new EncargoGaming(codigo, cliente, procesador, ram, almacenamiento,
                        costo, estado, Resolucion.valueOf(resolucion), GamaGrafica.valueOf(gama));
                case WORKSTATION -> new EncargoWorkstation(codigo, cliente, procesador, ram, almacenamiento,
                        costo, estado, CargaTrabajo.valueOf(carga), convertirBooleano(ecc));
                case OFFICE -> new EncargoOffice(codigo, cliente, procesador, ram, almacenamiento,
                        costo, estado, monitores, convertirBooleano(wifi));
            };
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new SQLException("Encargo almacenado incompatible con el modelo.", e);
        }
    }

    private void validarEspecificos(TipoEncargo tipo, String resolucion, String gama, String carga,
                                    Integer ecc, Integer monitores, Integer wifi) throws SQLException {
        boolean valido = switch (tipo) {
            case GAMING -> resolucion != null && gama != null && carga == null && ecc == null && monitores == null && wifi == null;
            case WORKSTATION -> resolucion == null && gama == null && carga != null && ecc != null && monitores == null && wifi == null;
            case OFFICE -> resolucion == null && gama == null && carga == null && ecc == null && monitores != null && wifi != null;
        };
        if (!valido) throw new SQLException("Atributos específicos incompatibles con el subtipo.");
    }

    private Integer leerEnteroNullable(ResultSet rs, String columna) throws SQLException {
        int valor = rs.getInt(columna);
        return rs.wasNull() ? null : valor;
    }

    private boolean convertirBooleano(Integer valor) throws SQLException {
        if (valor == null || (valor != 0 && valor != 1)) throw new SQLException("Valor booleano almacenado incompatible.");
        return valor == 1;
    }

    private boolean interpretarResultado(int filas) throws SQLException {
        if (filas == 0) return false;
        if (filas == 1) return true;
        throw new SQLException("Cantidad inesperada de filas procesadas.");
    }
}
