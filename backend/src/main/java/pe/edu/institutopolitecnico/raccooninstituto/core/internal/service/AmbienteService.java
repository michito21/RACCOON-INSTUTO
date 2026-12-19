package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.AmbienteResponse;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.AmbienteLocalResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class AmbienteService {
    private static final String SELECT = "SELECT * FROM core.tb_ambiente WHERE id_nivel = :nivel AND fecha_eliminacion IS NULL";
    private final JdbcClient jdbc;
    private final AutorizacionInstitucional autorizacion;
    public AmbienteService(JdbcClient jdbc, AutorizacionInstitucional autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }
    private record Tipo(String codigo, boolean activo) { }
    private record Datos(long tipo, String nombre, String descripcion, Integer aforo, Integer capacidad) { }

    @Transactional(readOnly = true)
    public List<AmbienteResponse> listar(long sede, long local, long edificio, long nivel, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoPadre(sede, local, edificio, nivel);
        return jdbc.sql(SELECT + " ORDER BY codigo").param("nivel", nivel).query(AmbienteService::mapear).list();
    }
    @Transactional(readOnly = true)
    public AmbienteResponse consultar(long sede, long local, long edificio, long nivel, long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoPadre(sede, local, edificio, nivel);
        return buscar(nivel, id);
    }
    @Transactional
    public AmbienteResponse crear(long sede, long local, long edificio, long nivel, Long tipo,
            String nombre, String descripcion, Integer aforo, Integer capacidad, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        Datos d = datos(tipo, nombre, descripcion, aforo, capacidad);
        bloquearInstitucion();
        if (!estadoPadre(sede, local, edificio, nivel)) throw conflicto("Active primero la jerarquia superior");
        Tipo t = buscarTipo(d.tipo());
        if (!t.activo()) throw conflicto("El tipo de ambiente debe estar activo");
        var existentes = jdbc.sql("SELECT codigo FROM core.tb_ambiente WHERE id_nivel = :nivel AND codigo LIKE :patron")
                .param("nivel", nivel).param("patron", t.codigo() + "-%").query(String.class).list();
        final String codigo;
        try { codigo = ReglasAmbiente.siguiente(t.codigo(), existentes); }
        catch (IllegalStateException e) { throw conflicto(e.getMessage()); }
        try {
            long id = parametros(jdbc.sql("""
                    INSERT INTO core.tb_ambiente (id_nivel, id_tipo_ambiente, codigo, nombre, descripcion,
                        aforo_maximo, capacidad_academica, creado_por, actualizado_por)
                    VALUES (:nivel, :tipo, :codigo, :nombre, :descripcion, :aforo, :capacidad, :actor, :actor)
                    RETURNING id_ambiente
                    """), d).param("nivel", nivel).param("tipo", d.tipo()).param("codigo", codigo)
                    .param("actor", actor).query(Long.class).single();
            return buscar(nivel, id);
        } catch (DuplicateKeyException e) { throw conflicto("Codigo de ambiente ya reservado"); }
    }
    @Transactional
    public AmbienteResponse actualizar(long sede, long local, long edificio, long nivel, long id, Long tipo,
            String nombre, String descripcion, Integer aforo, Integer capacidad, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        Datos d = datos(tipo, nombre, descripcion, aforo, capacidad);
        bloquearInstitucion();
        estadoPadre(sede, local, edificio, nivel);
        var actual = buscar(nivel, id);
        if (actual.idTipoAmbiente() != d.tipo()) throw conflicto("El tipo asignado no se puede modificar");
        parametros(jdbc.sql("""
                UPDATE core.tb_ambiente SET nombre = :nombre, descripcion = :descripcion,
                    aforo_maximo = :aforo, capacidad_academica = :capacidad,
                    actualizado_por = :actor, fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_nivel = :nivel AND id_ambiente = :id AND fecha_eliminacion IS NULL
                """), d).param("actor", actor).param("nivel", nivel).param("id", id).update();
        return buscar(nivel, id);
    }
    @Transactional
    public AmbienteResponse cambiarEstado(long sede, long local, long edificio, long nivel, long id, String estado, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        String nuevo = validar(() -> ReglasAmbiente.estado(estado));
        bloquearInstitucion();
        boolean padreActivo = estadoPadre(sede, local, edificio, nivel);
        var actual = buscar(nivel, id);
        if (!"INACTIVO".equals(nuevo)) {
            if (!padreActivo) throw conflicto("Active primero la jerarquia superior");
            if (!buscarTipo(actual.idTipoAmbiente()).activo()) throw conflicto("Active primero el tipo de ambiente");
        }
        if (actual.estado().equals(nuevo)) return actual;
        jdbc.sql("""
                UPDATE core.tb_ambiente SET estado = :estado, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_nivel = :nivel AND id_ambiente = :id AND fecha_eliminacion IS NULL
                """).param("estado", nuevo).param("actor", actor).param("nivel", nivel).param("id", id).update();
        return buscar(nivel, id);
    }
    @Transactional
    public void eliminar(long sede, long local, long edificio, long nivel, long id, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        estadoPadre(sede, local, edificio, nivel);
        if (!"INACTIVO".equals(buscar(nivel, id).estado())) throw conflicto("Desactive primero el ambiente");
        int filas = jdbc.sql("""
                UPDATE core.tb_ambiente SET fecha_eliminacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, statement_timestamp())
                WHERE id_nivel = :nivel AND id_ambiente = :id AND fecha_eliminacion IS NULL AND estado = 'INACTIVO'
                """).param("actor", actor).param("nivel", nivel).param("id", id).update();
        if (filas != 1) throw conflicto("El ambiente cambio de estado");
    }
    private static final String SELECT_LOCAL = """
            SELECT a.*, e.id_edificio, e.nombre AS nombre_edificio, n.nombre AS nombre_nivel,
                n.es_automatico, t.nombre AS nombre_tipo
            FROM core.tb_ambiente a JOIN core.tb_nivel n ON n.id_nivel = a.id_nivel
            JOIN core.tb_edificio e ON e.id_edificio = n.id_edificio
            JOIN core.tb_local l ON l.id_local = e.id_local
            JOIN core.tb_sede s ON s.id_sede = l.id_sede
            JOIN core.tb_tipo_ambiente t ON t.id_tipo_ambiente = a.id_tipo_ambiente
            WHERE s.id_institucion = 1 AND s.id_sede = :sede AND l.id_local = :local
                AND s.fecha_eliminacion IS NULL AND l.fecha_eliminacion IS NULL
                AND e.fecha_eliminacion IS NULL AND n.fecha_eliminacion IS NULL
                AND a.fecha_eliminacion IS NULL AND t.fecha_eliminacion IS NULL
            """;

    @Transactional(readOnly = true)
    public List<AmbienteLocalResponse> listarLocal(long sede, long local, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoLocal(sede, local);
        return jdbc.sql(SELECT_LOCAL + " ORDER BY a.nombre, a.id_ambiente")
                .param("sede", sede).param("local", local).query(AmbienteService::mapearLocal).list();
    }
    @Transactional(readOnly = true)
    public AmbienteLocalResponse consultarLocal(long sede, long local, long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        return buscarLocal(sede, local, id);
    }
    @Transactional
    public AmbienteLocalResponse crearLocal(long sede, long local, Long nivel, Long tipo,
            String nombre, String descripcion, Integer aforo, Integer capacidad, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        Datos d = datos(tipo, nombre, descripcion, aforo, capacidad);
        bloquearInstitucion();
        if (!estadoLocal(sede, local)) throw conflicto("Active primero la sede y el local");
        if (!buscarTipo(d.tipo()).activo()) throw conflicto("El tipo de ambiente debe estar activo");
        var ruta = nivel == null ? UbicacionAutomatica.resolver(jdbc, local, actor) : nivelExplicito(local, nivel);
        // La transaccion externa ya esta activa; se reutilizan las reglas y el alta existente.
        var a = crear(sede, local, ruta.edificio(), ruta.nivel(), tipo, nombre, descripcion, aforo, capacidad, usuario);
        return buscarLocal(sede, local, a.idAmbiente());
    }
    @Transactional
    public AmbienteLocalResponse actualizarLocal(long sede, long local, long id, Long nivel, Long tipo,
            String nombre, String descripcion, Integer aforo, Integer capacidad, IdentidadAutenticada usuario) {
        administrador(usuario);
        bloquearInstitucion();
        var actual = buscarLocal(sede, local, id);
        if (nivel != null && nivel.longValue() != actual.ambiente().idNivel())
            throw conflicto("No se permite trasladar un ambiente a otro nivel");
        actualizar(sede, local, actual.idEdificio(), actual.ambiente().idNivel(), id, tipo,
                nombre, descripcion, aforo, capacidad, usuario);
        return buscarLocal(sede, local, id);
    }
    @Transactional
    public AmbienteLocalResponse cambiarEstadoLocal(long sede, long local, long id, String estado, IdentidadAutenticada usuario) {
        administrador(usuario);
        bloquearInstitucion();
        var actual = buscarLocal(sede, local, id);
        cambiarEstado(sede, local, actual.idEdificio(), actual.ambiente().idNivel(), id, estado, usuario);
        return buscarLocal(sede, local, id);
    }
    @Transactional
    public void eliminarLocal(long sede, long local, long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        bloquearInstitucion();
        var actual = buscarLocal(sede, local, id);
        eliminar(sede, local, actual.idEdificio(), actual.ambiente().idNivel(), id, usuario);
    }
    private AmbienteLocalResponse buscarLocal(long sede, long local, long id) {
        return jdbc.sql(SELECT_LOCAL + " AND a.id_ambiente = :id")
                .param("sede", sede).param("local", local).param("id", id).query(AmbienteService::mapearLocal)
                .optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ambiente no encontrado en el local"));
    }
    private boolean estadoLocal(long sede, long local) {
        return jdbc.sql("""
                SELECT s.activo AND l.activo FROM core.tb_local l JOIN core.tb_sede s ON s.id_sede = l.id_sede
                WHERE s.id_institucion = 1 AND s.id_sede = :sede AND l.id_local = :local
                    AND s.fecha_eliminacion IS NULL AND l.fecha_eliminacion IS NULL
                """).param("sede", sede).param("local", local).query(Boolean.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Local no encontrado"));
    }
    private UbicacionAutomatica.Ruta nivelExplicito(long local, long nivel) {
        return jdbc.sql("""
                SELECT e.id_edificio, n.id_nivel FROM core.tb_nivel n JOIN core.tb_edificio e ON e.id_edificio = n.id_edificio
                WHERE e.id_local = :local AND n.id_nivel = :nivel AND NOT n.es_automatico
                    AND e.fecha_eliminacion IS NULL AND n.fecha_eliminacion IS NULL
                """).param("local", local).param("nivel", nivel).query((rs, f) ->
                new UbicacionAutomatica.Ruta(rs.getLong("id_edificio"), rs.getLong("id_nivel"))).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nivel explicito no encontrado en el local"));
    }
    private static AmbienteLocalResponse mapearLocal(ResultSet rs, int fila) throws SQLException {
        return new AmbienteLocalResponse(mapear(rs, fila), rs.getLong("id_edificio"), rs.getString("nombre_edificio"),
                rs.getString("nombre_nivel"), rs.getBoolean("es_automatico"), rs.getString("nombre_tipo"));
    }

    private boolean estadoPadre(long sede, long local, long edificio, long nivel) {
        return jdbc.sql("""
                SELECT s.activo AND l.activo AND e.activo AND n.activo FROM core.tb_nivel n
                JOIN core.tb_edificio e ON e.id_edificio = n.id_edificio
                JOIN core.tb_local l ON l.id_local = e.id_local
                JOIN core.tb_sede s ON s.id_sede = l.id_sede
                WHERE s.id_institucion = 1 AND s.id_sede = :sede AND l.id_local = :local
                    AND e.id_edificio = :edificio AND n.id_nivel = :nivel
                    AND s.fecha_eliminacion IS NULL AND l.fecha_eliminacion IS NULL
                    AND e.fecha_eliminacion IS NULL AND n.fecha_eliminacion IS NULL
                """).param("sede", sede).param("local", local).param("edificio", edificio).param("nivel", nivel)
                .query(Boolean.class).optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jerarquia superior no encontrada"));
    }
    private Tipo buscarTipo(long id) {
        return jdbc.sql("SELECT codigo, activo FROM core.tb_tipo_ambiente WHERE id_tipo_ambiente = :id AND fecha_eliminacion IS NULL")
                .param("id", id).query((rs, fila) -> new Tipo(rs.getString("codigo"), rs.getBoolean("activo")))
                .optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tipo de ambiente no encontrado"));
    }
    private AmbienteResponse buscar(long nivel, long id) {
        return jdbc.sql(SELECT + " AND id_ambiente = :id").param("nivel", nivel).param("id", id)
                .query(AmbienteService::mapear).optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ambiente no encontrado"));
    }
    private long administrador(IdentidadAutenticada usuario) {
        return autorizacion.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }
    private void bloquearInstitucion() {
        jdbc.sql("SELECT id_institucion FROM core.tb_institucion WHERE id_institucion = 1 FOR UPDATE")
                .query(Long.class).optional().orElseThrow(() -> conflicto("Primero configure la institucion"));
    }
    private static <T> T validar(Supplier<T> proveedor) {
        try { return proveedor.get(); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()); }
    }
    private static Datos datos(Long tipo, String nombre, String descripcion, Integer aforo, Integer capacidad) {
        return validar(() -> {
            ReglasAmbiente.capacidades(aforo, capacidad);
            return new Datos(ReglasAmbiente.tipo(tipo), ReglasInfraestructura.nombre(nombre),
                    ReglasInfraestructura.descripcion(descripcion), aforo, capacidad);
        });
    }
    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }
    private static JdbcClient.StatementSpec parametros(JdbcClient.StatementSpec q, Datos d) {
        return q.param("nombre", d.nombre()).param("descripcion", d.descripcion(), Types.VARCHAR)
                .param("aforo", d.aforo(), Types.INTEGER).param("capacidad", d.capacidad(), Types.INTEGER);
    }
    private static AmbienteResponse mapear(ResultSet rs, int fila) throws SQLException {
        return new AmbienteResponse(rs.getLong("id_ambiente"), rs.getLong("id_nivel"), rs.getLong("id_tipo_ambiente"),
                rs.getString("codigo"), rs.getString("nombre"), rs.getString("descripcion"), rs.getString("estado"),
                rs.getObject("aforo_maximo", Integer.class), rs.getObject("capacidad_academica", Integer.class),
                rs.getObject("fecha_creacion", OffsetDateTime.class), rs.getObject("fecha_actualizacion", OffsetDateTime.class),
                rs.getLong("creado_por"), rs.getLong("actualizado_por"));
    }
}
