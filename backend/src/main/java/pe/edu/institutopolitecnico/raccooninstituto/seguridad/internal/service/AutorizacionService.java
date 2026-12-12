
package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import java.util.Collection;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
public class AutorizacionService {

    private final JdbcClient jdbcClient;

    public AutorizacionService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public boolean tieneMfaLocal(OidcUser usuario) {

        if (usuario == null) {
            return false;
        }

        var claims = usuario.getIdToken().getClaims();

        if (claims.get("raccoon_idp") != null) {
            return false;
        }

        Object amr = claims.get("amr");

        return amr instanceof Collection<?> metodos
                && metodos.contains("pwd")
                && metodos.contains("otp");
    }

    public boolean esAdministrador(OidcUser usuario) {
        return obtenerAdministradorId(usuario).isPresent();
    }

    public Optional<Long> obtenerAdministradorId(
            OidcUser usuario) {

        if (!tieneMfaLocal(usuario)) {
            return Optional.empty();
        }

        var token = usuario.getIdToken();

        if (token.getIssuer() == null
                || token.getSubject() == null) {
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
                        token.getIssuer().toString())
                .param(
                        "sujeto",
                        token.getSubject())
                .query(Long.class)
                .optional();
    }
}
