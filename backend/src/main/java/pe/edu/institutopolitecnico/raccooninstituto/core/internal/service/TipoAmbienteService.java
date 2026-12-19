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

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.TipoAmbienteResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class TipoAmbienteService {
    private static final String SELECT = "SELECT * FROM core.tb_tipo_ambiente WHERE fecha_eliminacion IS NULL";
    private final JdbcClient jdbc;
    private final AutorizacionInstitucional autorizacion;

    public TipoAmbienteService(JdbcClient jdbc, AutorizacionInstitucional autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }

    @Transactional(readOnly = true)
    public List<TipoAmbienteResponse> listar(IdentidadAutenticada usuario) {
        administrador(usuario);
        return jdbc.sql(SELECT + " ORDER BY activo DESC, nombre, codigo")
                .query(TipoAmbienteService::mapear).list();
    }

    @Transactional(readOnly = true)
    public TipoAmbienteResponse consultar(long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        return buscar(id);
    }

    @Transactional
    public TipoAmbienteResponse crear(String codigo, String nombre, String descripcion, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        String c = validar(() -> ValidacionTipoAmbiente.codigo(codigo));
        String n = validar(() -> ValidacionTipoAmbiente.nombre(nombre));
        String d = validar(() -> ValidacionTipoAmbiente.descripcion(descripcion));
        bloquearInstitucion();
        try {
            long id = jdbc.sql("""
                    INSERT INTO core.tb_tipo_ambiente (codigo, nombre, descripcion, creado_por, actualizado_por)
                    VALUES (:codigo, :nombre, :descripcion, :actor, :actor) RETURNING id_tipo_ambiente
                    """).param("codigo", c).param("nombre", n).param("descripcion", d, Types.VARCHAR)
                    .param("actor", actor).query(Long.class).single();
            return buscar(id);
        } catch (DuplicateKeyException e) {
            throw conflicto("Codigo de tipo de ambiente ya reservado");
        }
    }

    @Transactional
    public TipoAmbienteResponse actualizar(long id, String nombre, String descripcion, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        String n = validar(() -> ValidacionTipoAmbiente.nombre(nombre));
        String d = validar(() -> ValidacionTipoAmbiente.descripcion(descripcion));
        bloquearInstitucion();
        buscar(id);
        jdbc.sql("""
                UPDATE core.tb_tipo_ambiente SET nombre = :nombre, descripcion = :descripcion,
                    actualizado_por = :actor, fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_tipo_ambiente = :id AND fecha_eliminacion IS NULL
                """).param("nombre", n).param("descripcion", d, Types.VARCHAR)
                .param("actor", actor).param("id", id).update();
        return buscar(id);
    }

    @Transactional
    public TipoAmbienteResponse cambiarEstado(long id, boolean activo, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        TipoAmbienteResponse actual = buscar(id);
        if (actual.activo() == activo) return actual;
        if (!activo && tieneAmbientes(id, true)) {
            throw conflicto("Desactive primero los ambientes activos o en mantenimiento de este tipo");
        }
        jdbc.sql("""
                UPDATE core.tb_tipo_ambiente SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_tipo_ambiente = :id AND fecha_eliminacion IS NULL
                """).param("activo", activo).param("actor", actor).param("id", id).update();
        return buscar(id);
    }

    @Transactional
    public void eliminar(long id, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        if (buscar(id).activo()) throw conflicto("Desactive primero el tipo de ambiente");
        if (tieneAmbientes(id, false)) throw conflicto("Existen ambientes vigentes de este tipo");
        int filas = jdbc.sql("""
                UPDATE core.tb_tipo_ambiente SET fecha_eliminacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, statement_timestamp())
                WHERE id_tipo_ambiente = :id AND fecha_eliminacion IS NULL AND NOT activo
                """).param("actor", actor).param("id", id).update();
        if (filas != 1) throw conflicto("El tipo de ambiente cambio de estado");
    }

    private boolean tieneAmbientes(long id, boolean soloOperativos) {
        String filtro = soloOperativos ? " AND estado IN ('ACTIVO', 'MANTENIMIENTO')" : "";
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM core.tb_ambiente WHERE id_tipo_ambiente = :id"
                + " AND fecha_eliminacion IS NULL" + filtro + ")")
                .param("id", id).query(Boolean.class).single();
    }

    private TipoAmbienteResponse buscar(long id) {
        return jdbc.sql(SELECT + " AND id_tipo_ambiente = :id").param("id", id)
                .query(TipoAmbienteService::mapear).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Tipo de ambiente no encontrado"));
    }

    private long administrador(IdentidadAutenticada usuario) {
        return autorizacion.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }

    // Mismo bloqueo institucional que SedeService y LocalService.
    private void bloquearInstitucion() {
        jdbc.sql("SELECT id_institucion FROM core.tb_institucion WHERE id_institucion = 1 FOR UPDATE")
                .query(Long.class).optional().orElseThrow(() -> conflicto("Primero configure la institucion"));
    }

    private static String validar(Supplier<String> operacion) {
        try { return operacion.get(); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()); }
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    private static TipoAmbienteResponse mapear(ResultSet rs, int fila) throws SQLException {
        return new TipoAmbienteResponse(rs.getLong("id_tipo_ambiente"), rs.getString("codigo"),
                rs.getString("nombre"), rs.getString("descripcion"), rs.getBoolean("activo"),
                rs.getObject("fecha_creacion", OffsetDateTime.class),
                rs.getObject("fecha_actualizacion", OffsetDateTime.class),
                rs.getLong("creado_por"), rs.getLong("actualizado_por"));
    }
}
