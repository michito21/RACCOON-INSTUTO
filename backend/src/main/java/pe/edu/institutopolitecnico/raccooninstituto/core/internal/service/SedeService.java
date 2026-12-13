package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.SedeResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service.AutorizacionService;

@Service
public class SedeService {
    private final JdbcClient jdbc;
    private final AutorizacionService autorizacion;
    private static final String SELECT = """
            SELECT id_sede, id_institucion, codigo, nombre, principal, activo, pais,
                division_administrativa_1, division_administrativa_2, localidad, direccion,
                codigo_postal, sistema_codigo_ubicacion, codigo_ubicacion, latitud, longitud,
                telefono, correo, fecha_creacion, fecha_actualizacion, creado_por, actualizado_por
            FROM core.tb_sede WHERE id_institucion = 1
            """;

    public SedeService(JdbcClient jdbc, AutorizacionService autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }

    @Transactional(readOnly = true)
    public List<SedeResponse> listar(OidcUser usuario) {
        administrador(usuario);
        return jdbc.sql(SELECT + " ORDER BY principal DESC, activo DESC, codigo")
                .query(SedeService::mapear).list();
    }

    @Transactional(readOnly = true)
    public SedeResponse consultar(long id, OidcUser usuario) {
        administrador(usuario);
        return buscar(id);
    }

    @Transactional
    public SedeResponse crear(DatosSede datos, OidcUser usuario) {
        long actor = administrador(usuario);
        DatosSede d = validar(datos);
        bloquearInstitucion();
        try {
            long id = parametros(jdbc.sql("""
                    INSERT INTO core.tb_sede (id_institucion, codigo, nombre, pais,
                        division_administrativa_1, division_administrativa_2, localidad, direccion,
                        codigo_postal, sistema_codigo_ubicacion, codigo_ubicacion, latitud, longitud,
                        telefono, correo, creado_por, actualizado_por)
                    VALUES (1, :codigo, :nombre, :pais, :division1, :division2, :localidad, :direccion,
                        :postal, :sistema, :ubicacion, :latitud, :longitud, :telefono, :correo, :actor, :actor)
                    RETURNING id_sede
                    """), d).param("actor", actor).query(Long.class).single();
            return buscar(id);
        } catch (DuplicateKeyException e) {
            throw conflicto("Codigo de sede ya registrado");
        }
    }

    @Transactional
    public SedeResponse actualizar(long id, DatosSede datos, OidcUser usuario) {
        long actor = administrador(usuario);
        DatosSede d = validar(datos);
        bloquearInstitucion();
        buscar(id);
        try {
            parametros(jdbc.sql("""
                    UPDATE core.tb_sede SET codigo = :codigo, nombre = :nombre, pais = :pais,
                        division_administrativa_1 = :division1, division_administrativa_2 = :division2,
                        localidad = :localidad, direccion = :direccion, codigo_postal = :postal,
                        sistema_codigo_ubicacion = :sistema, codigo_ubicacion = :ubicacion,
                        latitud = :latitud, longitud = :longitud, telefono = :telefono, correo = :correo,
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
    public SedeResponse cambiarEstado(long id, boolean activo, OidcUser usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        SedeResponse actual = buscar(id);
        if (actual.activo() == activo) return actual;
        if (!activo && actual.principal()) {
            throw conflicto("Asigne otra sede principal antes de desactivar esta sede");
        }
        jdbc.sql("""
                UPDATE core.tb_sede SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_institucion = 1 AND id_sede = :id
                """).param("activo", activo).param("actor", actor).param("id", id).update();
        return buscar(id);
    }

    @Transactional
    public SedeResponse designarPrincipal(long id, OidcUser usuario) {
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

    private long administrador(OidcUser usuario) {
        return autorizacion.obtenerAdministradorId(usuario).orElseThrow(() ->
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
            return ValidacionSede.normalizar(datos);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    private static JdbcClient.StatementSpec parametros(JdbcClient.StatementSpec q, DatosSede d) {
        return q.param("codigo", d.codigo()).param("nombre", d.nombre()).param("pais", d.pais())
                .param("division1", d.divisionAdministrativa1(), Types.VARCHAR)
                .param("division2", d.divisionAdministrativa2(), Types.VARCHAR)
                .param("localidad", d.localidad(), Types.VARCHAR)
                .param("direccion", d.direccion(), Types.VARCHAR)
                .param("postal", d.codigoPostal(), Types.VARCHAR)
                .param("sistema", d.sistemaCodigoUbicacion(), Types.VARCHAR)
                .param("ubicacion", d.codigoUbicacion(), Types.VARCHAR)
                .param("latitud", d.latitud(), Types.NUMERIC)
                .param("longitud", d.longitud(), Types.NUMERIC)
                .param("telefono", d.telefono(), Types.VARCHAR)
                .param("correo", d.correo(), Types.VARCHAR);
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
