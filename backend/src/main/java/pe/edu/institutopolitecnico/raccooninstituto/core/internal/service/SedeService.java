package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.SedeResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class SedeService {
    private final JdbcClient jdbc;
    private final AutorizacionInstitucional autorizacion;
    private static final String SELECT = """
            SELECT id_sede, id_institucion, codigo, nombre, principal, activo, pais,
                division_administrativa_1, division_administrativa_2, localidad, direccion,
                codigo_postal, sistema_codigo_ubicacion, codigo_ubicacion, latitud, longitud,
                telefono, correo, fecha_creacion, fecha_actualizacion, creado_por, actualizado_por
            FROM core.tb_sede WHERE id_institucion = 1 AND fecha_eliminacion IS NULL
            """;

    public SedeService(JdbcClient jdbc, AutorizacionInstitucional autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }

    @Transactional(readOnly = true)
    public List<UbigeoPeru.Opcion> ubigeos(IdentidadAutenticada usuario) {
        administrador(usuario);
        return UbigeoPeru.opciones();
    }

    @Transactional(readOnly = true)
    public List<SedeResponse> listar(IdentidadAutenticada usuario) {
        administrador(usuario);
        return jdbc.sql(SELECT + " ORDER BY principal DESC, activo DESC, codigo")
                .query(SedeService::mapear).list();
    }

    @Transactional(readOnly = true)
    public SedeResponse consultar(long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        return buscar(id);
    }

    @Transactional
    public SedeResponse crear(DatosSede datos, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        DatosSede d = validar(datos);
        if (d.codigo() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El codigo se genera automaticamente");
        }
        final String prefijo;
        try {
            prefijo = CodigoSede.prefijoParaSede(d.localidad(), d.nombre());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        bloquearInstitucion();
        // El bloqueo institucional serializa la lectura del correlativo y el INSERT.
        List<String> codigos = jdbc.sql("""
                SELECT codigo FROM core.tb_sede
                WHERE id_institucion = 1 AND codigo LIKE :patron
                """).param("patron", prefijo + "-%").query(String.class).list();
        try {
            d = conCodigo(d, CodigoSede.siguiente(prefijo, codigos));
        } catch (IllegalStateException e) {
            throw conflicto(e.getMessage());
        }
        try {
            long id = parametros(jdbc.sql("""
                    INSERT INTO core.tb_sede (id_institucion, codigo, nombre, pais,
                        localidad, creado_por, actualizado_por)
                    VALUES (1, :codigo, :nombre, :pais, :localidad, :actor, :actor)
                    RETURNING id_sede
                    """), d).param("actor", actor).query(Long.class).single();
            return buscar(id);
        } catch (DuplicateKeyException e) {
            throw conflicto("Codigo de sede ya registrado");
        }
    }

    @Transactional
    public SedeResponse actualizar(long id, DatosSede datos, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        DatosSede d = validar(datos);
        bloquearInstitucion();
        SedeResponse actual = buscar(id);
        if (d.codigo() != null && !d.codigo().equals(actual.datos().codigo())) {
            throw conflicto("El codigo de sede no se puede modificar");
        }
        d = conCodigo(d, actual.datos().codigo());
        try {
            parametros(jdbc.sql("""
                    UPDATE core.tb_sede SET codigo = :codigo, nombre = :nombre, pais = :pais,
                        localidad = :localidad,
                        actualizado_por = :actor,
                        fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                    WHERE id_institucion = 1 AND id_sede = :id
                    """), d).param("actor", actor).param("id", id).update();
            return buscar(id);
        } catch (DuplicateKeyException e) {
            throw conflicto("Codigo de sede ya registrado");
        }
    }

    @Transactional
    public SedeResponse cambiarEstado(long id, boolean activo, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        SedeResponse actual = buscar(id);
        if (actual.activo() == activo) return actual;
        if (!activo && actual.principal()) {
            throw conflicto("Asigne otra sede principal antes de desactivar esta sede");
        }
        if (!activo && existenLocales(id, true)) {
            throw conflicto("Desactive los locales activos antes de desactivar la sede");
        }
        jdbc.sql("""
                UPDATE core.tb_sede SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_institucion = 1 AND id_sede = :id
                """).param("activo", activo).param("actor", actor).param("id", id).update();
        return buscar(id);
    }

    @Transactional
    public SedeResponse designarPrincipal(long id, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        SedeResponse actual = buscar(id);
        if (!actual.activo()) throw conflicto("La sede principal debe estar activa");
        if (actual.principal()) return actual;
        // Ambas escrituras en la misma transaccion, serializadas por institucion.
        jdbc.sql("""
                UPDATE core.tb_sede SET principal = FALSE, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_institucion = 1 AND principal AND id_sede <> :id
                """).param("actor", actor).param("id", id).update();
        try {
            jdbc.sql("""
                    UPDATE core.tb_sede SET principal = TRUE, actualizado_por = :actor,
                        fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                    WHERE id_institucion = 1 AND id_sede = :id
                    """).param("actor", actor).param("id", id).update();
        } catch (DuplicateKeyException e) {
            throw conflicto("Conflicto al designar sede principal");
        }
        return buscar(id);
    }

    @Transactional
    public void eliminar(long id, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        SedeResponse actual = buscar(id);
        if (actual.activo() || actual.principal()) {
            throw conflicto("Desactive la sede y retire su condicion de principal antes de eliminarla");
        }
        if (existenLocales(id, false)) {
            throw conflicto("Elimine los locales vigentes antes de eliminar la sede");
        }
        // Baja logica: conserva el identificador, codigo y referencias historicas.
        int filas = jdbc.sql("""
                UPDATE core.tb_sede SET fecha_eliminacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, statement_timestamp())
                WHERE id_institucion = 1 AND id_sede = :id AND fecha_eliminacion IS NULL
                    AND NOT activo AND NOT principal
                """).param("actor", actor).param("id", id).update();
        if (filas != 1) throw conflicto("La sede cambio de estado; actualice el directorio");
    }

    private boolean existenLocales(long id, boolean soloActivos) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM core.tb_local "
                + "WHERE id_sede = :id AND fecha_eliminacion IS NULL"
                + (soloActivos ? " AND activo" : "") + ")")
                .param("id", id).query(Boolean.class).single();
    }

    private long administrador(IdentidadAutenticada usuario) {
        return autorizacion.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }

    private void bloquearInstitucion() {
        jdbc.sql("SELECT id_institucion FROM core.tb_institucion WHERE id_institucion = 1 FOR UPDATE")
                .query(Long.class).optional().orElseThrow(() -> conflicto("Primero configure la institucion"));
    }

    private SedeResponse buscar(long id) {
        return jdbc.sql(SELECT + " AND id_sede = :id").param("id", id)
                .query(SedeService::mapear).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Sede no encontrada"));
    }

    private static DatosSede validar(DatosSede datos) {
        try {
            return ValidacionSede.normalizarOrganizativa(datos);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    private static DatosSede conCodigo(DatosSede d, String codigo) {
        return new DatosSede(codigo, d.nombre(), d.pais(), d.divisionAdministrativa1(),
                d.divisionAdministrativa2(), d.localidad(), d.direccion(), d.codigoPostal(),
                d.sistemaCodigoUbicacion(), d.codigoUbicacion(), d.latitud(), d.longitud(),
                d.telefono(), d.correo());
    }

    private static JdbcClient.StatementSpec parametros(JdbcClient.StatementSpec q, DatosSede d) {
        return q.param("codigo", d.codigo()).param("nombre", d.nombre()).param("pais", d.pais())
                .param("localidad", d.localidad(), java.sql.Types.VARCHAR);
    }

    private static SedeResponse mapear(ResultSet rs, int fila) throws SQLException {
        var datos = new DatosSede(rs.getString("codigo"), rs.getString("nombre"), rs.getString("pais"),
                rs.getString("division_administrativa_1"), rs.getString("division_administrativa_2"),
                rs.getString("localidad"), rs.getString("direccion"), rs.getString("codigo_postal"),
                rs.getString("sistema_codigo_ubicacion"), rs.getString("codigo_ubicacion"),
                rs.getBigDecimal("latitud"), rs.getBigDecimal("longitud"), rs.getString("telefono"),
                rs.getString("correo"));
        return new SedeResponse(rs.getLong("id_sede"), rs.getLong("id_institucion"), datos,
                rs.getBoolean("principal"), rs.getBoolean("activo"),
                rs.getObject("fecha_creacion", OffsetDateTime.class),
                rs.getObject("fecha_actualizacion", OffsetDateTime.class),
                rs.getLong("creado_por"), rs.getLong("actualizado_por"));
    }
}
