package cl.duoc.forge.repository;

import cl.duoc.forge.database.ConexionBD;
import cl.duoc.forge.dao.*;
import cl.duoc.forge.model.*;
import java.sql.*;
import java.util.*;
import cl.duoc.forge.repository.TransaccionesRepository.ResultadoEscritura;

public final class EncargoRepository {
    private final ConexionBD conexionBD;
    private final EncargoDAO encargoDAO;
    private final ClienteDAO clienteDAO;
    private final SecuenciaDAO secuenciaDAO;

    public EncargoRepository(ConexionBD conexionBD, EncargoDAO encargoDAO, ClienteDAO clienteDAO, SecuenciaDAO secuenciaDAO) {
        this.conexionBD = Objects.requireNonNull(conexionBD);
        this.encargoDAO = Objects.requireNonNull(encargoDAO);
        this.clienteDAO = Objects.requireNonNull(clienteDAO);
        this.secuenciaDAO = Objects.requireNonNull(secuenciaDAO);
    }

    // Cliente, secuencia y encargo se confirman en la misma transacción.
    public Encargo registrar(Encargo encargo) {
        validarEncargoNuevo(encargo);
        return TransaccionesRepository.escribir(conexionBD, secuenciaDAO, "REGISTRAR_ENCARGO", (conexion, ultimo) -> {
            validarDisponibilidadCorrelativo(ultimo);
            Cliente cliente = resolverClienteRegistro(conexion, encargo.getCliente());
            // R2: contar dentro del bloqueo global de escritura, antes de consumir el correlativo.
            ReglaLimiteCliente.validarNuevoVinculo(encargoDAO.listarPorCliente(conexion, cliente.getId()));
            secuenciaDAO.incrementar(conexion, ultimo);
            String codigo = construirCodigo(encargo.getTipo(), ultimo + 1);
            Encargo nuevo = reconstruirConIdentidad(encargo, codigo, cliente);
            encargoDAO.insertar(conexion, nuevo);
            Map<String, String> datos = new HashMap<>();
            datos.put("tipo", nuevo.getTipo().name());
            datos.put("procesador", nuevo.getProcesador());
            datos.put("ram", Integer.toString(nuevo.getRam()));
            datos.put("almacenamiento", Integer.toString(nuevo.getAlmacenamiento()));
            datos.put("costo_base", Long.toString(nuevo.getCostoBase()));
            datos.put("estado", nuevo.getEstado().name());
            switch (nuevo) {
                case EncargoGaming g -> { datos.put("resolucion", g.getResolucion().name()); datos.put("gama_grafica", g.getGamaGrafica().name()); }
                case EncargoWorkstation w -> { datos.put("carga_trabajo", w.getCargaTrabajo().name()); datos.put("memoria_ecc", w.isMemoriaECC() ? "1" : "0"); }
                case EncargoOffice o -> { datos.put("cantidad_monitores", Integer.toString(o.getCantidadMonitores())); datos.put("wifi", o.isWifi() ? "1" : "0"); }
                default -> throw new ValidacionException("Subtipo no admitido.");
            }
            if (encargo.getCliente().getId() == 0) {
                datos.put("cliente_nombre", cliente.getNombre());
                datos.put("cliente_apellido", cliente.getApellido());
                datos.put("cliente_correo", cliente.getCorreo());
                datos.put("cliente_telefono", cliente.getTelefono());
                datos.put("cliente_direccion", cliente.getDireccion());
                datos.put("cliente_fecha_registro", cliente.getFechaRegistro().toString());
            }
            return new ResultadoEscritura<>(nuevo, new DatosReconciliacion("REGISTRAR_ENCARGO", codigo,
                    cliente.getId(), cliente.getRut(), datos));
        });
    }

    public Optional<Encargo> buscarPorCodigo(String codigo) {
        Validador.validarCodigo(codigo);
        return TransaccionesRepository.leer(conexionBD, "BUSCAR_ENCARGO", c -> encargoDAO.buscarPorCodigo(c, codigo));
    }

    public List<Encargo> listarTodos() {
        return TransaccionesRepository.leer(conexionBD, "LISTAR_ENCARGOS", encargoDAO::listarTodos);
    }

    public List<Encargo> listarPorCliente(int clienteId) {
        Validador.validarRango(clienteId, 1, Integer.MAX_VALUE, "ID del cliente");
        return TransaccionesRepository.leer(conexionBD, "LISTAR_POR_CLIENTE", c -> encargoDAO.listarPorCliente(c, clienteId));
    }

    public boolean actualizar(Encargo encargo) {
        validarEncargoPersistido(encargo);
        return TransaccionesRepository.escribir(conexionBD, secuenciaDAO, "ACTUALIZAR_ENCARGO", (conexion, ultimo) -> {
            Optional<Encargo> vigente = encargoDAO.buscarPorCodigo(conexion, encargo.getCodigo());
            Map<String, String> datos = new HashMap<>();
            datos.put("tipo", encargo.getTipo().name());
            datos.put("procesador", encargo.getProcesador());
            datos.put("ram", Integer.toString(encargo.getRam()));
            datos.put("almacenamiento", Integer.toString(encargo.getAlmacenamiento()));
            datos.put("costo_base", Long.toString(encargo.getCostoBase()));
            datos.put("estado", encargo.getEstado().name());
            switch (encargo) {
                case EncargoGaming g -> { datos.put("resolucion", g.getResolucion().name()); datos.put("gama_grafica", g.getGamaGrafica().name()); }
                case EncargoWorkstation w -> { datos.put("carga_trabajo", w.getCargaTrabajo().name()); datos.put("memoria_ecc", w.isMemoriaECC() ? "1" : "0"); }
                case EncargoOffice o -> { datos.put("cantidad_monitores", Integer.toString(o.getCantidadMonitores())); datos.put("wifi", o.isWifi() ? "1" : "0"); }
                default -> throw new ValidacionException("Subtipo no admitido.");
            }
            if (vigente.isEmpty()) return new ResultadoEscritura<>(false,
                    new DatosReconciliacion("ACTUALIZAR_ENCARGO", encargo.getCodigo(), encargo.getCliente().getId(), null, datos));
            validarCambioTipo(vigente.get(), encargo);
            Cliente cliente = recuperarClienteExistente(conexion, encargo.getCliente().getId());
            // R2: una reasignación agrega un vínculo al cliente de destino; editar sin reasignar no.
            if (vigente.get().getCliente().getId() != cliente.getId()) {
                ReglaLimiteCliente.validarNuevoVinculo(encargoDAO.listarPorCliente(conexion, cliente.getId()));
            }
            Encargo copia = reconstruirConIdentidad(encargo, encargo.getCodigo(), cliente);
            return new ResultadoEscritura<>(encargoDAO.actualizar(conexion, copia),
                    new DatosReconciliacion("ACTUALIZAR_ENCARGO", copia.getCodigo(), cliente.getId(), cliente.getRut(), datos));
        });
    }

    public boolean eliminar(String codigo) {
        Validador.validarCodigo(codigo);
        return TransaccionesRepository.escribir(conexionBD, secuenciaDAO, "ELIMINAR_ENCARGO", (conexion, ultimo) -> {
            Optional<Encargo> vigente = encargoDAO.buscarPorCodigo(conexion, codigo);
            DatosReconciliacion datos = new DatosReconciliacion("ELIMINAR_ENCARGO", codigo,
                    vigente.map(e -> e.getCliente().getId()).orElse(null),
                    vigente.map(e -> e.getCliente().getRut()).orElse(null), Map.of());
            return new ResultadoEscritura<>(vigente.isPresent() && encargoDAO.eliminar(conexion, codigo), datos);
        });
    }

    // Búsqueda parcial en memoria, sin acceder a JDBC.
    public List<Encargo> filtrar(List<Encargo> encargos, String criterio) {
        Objects.requireNonNull(encargos);
        String consulta = normalizarBusqueda(criterio);
        List<Encargo> resultado = new ArrayList<>();
        for (Encargo encargo : encargos) if (coincideBusqueda(encargo, consulta)) resultado.add(encargo);
        return resultado;
    }

    private void validarEncargoNuevo(Encargo encargo) {
        Validador.validarNoNulo(encargo, "encargo");
        if (encargo.getCodigo() != null) throw new ValidacionException("El encargo debe ser nuevo.");
        if (encargo.getEstado() != EstadoEncargo.SOLICITADO) throw new ValidacionException("El estado inicial debe ser Solicitado.");
    }

    private void validarEncargoPersistido(Encargo encargo) {
        Validador.validarNoNulo(encargo, "encargo");
        Validador.validarCodigo(encargo.getCodigo());
        Validador.validarRango(encargo.getCliente().getId(), 1, Integer.MAX_VALUE, "ID del cliente");
    }

    private Cliente resolverClienteRegistro(Connection conexion, Cliente cliente) throws SQLException {
        if (cliente.getId() != 0) return recuperarClienteExistente(conexion, cliente.getId());
        if (clienteDAO.buscarPorRut(conexion, cliente.getRut()).isPresent())
            throw new ValidacionException("Ya existe un cliente registrado con ese RUT.");
        return clienteDAO.insertar(conexion, cliente);
    }

    private Cliente recuperarClienteExistente(Connection conexion, int id) throws SQLException {
        return clienteDAO.buscarPorId(conexion, id).orElseThrow(() -> new ValidacionException("El cliente asociado no existe."));
    }

    private void validarDisponibilidadCorrelativo(int ultimo) {
        Validador.validarRango(ultimo, 0, 99999, "correlativo");
        if (ultimo == 99999) throw new ValidacionException("No quedan correlativos disponibles.");
    }

    private String construirCodigo(TipoEncargo tipo, int correlativo) {
        Validador.validarNoNulo(tipo, "tipo de encargo");
        Validador.validarRango(correlativo, 1, 99999, "correlativo");
        String prefijo = switch (tipo) { case GAMING -> "G"; case WORKSTATION -> "W"; case OFFICE -> "O"; };
        return String.format(Locale.ROOT, "FRG-%s-%05d", prefijo, correlativo);
    }

    private Encargo reconstruirConIdentidad(Encargo e, String codigo, Cliente cliente) {
        return switch (e.getTipo()) {
            case GAMING -> {
                if (!(e instanceof EncargoGaming g)) throw new ValidacionException("Subtipo Gaming incompatible.");
                yield new EncargoGaming(codigo, cliente, e.getProcesador(), e.getRam(), e.getAlmacenamiento(), e.getCostoBase(),
                        e.getEstado(), g.getResolucion(), g.getGamaGrafica());
            }
            case WORKSTATION -> {
                if (!(e instanceof EncargoWorkstation w)) throw new ValidacionException("Subtipo Workstation incompatible.");
                yield new EncargoWorkstation(codigo, cliente, e.getProcesador(), e.getRam(), e.getAlmacenamiento(), e.getCostoBase(),
                        e.getEstado(), w.getCargaTrabajo(), w.isMemoriaECC());
            }
            case OFFICE -> {
                if (!(e instanceof EncargoOffice o)) throw new ValidacionException("Subtipo Office incompatible.");
                yield new EncargoOffice(codigo, cliente, e.getProcesador(), e.getRam(), e.getAlmacenamiento(), e.getCostoBase(),
                        e.getEstado(), o.getCantidadMonitores(), o.isWifi());
            }
        };
    }

    private void validarCambioTipo(Encargo vigente, Encargo solicitado) {
        if (vigente.getTipo() != solicitado.getTipo()) throw new ValidacionException("No se permite cambiar el subtipo del encargo.");
    }

    private String normalizarBusqueda(String texto) { return texto == null ? "" : texto.strip().toLowerCase(Locale.ROOT); }

    private boolean coincideBusqueda(Encargo e, String consulta) {
        if (consulta.isEmpty()) return true;
        Cliente c = e.getCliente();
        String rut = consulta.replace(".", "");
        return normalizarBusqueda(e.getCodigo()).contains(consulta)
                || normalizarBusqueda(c.getNombreCompleto()).contains(consulta)
                || (!rut.isEmpty() && normalizarBusqueda(c.getRut()).contains(rut));
    }
}