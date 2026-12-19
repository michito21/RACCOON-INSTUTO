package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

/**
 * Obtiene la identidad institucional desde el principal autenticado.
 * No utiliza datos proporcionados en el cuerpo de la solicitud.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal(
        expression = "#this instanceof T(org.springframework.security.oauth2.core.oidc.user.OidcUser) ? "
                + "T(pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.adapter.AdaptadorIdentidadOidc).desde(#this) : null",
        errorOnInvalidType = true)
public @interface IdentidadActual {
}
