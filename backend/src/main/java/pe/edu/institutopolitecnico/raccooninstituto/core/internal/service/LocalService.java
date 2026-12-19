package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosLocal;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.LocalResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class LocalService {
    private final JdbcClient jdbc;
    private final AutorizacionInstitucional autorizacion;
    private static final String SELECT = """
            SELECT l.* FROM core.tb_local l JOIN core.tb_sede s ON s.id_sede = l.id_sede
            WHERE s.id_institucion = 1 AND s.fecha_eliminacion IS NULL
                AND l.fecha_eliminacion IS NULL AND l.id_sede = :sede
            """;

    public LocalService(JdbcClient jdbc, AutorizacionInstitucional autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }

    @Transactional(readOnly = true)
    public List<LocalResponse> listar(long sede, IdentidadAutenticada usuario) {
        administrador(usuario);
        estadoSede(sede);
        return jdbc.sql(SELECT + " ORDER BY l.activo DESC, l.codigo")
                .param("sede", sede).query(LocalService::mapear).list();
    }

    @Transactional(readOnly = true)
    public LocalResponse consultar(long sede, long id, IdentidadAutenticada usuario) {
        administrador(usuario);
        return buscar(sede, id);
    }

    @Transactional
    public LocalResponse crear(long sede, DatosLocal datos, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        DatosLocal d = validar(datos);
        bloquearInstitucion();
        if (!estadoSede(sede)) throw conflicto("La sede debe estar activa para registrar locales");
        String prefijo = CodigoLocal.prefijo(d.localidad(), d.distrito());
        // Serie global de la instalacion, incluidas las bajas logicas.
        List<String> codigos = jdbc.sql("SELECT codigo FROM core.tb_local WHERE codigo LIKE :patron")
                .param("patron", prefijo + "-%").query(String.class).list();
        final String codigo;
        try { codigo = CodigoLocal.siguiente(prefijo, codigos); }
        catch (IllegalStateException e) { throw conflicto(e.getMessage()); }
        try {
            long id = parametros(jdbc.sql("""
                    INSERT INTO core.tb_local (id_sede, codigo, nombre, pais,
                        division_administrativa_1, division_administrativa_2, localidad, distrito,
                        direccion, referencia, codigo_postal, sistema_codigo_ubicacion, codigo_ubicacion,
                        latitud, longitud, telefono, correo, creado_por, actualizado_por)
                    VALUES (:sede, :codigo, :nombre, :pais, :division1, :division2, :localidad, :distrito,
                        :direccion, :referencia, :postal, :sistema, :ubicacion, :latitud, :longitud,
                        :telefono, :correo, :actor, :actor) RETURNING id_local
                    """), d).param("sede", sede).param("codigo", codigo).param("actor", actor)
                    .query(Long.class).single();
            return buscar(sede, id);
        } catch (DuplicateKeyException e) { throw conflicto("Codigo de local ya reservado"); }
    }

    @Transactional
    public LocalResponse actualizar(long sede, long id, DatosLocal datos, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        DatosLocal d = validar(datos);
        bloquearInstitucion();
        buscar(sede, id);
        parametros(jdbc.sql("""
                UPDATE core.tb_local SET nombre = :nombre, pais = :pais,
                    division_administrativa_1 = :division1, division_administrativa_2 = :division2,
                    localidad = :localidad, distrito = :distrito, direccion = :direccion,
                    referencia = :referencia, codigo_postal = :postal, sistema_codigo_ubicacion = :sistema,
                    codigo_ubicacion = :ubicacion, latitud = :latitud, longitud = :longitud,
                    telefono = :telefono, correo = :correo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_sede = :sede AND id_local = :id AND fecha_eliminacion IS NULL
                """), d).param("sede", sede).param("id", id).param("actor", actor).update();
        return buscar(sede, id);
    }

    @Transactional
    public LocalResponse cambiarEstado(long sede, long id, boolean activo, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        LocalResponse actual = buscar(sede, id);
        if (activo && !estadoSede(sede)) throw conflicto("Active primero la sede");
        if (actual.activo() == activo) return actual;
        if (!activo && jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM core.tb_edificio WHERE id_local = :id
                    AND NOT es_automatico AND activo AND fecha_eliminacion IS NULL)
                """).param("id", id).query(Boolean.class).single()) {
            throw conflicto("Desactive primero los edificios activos del local");
        }
        if (!activo) {
            UbicacionAutomatica.verificarDependencias(jdbc, id, false);
            UbicacionAutomatica.cambiarEstado(jdbc, id, actor, false);
        }
        jdbc.sql("""
                UPDATE core.tb_local SET activo = :activo, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, clock_timestamp())
                WHERE id_sede = :sede AND id_local = :id AND fecha_eliminacion IS NULL
                """).param("sede", sede).param("id", id).param("activo", activo).param("actor", actor).update();
        if (activo) UbicacionAutomatica.cambiarEstado(jdbc, id, actor, true);
        return buscar(sede, id);
    }

    @Transactional
    public void eliminar(long sede, long id, IdentidadAutenticada usuario) {
        long actor = administrador(usuario);
        bloquearInstitucion();
        if (buscar(sede, id).activo()) throw conflicto("Desactive primero el local");
        if (jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM core.tb_edificio WHERE id_local = :id
                    AND NOT es_automatico AND fecha_eliminacion IS NULL)
                """).param("id", id).query(Boolean.class).single()) {
            throw conflicto("Elimine primero los edificios vigentes del local");
        }
        UbicacionAutomatica.eliminar(jdbc, id, actor);
        int filas = jdbc.sql("""
                UPDATE core.tb_local SET fecha_eliminacion = GREATEST(fecha_actualizacion, statement_timestamp()),
                    eliminado_por = :actor, actualizado_por = :actor,
                    fecha_actualizacion = GREATEST(fecha_actualizacion, statement_timestamp())
                WHERE id_sede = :sede AND id_local = :id AND fecha_eliminacion IS NULL AND NOT activo
                """).param("sede", sede).param("id", id).param("actor", actor).update();
        if (filas != 1) throw conflicto("El local cambio de estado; actualice el directorio");
    }

    private long administrador(IdentidadAutenticada usuario) {
        return autorizacion.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }

    // Mismo bloqueo y orden que SedeService: evita carreras padre/hijo y de codigos.
    private void bloquearInstitucion() {
        jdbc.sql("SELECT id_institucion FROM core.tb_institucion WHERE id_institucion = 1 FOR UPDATE")
                .query(Long.class).optional().orElseThrow(() -> conflicto("Primero configure la institucion"));
    }

    private boolean estadoSede(long sede) {
        return jdbc.sql("""
                SELECT activo FROM core.tb_sede WHERE id_institucion = 1 AND id_sede = :sede
                    AND fecha_eliminacion IS NULL
                """).param("sede", sede).query(Boolean.class).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Sede no encontrada"));
    }

    private LocalResponse buscar(long sede, long id) {
        return jdbc.sql(SELECT + " AND l.id_local = :id").param("sede", sede).param("id", id)
                .query(LocalService::mapear).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Local no encontrado"));
    }

    private static DatosLocal validar(DatosLocal datos) {
        try { return ValidacionLocal.normalizar(datos); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()); }
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    private static JdbcClient.StatementSpec parametros(JdbcClient.StatementSpec q, DatosLocal d) {
        return q.param("nombre", d.nombre()).param("pais", d.pais())
                .param("division1", d.divisionAdministrativa1(), Types.VARCHAR)
                .param("division2", d.divisionAdministrativa2(), Types.VARCHAR)
                .param("localidad", d.localidad()).param("distrito", d.distrito()).param("direccion", d.direccion())
                .param("referencia", d.referencia(), Types.VARCHAR).param("postal", d.codigoPostal(), Types.VARCHAR)
                .param("sistema", d.sistemaCodigoUbicacion(), Types.VARCHAR).param("ubicacion", d.codigoUbicacion(), Types.VARCHAR)
                .param("latitud", d.latitud(), Types.NUMERIC).param("longitud", d.longitud(), Types.NUMERIC)
                .param("telefono", d.telefono(), Types.VARCHAR).param("correo", d.correo(), Types.VARCHAR);
    }

    private static LocalResponse mapear(ResultSet rs, int fila) throws SQLException {
        var datos = new DatosLocal(rs.getString("nombre"), rs.getString("pais"),
                rs.getString("division_administrativa_1"), rs.getString("division_administrativa_2"),
                rs.getString("localidad"), rs.getString("distrito"), rs.getString("direccion"), rs.getString("referencia"),
                rs.getString("codigo_postal"), rs.getString("sistema_codigo_ubicacion"), rs.getString("codigo_ubicacion"),
                rs.getBigDecimal("latitud"), rs.getBigDecimal("longitud"), rs.getString("telefono"), rs.getString("correo"));
        return new LocalResponse(rs.getLong("id_local"), rs.getLong("id_sede"), rs.getString("codigo"), datos,
                rs.getBoolean("activo"), rs.getObject("fecha_creacion", OffsetDateTime.class),
                rs.getObject("fecha_actualizacion", OffsetDateTime.class), rs.getLong("creado_por"), rs.getLong("actualizado_por"));
    }
}
