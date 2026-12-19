
package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.net.URI;
import java.sql.Types;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosInstitucion;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class InstitucionService {

    private static final String ESTADO_PENDIENTE = "PENDIENTE";

    private static final String ESTADO_CONFIGURADA = "CONFIGURADA";

    private final JdbcClient jdbcClient;

    private final AutorizacionInstitucional autorizacionService;

    public InstitucionService(
            JdbcClient jdbcClient,
            AutorizacionInstitucional autorizacionService) {
        this.jdbcClient = jdbcClient;
        this.autorizacionService = autorizacionService;
    }

    // ==================================================
    // CONSULTAR INSTITUCION
    // ==================================================

    @Transactional(readOnly = true)
    public Optional<DatosInstitucion> consultar(
            IdentidadAutenticada usuario) {

        obtenerAdministrador(usuario);

        return consultarDatos();
    }

    private Optional<DatosInstitucion> consultarDatos() {

        return jdbcClient.sql("""
                SELECT
                    razon_social,
                    nombre_comercial,
                    nombre_abreviado,
                    ruc,
                    direccion,
                    telefono,
                    correo_institucional,
                    sitio_web
                FROM core.tb_institucion
                WHERE id_institucion = 1
                """)
                .query((rs, rowNum) -> new DatosInstitucion(
                        rs.getString("razon_social"),
                        rs.getString("nombre_comercial"),
                        rs.getString("nombre_abreviado"),
                        rs.getString("ruc"),
                        rs.getString("direccion"),
                        rs.getString("telefono"),
                        rs.getString("correo_institucional"),
                        rs.getString("sitio_web")))
                .optional();
    }

    // ==================================================
    // REGISTRAR O ACTUALIZAR INSTITUCION
    // ==================================================

    @Transactional
    public DatosInstitucion guardar(
            DatosInstitucion datos,
            IdentidadAutenticada usuario) {

        long idAdministrador = obtenerAdministrador(usuario);

        String sitioWeb = normalizar(datos.sitioWeb());

        validarSitioWeb(sitioWeb);

        // Serializar operaciones sobre la instalacion.

        String estado = jdbcClient.sql("""
                SELECT estado
                FROM core.tb_instalacion
                WHERE id = 1
                FOR UPDATE
                """)
                .query(String.class)
                .optional()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No existe el registro de instalacion"));

        boolean pendiente = ESTADO_PENDIENTE.equals(estado);

        boolean configurada = ESTADO_CONFIGURADA.equals(estado);

        if (!pendiente && !configurada) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Estado de instalacion no permitido");
        }

        boolean existeInstitucion = Boolean.TRUE.equals(
                jdbcClient.sql("""
                        SELECT EXISTS (
                            SELECT 1
                            FROM core.tb_institucion
                            WHERE id_institucion = 1
                        )
                        """)
                        .query(Boolean.class)
                        .single());

        // Evitar modificar una instalacion inconsistente.

        if (pendiente == existeInstitucion) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inconsistencia en la configuracion institucional");
        }

        // ==============================================
        // REGISTRAR O ACTUALIZAR DATOS
        // ==============================================

        jdbcClient.sql("""
                INSERT INTO core.tb_institucion (
                    id_institucion,
                    razon_social,
                    nombre_comercial,
                    nombre_abreviado,
                    ruc,
                    direccion,
                    telefono,
                    correo_institucional,
                    sitio_web,
                    creado_por,
                    actualizado_por
                )
                VALUES (
                    1,
                    :razonSocial,
                    :nombreComercial,
                    :nombreAbreviado,
                    :ruc,
                    :direccion,
                    :telefono,
                    :correoInstitucional,
                    :sitioWeb,
                    :administrador,
                    :administrador
                )
                ON CONFLICT (id_institucion)
                DO UPDATE SET

                    razon_social =
                        EXCLUDED.razon_social,

                    nombre_comercial =
                        EXCLUDED.nombre_comercial,

                    nombre_abreviado =
                        EXCLUDED.nombre_abreviado,

                    ruc =
                        EXCLUDED.ruc,

                    direccion =
                        EXCLUDED.direccion,

                    telefono =
                        EXCLUDED.telefono,

                    correo_institucional =
                        EXCLUDED.correo_institucional,

                    sitio_web =
                        EXCLUDED.sitio_web,

                    actualizado_por =
                        EXCLUDED.actualizado_por,

                    fecha_actualizacion =
                        CURRENT_TIMESTAMP
                """)
                .param(
                        "razonSocial",
                        datos.razonSocial().strip())
                .param(
                        "nombreComercial",
                        datos.nombreComercial().strip())
                .param(
                        "nombreAbreviado",
                        normalizar(datos.nombreAbreviado()),
                        Types.VARCHAR)
                .param(
                        "ruc",
                        datos.ruc())
                .param(
                        "direccion",
                        normalizar(datos.direccion()),
                        Types.VARCHAR)
                .param(
                        "telefono",
                        normalizar(datos.telefono()),
                        Types.VARCHAR)
                .param(
                        "correoInstitucional",
                        normalizar(datos.correoInstitucional()),
                        Types.VARCHAR)
                .param(
                        "sitioWeb",
                        sitioWeb,
                        Types.VARCHAR)
                .param(
                        "administrador",
                        idAdministrador)
                .update();

        // ==============================================
        // COMPLETAR LA CONFIGURACION INICIAL
        // ==============================================

        if (pendiente) {

            int actualizadas = jdbcClient.sql("""
                    UPDATE core.tb_instalacion
                    SET
                        estado = :estado,
                        fecha_configuracion =
                            CURRENT_TIMESTAMP
                    WHERE id = 1
                      AND estado = :pendiente
                    """)
                    .param(
                            "estado",
                            ESTADO_CONFIGURADA)
                    .param(
                            "pendiente",
                            ESTADO_PENDIENTE)
                    .update();

            if (actualizadas != 1) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No se pudo completar la configuracion");
            }
        }

        return consultarDatos()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontro la institucion registrada"));
    }

    // ==================================================
    // IDENTIFICAR ADMINISTRADOR
    // ==================================================

    private long obtenerAdministrador(
            IdentidadAutenticada usuario) {

        return autorizacionService
                .obtenerAdministradorIdIdentidad(usuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Usuario no autorizado"));
    }

    // ==================================================
    // NORMALIZAR CAMPOS OPCIONALES
    // ==================================================

    private static String normalizar(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.strip();
    }

    // ==================================================
    // VALIDAR SITIO WEB
    // ==================================================

    private static void validarSitioWeb(String valor) {

        if (valor == null) {
            return;
        }

        try {

            URI uri = URI.create(valor);

            String esquema = uri.getScheme();

            if (esquema == null
                    || (!esquema.equalsIgnoreCase("https")
                            && !esquema.equalsIgnoreCase("http"))
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {
                throw new IllegalArgumentException();
            }

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El sitio web debe ser una URL HTTP o HTTPS valida");
        }
    }
}
