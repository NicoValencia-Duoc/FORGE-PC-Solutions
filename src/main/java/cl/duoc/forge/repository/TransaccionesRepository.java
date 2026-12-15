package cl.duoc.forge.repository;

import cl.duoc.forge.database.ConexionBD;
import cl.duoc.forge.dao.SecuenciaDAO;
import cl.duoc.forge.repository.PersistenciaException.Estado;
import java.sql.*;
import java.util.Objects;

// Auxiliar interno: los Repository conservan la propiedad de la operación.
final class TransaccionesRepository {
    private TransaccionesRepository() {}
    @FunctionalInterface
    interface Lectura<T> { T ejecutar(Connection conexion) throws SQLException; }
    @FunctionalInterface
    interface Escritura<T> { ResultadoEscritura<T> ejecutar(Connection conexion, int ultimo) throws SQLException; }
    record ResultadoEscritura<T>(T valor, DatosReconciliacion datos) {
        ResultadoEscritura { Objects.requireNonNull(datos); }
    }

    static <T> T leer(ConexionBD bd, String operacion, Lectura<T> lectura) {
        Connection conexion = null;
        Throwable fallo = null;
        try {
            conexion = bd.abrirConexion();
            return lectura.ejecutar(conexion);
        } catch (SQLException e) {
            PersistenciaException error = traducir(operacion, e, Estado.NO_APLICA);
            fallo = error;
            throw error;
        } catch (RuntimeException | Error e) {
            fallo = e;
            throw e;
        } finally {
            cerrar(bd, conexion, fallo);
        }
    }

    static <T> T escribir(ConexionBD bd, SecuenciaDAO secuencia, String operacion, Escritura<T> escritura) {
        Connection conexion = null;
        Throwable fallo = null;
        boolean iniciada = false;
        boolean commitSolicitado = false;
        ResultadoEscritura<T> resultado = null;
        try {
            conexion = bd.abrirConexion();
            bd.configurarSesionEscritura(conexion);
            conexion.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            // Se marca antes de la llamada para intentar revertir si cambia el modo y luego falla.
            iniciada = true;
            conexion.setAutoCommit(false);
            int ultimo = secuencia.bloquearYLeer(conexion);
            resultado = Objects.requireNonNull(escritura.ejecutar(conexion, ultimo));
            commitSolicitado = true;
            conexion.commit();
            return resultado.valor();
        } catch (SQLException | RuntimeException e) {
            boolean revertida = false;
            if (iniciada && conexion != null) {
                try { conexion.rollback(); revertida = true; }
                catch (SQLException | RuntimeException secundaria) {
                    if (secundaria != e) e.addSuppressed(secundaria);
                }
            }
            RuntimeException error;
            if (commitSolicitado) {
                error = new ResultadoInciertoException(
                        "No fue posible confirmar el resultado. Revise los registros antes de repetir la operación.",
                        e, resultado.datos());
            } else if (iniciada && !revertida) {
                error = new PersistenciaException("No fue posible confirmar la reversión de la operación.", e,
                        Estado.REVERSION_NO_CONFIRMADA);
            } else if (e instanceof SQLException sql) {
                error = traducir(operacion, sql, iniciada ? Estado.REVERTIDA : Estado.NO_INICIADA);
            } else {
                error = e instanceof cl.duoc.forge.model.ValidacionException ? (RuntimeException) e
                        : new PersistenciaException("No fue posible completar la operación.", e,
                                iniciada ? Estado.REVERTIDA : Estado.NO_INICIADA);
            }
            fallo = error;
            throw error;
        } catch (Error e) {
            fallo = e;
            if (iniciada && conexion != null) {
                try { conexion.rollback(); }
                catch (SQLException | RuntimeException secundaria) { e.addSuppressed(secundaria); }
            }
            throw e;
        } finally {
            cerrar(bd, conexion, fallo);
        }
    }

    private static PersistenciaException traducir(String operacion, SQLException e, Estado estado) {
        String mensaje = switch (e.getErrorCode()) {
            case 1062 -> operacion.equals("REGISTRAR_CLIENTE") || operacion.equals("ACTUALIZAR_CLIENTE")
                    ? "Existe un conflicto de RUT duplicado." : "Existe un conflicto de datos únicos duplicados.";
            case 1451 -> operacion.equals("ELIMINAR_CLIENTE")
                    ? "No se puede eliminar el cliente porque tiene encargos asociados." : "Existen registros relacionados.";
            case 1452 -> "El cliente asociado no existe.";
            case 3819 -> "Los datos no cumplen las restricciones de almacenamiento.";
            case 1048 -> "Falta un dato obligatorio.";
            case 1406 -> "Un dato supera la longitud admitida.";
            case 1264 -> "Un valor excede el rango permitido.";
            case 1205 -> "Otra operación está utilizando los registros.";
            case 1213 -> "Se produjo un conflicto entre operaciones simultáneas.";
            case 1045 -> "No fue posible autenticar la conexión.";
            case 1049 -> "La base de datos configurada no está disponible.";
            default -> e.getSQLState() != null && e.getSQLState().startsWith("08")
                    ? "No fue posible mantener la comunicación con la base de datos."
                    : "No fue posible completar la operación de persistencia.";
        };
        return new PersistenciaException(mensaje, e, estado);
    }

    // No se reemplaza un resultado confirmado por un fallo de cierre.
    private static void cerrar(ConexionBD bd, Connection conexion, Throwable fallo) {
        if (conexion == null) return;
        try { bd.cerrarConexion(conexion); }
        catch (SQLException | RuntimeException e) {
            if (fallo != null) { if (fallo != e) fallo.addSuppressed(e); }
            else System.getLogger(TransaccionesRepository.class.getName()).log(
                    System.Logger.Level.WARNING, "Incidencia al cerrar una conexión FORGE.");
        }
    }
}
