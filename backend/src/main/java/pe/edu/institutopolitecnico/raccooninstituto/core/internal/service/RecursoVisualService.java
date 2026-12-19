package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.RecursoVisualMetadata;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.TipoRecursoVisual;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class RecursoVisualService {
    private final JdbcClient jdbc;
    private final AutorizacionInstitucional autorizacion;

    public RecursoVisualService(JdbcClient jdbc, AutorizacionInstitucional autorizacion) {
        this.jdbc = jdbc;
        this.autorizacion = autorizacion;
    }

    public record Recurso(String tipoMime, byte[] contenido) {}

    @Transactional(readOnly = true)
    public List<RecursoVisualMetadata> listar(IdentidadAutenticada usuario) {
        administrador(usuario);
        return listarDatos();
    }

    @Transactional(readOnly = true)
    public List<RecursoVisualMetadata> listarPublicos() {
        return listarDatos();
    }

    private List<RecursoVisualMetadata> listarDatos() {
        return jdbc.sql("""
                SELECT tipo, tipo_mime, tamano_bytes, ancho, alto, fecha_actualizacion
                FROM core.tb_recurso_visual WHERE id_institucion = 1 ORDER BY tipo
                """).query(RecursoVisualService::metadata).list();
    }

    @Transactional(readOnly = true)
    public Recurso consultar(TipoRecursoVisual tipo, IdentidadAutenticada usuario) {
        administrador(usuario);
        return consultarDatos(tipo);
    }

    @Transactional(readOnly = true)
    public Recurso consultarPublico(TipoRecursoVisual tipo) {
        return consultarDatos(tipo);
    }

    private Recurso consultarDatos(TipoRecursoVisual tipo) {
        return jdbc.sql("""
                SELECT tipo_mime, contenido FROM core.tb_recurso_visual
                WHERE id_institucion = 1 AND tipo = :tipo
                """).param("tipo", tipo.name())
                .query((rs, n) -> new Recurso(rs.getString("tipo_mime"), rs.getBytes("contenido")))
                .optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurso no registrado"));
    }

    @Transactional
    public RecursoVisualMetadata guardar(TipoRecursoVisual tipo, String mime, byte[] contenido, IdentidadAutenticada usuario) {
        long idUsuario = administrador(usuario);
        ValidadorImagen.Imagen imagen;
        try {
            imagen = ValidadorImagen.validar(tipo, mime, contenido);
        } catch (ValidadorImagen.ImagenInvalida e) {
            throw new ResponseStatusException(HttpStatus.valueOf(e.estado()), e.getMessage());
        }
        bloquearInstitucion();
        return jdbc.sql("""
                INSERT INTO core.tb_recurso_visual (
                    id_institucion, tipo, tipo_mime, contenido, ancho, alto, creado_por, actualizado_por
                ) VALUES (1, :tipo, :mime, :contenido, :ancho, :alto, :usuario, :usuario)
                ON CONFLICT (id_institucion, tipo) DO UPDATE SET
                    tipo_mime = EXCLUDED.tipo_mime,
                    contenido = EXCLUDED.contenido,
                    ancho = EXCLUDED.ancho,
                    alto = EXCLUDED.alto,
                    actualizado_por = EXCLUDED.actualizado_por,
                    fecha_actualizacion = GREATEST(core.tb_recurso_visual.fecha_actualizacion, clock_timestamp())
                RETURNING tipo, tipo_mime, tamano_bytes, ancho, alto, fecha_actualizacion
                """).param("tipo", tipo.name())
                .param("mime", imagen.tipoMime())
                .param("contenido", imagen.contenido(), Types.BINARY)
                .param("ancho", imagen.ancho())
                .param("alto", imagen.alto())
                .param("usuario", idUsuario)
                .query(RecursoVisualService::metadata).single();
    }

    @Transactional
    public void eliminar(TipoRecursoVisual tipo, IdentidadAutenticada usuario) {
        administrador(usuario);
        bloquearInstitucion();
        jdbc.sql("""
                DELETE FROM core.tb_recurso_visual WHERE id_institucion = 1 AND tipo = :tipo
                """).param("tipo", tipo.name()).update();
    }

    private long administrador(IdentidadAutenticada usuario) {
        return autorizacion.obtenerAdministradorIdIdentidad(usuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }

    private void bloquearInstitucion() {
        jdbc.sql("SELECT id_institucion FROM core.tb_institucion WHERE id_institucion = 1 FOR UPDATE")
                .query(Long.class).optional().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.CONFLICT, "Primero configure la institucion"));
    }

    private static RecursoVisualMetadata metadata(ResultSet rs, int fila) throws SQLException {
        return new RecursoVisualMetadata(TipoRecursoVisual.valueOf(rs.getString("tipo")),
                rs.getString("tipo_mime"), rs.getInt("tamano_bytes"), rs.getInt("ancho"),
                rs.getInt("alto"), rs.getObject("fecha_actualizacion", OffsetDateTime.class));
    }
}
