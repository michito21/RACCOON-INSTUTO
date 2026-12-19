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
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.EdificioResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class EdificioService {
    private static final String SELECT = "SELECT * FROM core.tb_edificio WHERE id_local = :padre AND fecha_eliminacion IS NULL";
    private final JdbcClient jdbc;
    private final AutorizacionInstitucional autorizacion;
    public EdificioService(JdbcClient jdbc, AutorizacionInstitucional autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }

    @Transactional(readOnly = true)
    public List<EdificioResponse> listar(long sede, long local, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoPadre(sede, local);
        return jdbc.sql(SELECT + " ORDER BY activo DESC, codigo")
                .param("padre", local).query(EdificioService::mapear).list();
    }

    @Transactional(readOnly = true)
    public EdificioResponse consultar(long sede, long local, long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoPadre(sede, local);
        return buscar(local, id);
    }

    @Transactional
    public EdificioResponse crear(long sede, long local, String nombre, String descripcion, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        String n = validar(() -> ReglasInfraestructura.nombre(nombre));
        String d = validar(() -> ReglasInfraestructura.descripcion(descripcion));
        bloquearInstitucion();
        if (!estadoPadre(sede, local)) throw conflicto("Active primero la jerarquia superior");
        var codigos = jdbc.sql("SELECT codigo FROM core.tb_edificio WHERE id_local = :padre")
                .param("padre", local).query(String.class).list();
        final String codigo;
        try { codigo = ReglasInfraestructura.siguiente("EDI-", codigos); }
        catch (IllegalStateException e) { throw conflicto(e.getMessage()); }
        try {
            long id = jdbc.sql("""
                    INSERT INTO core.tb_edificio (id_local, codigo, nombre, descripcion, creado_por, actualizado_por)
                    VALUES (:padre, :codigo, :nombre, :descripcion, :actor, :actor) RETURNING id_edificio
                    """).param("padre", local).param("codigo", codigo).param("nombre", n)
                    .param("descripcion", d, Types.VARCHAR).param("actor", actor).query(Long.class).single();
            return buscar(local, id);
        } catch (DuplicateKeyException e) { throw conflicto("Codigo ya reservado"); }
    }

    @Transactional
    public EdificioResponse actualizar(long sede, long local, long id, String nombre, String descripcion, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        String n = validar(() -> ReglasInfraestructura.nombre(nombre));
        String d = validar(() -> ReglasInfraestructura.descripcion(descripcion));
        bloquearInstitucion();
        estadoPadre(sede, local);
        exigirManual(buscar(local, id));
        jdbc.sql("""
                UPDATE core.tb_edificio SET nombre = :nombre, descripcion = :descripcion,
                    actualizado_por = :actor, fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_local = :padre AND id_edificio = :id AND fecha_eliminacion IS NULL
                """).param("nombre", n).param("descripcion", d, Types.VARCHAR)
                .param("actor", actor).param("padre", local).param("id", id).update();
        return buscar(local, id);
    }

    @Transactional
    public EdificioResponse cambiarEstado(long sede, long local, long id, boolean activo, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        boolean padreActivo = estadoPadre(sede, local);
        var actual = buscar(local, id);
        exigirManual(actual);
        if (activo && !padreActivo) throw conflicto("Active primero la jerarquia superior");
        if (actual.activo() == activo) return actual;
        if (!activo && jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM core.tb_nivel WHERE id_edificio = :id
                    AND fecha_eliminacion IS NULL AND activo)
                """).param("id", id).query(Boolean.class).single())
            throw conflicto("Desactive primero los elementos dependientes");
        jdbc.sql("""
                UPDATE core.tb_edificio SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_local = :padre AND id_edificio = :id AND fecha_eliminacion IS NULL
                """).param("activo", activo).param("actor", actor).param("padre", local).param("id", id).update();
        return buscar(local, id);
    }

    @Transactional
    public void eliminar(long sede, long local, long id, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        estadoPadre(sede, local);
        var actual = buscar(local, id);
        exigirManual(actual);
        if (actual.activo()) throw conflicto("Desactive primero el registro");
        if (jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM core.tb_nivel WHERE id_edificio = :id AND fecha_eliminacion IS NULL)
                """).param("id", id).query(Boolean.class).single())
            throw conflicto("Elimine primero los elementos dependientes vigentes");
        int filas = jdbc.sql("""
                UPDATE core.tb_edificio SET fecha_eliminacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, statement_timestamp())
                WHERE id_local = :padre AND id_edificio = :id AND fecha_eliminacion IS NULL AND NOT activo
                """).param("actor", actor).param("padre", local).param("id", id).update();
        if (filas != 1) throw conflicto("El registro cambio de estado");
    }

    private boolean estadoPadre(long sede, long local) {
        return jdbc.sql("""
                SELECT s.activo AND l.activo FROM core.tb_local l
                JOIN core.tb_sede s ON s.id_sede = l.id_sede
                WHERE s.id_institucion = 1 AND s.id_sede = :sede AND l.id_local = :local
                    AND s.fecha_eliminacion IS NULL AND l.fecha_eliminacion IS NULL
                """).param("sede", sede).param("local", local).query(Boolean.class).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Jerarquia superior no encontrada"));
    }
    private EdificioResponse buscar(long padre, long id) {
        return jdbc.sql(SELECT + " AND id_edificio = :id").param("padre", padre).param("id", id)
                .query(EdificioService::mapear).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Edificio no encontrado"));
    }
    private static void exigirManual(EdificioResponse registro) {
        if (registro.esAutomatico()) throw conflicto("La ubicacion automatica es gestionada por el sistema");
    }
    private long administrador(IdentidadAutenticada usuario) {
        return autorizacion.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }
    private void bloquearInstitucion() {
        jdbc.sql("SELECT id_institucion FROM core.tb_institucion WHERE id_institucion = 1 FOR UPDATE")
                .query(Long.class).optional().orElseThrow(() -> conflicto("Primero configure la institucion"));
    }
    private static <T> T validar(Supplier<T> proveedor) {
        try { return proveedor.get(); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()); }
    }
    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }
    private static EdificioResponse mapear(ResultSet rs, int fila) throws SQLException {
        return new EdificioResponse(rs.getLong("id_edificio"), rs.getLong("id_local"), rs.getString("codigo"),
                rs.getString("nombre"), rs.getString("descripcion"), rs.getBoolean("activo"),
                rs.getObject("fecha_creacion", OffsetDateTime.class), rs.getObject("fecha_actualizacion", OffsetDateTime.class),
                rs.getLong("creado_por"), rs.getLong("actualizado_por"), rs.getBoolean("es_automatico"));
    }
}
