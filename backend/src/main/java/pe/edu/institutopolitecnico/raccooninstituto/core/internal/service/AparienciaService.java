package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.sql.Types;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosApariencia;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class AparienciaService {
    private static final DatosApariencia PREDETERMINADA = new DatosApariencia(
            "Instituto Politécnico", "RACCOON | Instituto",
            "#0080FF", "#53E0A9", "#FFFFFF");

    private final JdbcClient jdbcClient;
    private final AutorizacionInstitucional autorizacionService;

    public AparienciaService(JdbcClient jdbcClient,
                             AutorizacionInstitucional autorizacionService) {
        this.jdbcClient = jdbcClient;
        this.autorizacionService = autorizacionService;
    }

    @Transactional(readOnly = true)
    public DatosApariencia consultar(IdentidadAutenticada usuario) {
        administrador(usuario);
        return consultarDatos();
    }

    // Lectura de marca institucional, sin datos legales ni de seguridad.
    @Transactional(readOnly = true)
    public DatosApariencia consultarPublica() {
        return consultarDatos();
    }

    @Transactional
    public DatosApariencia guardar(DatosApariencia datos, IdentidadAutenticada usuario) {
        long idUsuario = administrador(usuario);
        bloquearInstitucion();

        jdbcClient.sql("""
                INSERT INTO core.tb_apariencia (
                    id_institucion, nombre_plataforma, titulo_navegador,
                    color_principal, color_secundario, color_menu_lateral,
                    creado_por, actualizado_por
                ) VALUES (
                    1, :nombre, :titulo, :principal, :secundario, :menu,
                    :usuario, :usuario
                )
                ON CONFLICT (id_institucion) DO UPDATE SET
                    nombre_plataforma = EXCLUDED.nombre_plataforma,
                    titulo_navegador = EXCLUDED.titulo_navegador,
                    color_principal = EXCLUDED.color_principal,
                    color_secundario = EXCLUDED.color_secundario,
                    color_menu_lateral = EXCLUDED.color_menu_lateral,
                    actualizado_por = EXCLUDED.actualizado_por,
                    fecha_actualizacion = GREATEST(
                        core.tb_apariencia.fecha_actualizacion, clock_timestamp()
                    )
                """)
                .param("nombre", normalizar(datos.nombrePlataforma()), Types.VARCHAR)
                .param("titulo", normalizar(datos.tituloNavegador()), Types.VARCHAR)
                .param("principal", datos.colorPrincipal().toUpperCase(Locale.ROOT))
                .param("secundario", datos.colorSecundario().toUpperCase(Locale.ROOT))
                .param("menu", datos.colorMenuLateral().toUpperCase(Locale.ROOT))
                .param("usuario", idUsuario)
                .update();

        return consultarDatos();
    }

    // Restablece solo los parametros visuales; conserva los recursos binarios.
    @Transactional
    public DatosApariencia restaurar(IdentidadAutenticada usuario) {
        administrador(usuario);
        bloquearInstitucion();
        jdbcClient.sql("""
                DELETE FROM core.tb_apariencia WHERE id_institucion = 1
                """).update();
        return PREDETERMINADA;
    }

    private DatosApariencia consultarDatos() {
        return jdbcClient.sql("""
                SELECT nombre_plataforma, titulo_navegador,
                       color_principal, color_secundario, color_menu_lateral
                FROM core.tb_apariencia
                WHERE id_institucion = 1
                """)
                .query((rs, rowNum) -> new DatosApariencia(
                        valorO(rs.getString("nombre_plataforma"), PREDETERMINADA.nombrePlataforma()),
                        valorO(rs.getString("titulo_navegador"), PREDETERMINADA.tituloNavegador()),
                        rs.getString("color_principal"),
                        rs.getString("color_secundario"),
                        rs.getString("color_menu_lateral")))
                .optional()
                .orElse(PREDETERMINADA);
    }

    private long administrador(IdentidadAutenticada usuario) {
        return autorizacionService.obtenerAdministradorIdIdentidad(usuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }

    private void bloquearInstitucion() {
        jdbcClient.sql("""
                SELECT id_institucion FROM core.tb_institucion
                WHERE id_institucion = 1 FOR UPDATE
                """)
                .query(Long.class)
                .optional()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Primero configure la institucion"));
    }

    private static String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private static String valorO(String valor, String alternativa) {
        return valor == null ? alternativa : valor;
    }
}
