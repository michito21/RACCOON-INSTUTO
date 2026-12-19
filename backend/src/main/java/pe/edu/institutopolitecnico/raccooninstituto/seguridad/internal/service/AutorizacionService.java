
package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;

@Service
public class AutorizacionService implements AutorizacionInstitucional {

    private final JdbcClient jdbcClient;

    public AutorizacionService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }


    @Override
    public boolean tieneMfaLocalIdentidad(
            IdentidadAutenticada identidad) {

        return identidad != null
                && !identidad.proveedorExterno()
                && identidad.metodosAutenticacion().contains("pwd")
                && identidad.metodosAutenticacion().contains("otp");
    }



    @Override
    public boolean esAdministradorIdentidad(
            IdentidadAutenticada identidad) {

        return obtenerAdministradorIdIdentidad(
                identidad).isPresent();
    }

    @Override
    public Optional<Long> obtenerAdministradorIdIdentidad(
            IdentidadAutenticada identidad) {

        if (!tieneMfaLocalIdentidad(identidad)) {
            return Optional.empty();
        }

        if (identidad.emisor() == null
                || identidad.sujeto() == null) {
            return Optional.empty();
        }

        return jdbcClient.sql("""
                SELECT u.id_usuario
                FROM seguridad.tb_identidad i

                JOIN seguridad.tb_usuario u
                  ON u.id_usuario = i.id_usuario

                JOIN seguridad.tb_usuario_rol ur
                  ON ur.id_usuario = u.id_usuario

                JOIN seguridad.tb_rol r
                  ON r.id_rol = ur.id_rol

                WHERE i.emisor = :emisor
                  AND i.sujeto = :sujeto
                  AND i.activo = TRUE
                  AND u.activo = TRUE
                  AND r.activo = TRUE
                  AND r.codigo =
                      'ADMINISTRADOR_INSTITUCIONAL'
                """)
                .param(
                        "emisor",
                        identidad.emisor())
                .param(
                        "sujeto",
                        identidad.sujeto())
                .query(Long.class)
                .optional();
    }
}
