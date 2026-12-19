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
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.NivelResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class NivelService {
    private static final String SELECT = "SELECT * FROM core.tb_nivel WHERE id_edificio = :padre AND fecha_eliminacion IS NULL";
    private final JdbcClient jdbc;
    private final AutorizacionInstitucional autorizacion;
    public NivelService(JdbcClient jdbc, AutorizacionInstitucional autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }

    @Transactional(readOnly = true)
    public List<NivelResponse> listar(long sede, long local, long edificio, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoPadre(sede, local, edificio);
        return jdbc.sql(SELECT + " ORDER BY orden, codigo")
                .param("padre", edificio).query(NivelService::mapear).list();
    }

    @Transactional(readOnly = true)
    public NivelResponse consultar(long sede, long local, long edificio, long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoPadre(sede, local, edificio);
        return buscar(edificio, id);
    }

    @Transactional
    public NivelResponse crear(long sede, long local, long edificio, String nombre, String descripcion, Integer orden, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        String n = validar(() -> ReglasInfraestructura.nombre(nombre));
        String d = validar(() -> ReglasInfraestructura.descripcion(descripcion));
        int posicion = validar(() -> ReglasInfraestructura.orden(orden));
        bloquearInstitucion();
        if (!estadoPadre(sede, local, edificio)) throw conflicto("Active primero la jerarquia superior");
        if (jdbc.sql("SELECT es_automatico FROM core.tb_edificio WHERE id_edificio = :id")
                .param("id", edificio).query(Boolean.class).single())
            throw conflicto("No se pueden agregar niveles a la ubicacion automatica");
        var codigos = jdbc.sql("SELECT codigo FROM core.tb_nivel WHERE id_edificio = :padre")
                .param("padre", edificio).query(String.class).list();
        final String codigo;
        try { codigo = ReglasInfraestructura.siguiente("N", codigos); }
        catch (IllegalStateException e) { throw conflicto(e.getMessage()); }
        try {
            long id = jdbc.sql("""
                    INSERT INTO core.tb_nivel (id_edificio, codigo, nombre, descripcion, orden, creado_por, actualizado_por)
                    VALUES (:padre, :codigo, :nombre, :descripcion, :orden, :actor, :actor) RETURNING id_nivel
                    """).param("padre", edificio).param("codigo", codigo).param("nombre", n)
                    .param("descripcion", d, Types.VARCHAR).param("orden", posicion).param("actor", actor).query(Long.class).single();
            return buscar(edificio, id);
        } catch (DuplicateKeyException e) { throw conflicto("Codigo ya reservado"); }
    }

    @Transactional
    public NivelResponse actualizar(long sede, long local, long edificio, long id, String nombre, String descripcion, Integer orden, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        String n = validar(() -> ReglasInfraestructura.nombre(nombre));
        String d = validar(() -> ReglasInfraestructura.descripcion(descripcion));
        int posicion = validar(() -> ReglasInfraestructura.orden(orden));
        bloquearInstitucion();
        estadoPadre(sede, local, edificio);
        exigirManual(buscar(edificio, id));
        jdbc.sql("""
                UPDATE core.tb_nivel SET nombre = :nombre, descripcion = :descripcion, orden = :orden,
                    actualizado_por = :actor, fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_edificio = :padre AND id_nivel = :id AND fecha_eliminacion IS NULL
                """).param("nombre", n).param("descripcion", d, Types.VARCHAR).param("orden", posicion)
                .param("actor", actor).param("padre", edificio).param("id", id).update();
        return buscar(edificio, id);
    }

    @Transactional
    public NivelResponse cambiarEstado(long sede, long local, long edificio, long id, boolean activo, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        boolean padreActivo = estadoPadre(sede, local, edificio);
        var actual = buscar(edificio, id);
        exigirManual(actual);
        if (activo && !padreActivo) throw conflicto("Active primero la jerarquia superior");
        if (actual.activo() == activo) return actual;
        if (!activo && jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM core.tb_ambiente WHERE id_nivel = :id
                    AND fecha_eliminacion IS NULL AND estado <> 'INACTIVO')
                """).param("id", id).query(Boolean.class).single())
            throw conflicto("Desactive primero los elementos dependientes");
        jdbc.sql("""
                UPDATE core.tb_nivel SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_edificio = :padre AND id_nivel = :id AND fecha_eliminacion IS NULL
                """).param("activo", activo).param("actor", actor).param("padre", edificio).param("id", id).update();
        return buscar(edificio, id);
    }

    @Transactional
    public void eliminar(long sede, long local, long edificio, long id, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        estadoPadre(sede, local, edificio);
        var actual = buscar(edificio, id);
        exigirManual(actual);
        if (actual.activo()) throw conflicto("Desactive primero el registro");
        if (jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM core.tb_ambiente WHERE id_nivel = :id AND fecha_eliminacion IS NULL)
                """).param("id", id).query(Boolean.class).single())
            throw conflicto("Elimine primero los elementos dependientes vigentes");
        int filas = jdbc.sql("""
                UPDATE core.tb_nivel SET fecha_eliminacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, statement_timestamp())
                WHERE id_edificio = :padre AND id_nivel = :id AND fecha_eliminacion IS NULL AND NOT activo
                """).param("actor", actor).param("padre", edificio).param("id", id).update();
        if (filas != 1) throw conflicto("El registro cambio de estado");
    }

    private boolean estadoPadre(long sede, long local, long edificio) {
        return jdbc.sql("""
                SELECT s.activo AND l.activo AND e.activo FROM core.tb_edificio e
                JOIN core.tb_local l ON l.id_local = e.id_local
                JOIN core.tb_sede s ON s.id_sede = l.id_sede
                WHERE s.id_institucion = 1 AND s.id_sede = :sede AND l.id_local = :local
                    AND e.id_edificio = :edificio AND s.fecha_eliminacion IS NULL
                    AND l.fecha_eliminacion IS NULL AND e.fecha_eliminacion IS NULL
                """).param("sede", sede).param("local", local).param("edificio", edificio).query(Boolean.class).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Jerarquia superior no encontrada"));
    }
    private NivelResponse buscar(long padre, long id) {
        return jdbc.sql(SELECT + " AND id_nivel = :id").param("padre", padre).param("id", id)
                .query(NivelService::mapear).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Nivel no encontrado"));
    }
    private static void exigirManual(NivelResponse registro) {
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
    private static NivelResponse mapear(ResultSet rs, int fila) throws SQLException {
        return new NivelResponse(rs.getLong("id_nivel"), rs.getLong("id_edificio"), rs.getString("codigo"),
                rs.getString("nombre"), rs.getString("descripcion"), rs.getInt("orden"), rs.getBoolean("activo"),
                rs.getObject("fecha_creacion", OffsetDateTime.class), rs.getObject("fecha_actualizacion", OffsetDateTime.class),
                rs.getLong("creado_por"), rs.getLong("actualizado_por"), rs.getBoolean("es_automatico"));
    }
}
