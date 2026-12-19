package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.adapter;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;

/**
 * Traduce una identidad OIDC previamente autenticada
 * al contrato institucional.
 */
public final class AdaptadorIdentidadOidc {

    private AdaptadorIdentidadOidc() {
    }

    public static IdentidadAutenticada desde(OidcUser usuario) {

        if (usuario == null || usuario.getIdToken() == null) {
            return null;
        }

        var token = usuario.getIdToken();
        var claims = token.getClaims();

        Set<String> metodos = new HashSet<>();

        Object amr = claims.get("amr");

        if (amr instanceof Collection<?> valores) {
            for (Object valor : valores) {
                if (valor instanceof String metodo) {
                    metodos.add(metodo);
                }
            }
        }

        return new IdentidadAutenticada(
                token.getIssuer() == null
                        ? null
                        : token.getIssuer().toString(),
                token.getSubject(),
                claims.get("raccoon_idp") != null,
                metodos);
    }
}
