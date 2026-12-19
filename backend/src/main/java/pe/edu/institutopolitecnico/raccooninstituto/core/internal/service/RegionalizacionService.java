package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosRegionalizacion;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;

@Service
public class RegionalizacionService {
    private final JdbcClient jdbcClient;
    private final AutorizacionInstitucional autorizacionService;

    public RegionalizacionService(JdbcClient jdbcClient, AutorizacionInstitucional autorizacionService) {
        this.jdbcClient = jdbcClient;
        this.autorizacionService = autorizacionService;
    }

    public CatalogosRegionales.Catalogos catalogos(IdentidadAutenticada usuario) {
        administrador(usuario);
        return CatalogosRegionales.consultar();
    }

    @Transactional(readOnly = true)
    public Optional<DatosRegionalizacion> consultar(IdentidadAutenticada usuario) {
        administrador(usuario);
        return consultarDatos();
    }

    @Transactional
    public DatosRegionalizacion guardar(DatosRegionalizacion datos, IdentidadAutenticada usuario) {
        long id = administrador(usuario);
        try {
            CatalogosRegionales.validar(datos.pais(), datos.locale(), datos.moneda(),
                    datos.zonaHoraria(), datos.formatoFecha(), datos.formatoHora());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }

        jdbcClient.sql("""
                SELECT id_institucion FROM core.tb_institucion
                WHERE id_institucion = 1 FOR UPDATE
                """).query(Long.class).optional().orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Primero configure la institucion"));

        jdbcClient.sql("""
                INSERT INTO core.tb_regionalizacion (
                    id_institucion, pais, locale, moneda, zona_horaria,
                    formato_fecha, formato_hora, creado_por, actualizado_por
                ) VALUES (1, :pais, :locale, :moneda, :zona, :fecha, :hora, :usuario, :usuario)
                ON CONFLICT (id_institucion) DO UPDATE SET
                    pais = EXCLUDED.pais,
                    locale = EXCLUDED.locale,
                    moneda = EXCLUDED.moneda,
                    zona_horaria = EXCLUDED.zona_horaria,
                    formato_fecha = EXCLUDED.formato_fecha,
                    formato_hora = EXCLUDED.formato_hora,
                    actualizado_por = EXCLUDED.actualizado_por,
                    fecha_actualizacion = GREATEST(
                        core.tb_regionalizacion.fecha_actualizacion, clock_timestamp())
                """)
                .param("pais", datos.pais())
                .param("locale", datos.locale())
                .param("moneda", datos.moneda())
                .param("zona", datos.zonaHoraria())
                .param("fecha", datos.formatoFecha())
                .param("hora", datos.formatoHora())
                .param("usuario", id)
                .update();
        return consultarDatos().orElseThrow();
    }

    private Optional<DatosRegionalizacion> consultarDatos() {
        return jdbcClient.sql("""
                SELECT pais, locale, moneda, zona_horaria, formato_fecha, formato_hora
                FROM core.tb_regionalizacion WHERE id_institucion = 1
                """).query((rs, row) -> new DatosRegionalizacion(
                        rs.getString("pais"), rs.getString("locale"), rs.getString("moneda"),
                        rs.getString("zona_horaria"), rs.getString("formato_fecha"),
                        rs.getInt("formato_hora"))).optional();
    }

    private long administrador(IdentidadAutenticada usuario) {
        return autorizacionService.obtenerAdministradorIdIdentidad(usuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario no autorizado"));
    }
}
