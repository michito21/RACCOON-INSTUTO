package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.server.ResponseStatusException;

/** Solo bajo la transaccion y el bloqueo institucional de los servicios llamantes. */
final class UbicacionAutomatica {
    private UbicacionAutomatica() { }
    record Ruta(long edificio, long nivel) { }

    static Ruta resolver(JdbcClient jdbc, long local, long actor) {
        var existente = jdbc.sql("""
                SELECT id_edificio FROM core.tb_edificio WHERE id_local = :local AND es_automatico
                """).param("local", local).query(Long.class).optional();
        if (existente.isPresent()) {
            return jdbc.sql("""
                    SELECT e.id_edificio, n.id_nivel FROM core.tb_edificio e
                    JOIN core.tb_nivel n ON n.id_edificio = e.id_edificio AND n.es_automatico
                    WHERE e.id_edificio = :id AND e.activo AND n.activo
                        AND e.fecha_eliminacion IS NULL AND n.fecha_eliminacion IS NULL
                    """).param("id", existente.get()).query((rs, f) ->
                    new Ruta(rs.getLong("id_edificio"), rs.getLong("id_nivel"))).optional()
                    .orElseThrow(() -> conflicto("Ubicacion automatica no disponible; revise su integridad"));
        }
        var codigos = jdbc.sql("SELECT codigo FROM core.tb_edificio WHERE id_local = :local")
                .param("local", local).query(String.class).list();
        final String codigo;
        try { codigo = ReglasInfraestructura.siguiente("EDI-", codigos); }
        catch (IllegalStateException e) { throw conflicto(e.getMessage()); }
        long edificio = jdbc.sql("""
                INSERT INTO core.tb_edificio (id_local, codigo, nombre, es_automatico, creado_por, actualizado_por)
                VALUES (:local, :codigo, 'Ubicacion general', TRUE, :actor, :actor) RETURNING id_edificio
                """).param("local", local).param("codigo", codigo).param("actor", actor).query(Long.class).single();
        long nivel = jdbc.sql("""
                INSERT INTO core.tb_nivel (id_edificio, codigo, nombre, es_automatico, creado_por, actualizado_por)
                VALUES (:edificio, 'N01', 'Sin piso especificado', TRUE, :actor, :actor) RETURNING id_nivel
                """).param("edificio", edificio).param("actor", actor).query(Long.class).single();
        return new Ruta(edificio, nivel);
    }

    static void verificarDependencias(JdbcClient jdbc, long local, boolean eliminar) {
        if (jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM core.tb_ambiente a
                    JOIN core.tb_nivel n ON n.id_nivel = a.id_nivel
                    JOIN core.tb_edificio e ON e.id_edificio = n.id_edificio
                    WHERE e.id_local = :local AND e.es_automatico AND a.fecha_eliminacion IS NULL
                        AND (:eliminar OR a.estado <> 'INACTIVO'))
                """).param("local", local).param("eliminar", eliminar).query(Boolean.class).single())
            throw conflicto(eliminar ? "Elimine primero los ambientes vigentes del local" :
                    "Desactive primero los ambientes activos o en mantenimiento del local");
    }

    static void cambiarEstado(JdbcClient jdbc, long local, long actor, boolean activo) {
        // Al activar, padre primero; al desactivar, hijo primero.
        if (activo) estadoEdificio(jdbc, local, actor, true);
        jdbc.sql("""
                UPDATE core.tb_nivel n SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(n.fecha_actualizacion, clock_timestamp())
                FROM core.tb_edificio e WHERE e.id_edificio = n.id_edificio AND e.id_local = :local
                    AND e.es_automatico AND n.es_automatico AND e.fecha_eliminacion IS NULL
                    AND n.fecha_eliminacion IS NULL AND n.activo <> :activo
                """).param("local", local).param("actor", actor).param("activo", activo).update();
        if (!activo) estadoEdificio(jdbc, local, actor, false);
    }
    private static void estadoEdificio(JdbcClient jdbc, long local, long actor, boolean activo) {
        jdbc.sql("""
                UPDATE core.tb_edificio SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_local = :local AND es_automatico AND fecha_eliminacion IS NULL AND activo <> :activo
                """).param("local", local).param("actor", actor).param("activo", activo).update();
    }

    static void eliminar(JdbcClient jdbc, long local, long actor) {
        verificarDependencias(jdbc, local, true);
        cambiarEstado(jdbc, local, actor, false);
        jdbc.sql("""
                UPDATE core.tb_nivel n SET fecha_eliminacion = GREATEST(n.fecha_actualizacion, statement_timestamp()),
                    fecha_actualizacion = GREATEST(n.fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor
                FROM core.tb_edificio e WHERE e.id_edificio = n.id_edificio AND e.id_local = :local
                    AND e.es_automatico AND n.es_automatico AND n.fecha_eliminacion IS NULL
                """).param("local", local).param("actor", actor).update();
        jdbc.sql("""
                UPDATE core.tb_edificio SET fecha_eliminacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    fecha_actualizacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor
                WHERE id_local = :local AND es_automatico AND fecha_eliminacion IS NULL
                """).param("local", local).param("actor", actor).update();
    }
    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }
}
