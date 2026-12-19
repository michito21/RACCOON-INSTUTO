
package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.web;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.adapter.AdaptadorIdentidadOidc;

@RestController
@RequestMapping("/api/v1/auth")
public class SesionController {

    private final AutorizacionInstitucional autorizacionService;

    public SesionController(
            AutorizacionInstitucional autorizacionService) {
        this.autorizacionService = autorizacionService;
    }

    @GetMapping("/sesion")
    public ResponseEntity<SesionResponse> obtenerSesion(
            @AuthenticationPrincipal OidcUser usuario,
            CsrfToken csrfToken) {

        var token = usuario.getIdToken();

        var respuesta = new SesionResponse(
                true,
                usuario.getPreferredUsername(),
                usuario.getFullName(),
                autorizacionService.esAdministradorIdentidad(AdaptadorIdentidadOidc.desde(usuario)),
                autorizacionService.tieneMfaLocalIdentidad(AdaptadorIdentidadOidc.desde(usuario)),
                token.getIssuer().toString(),
                token.getSubject(),
                token.getClaimAsString("raccoon_idp"),
                token.getClaims().get("amr"),
                csrfToken.getParameterName(),
                csrfToken.getToken());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(respuesta);
    }

    public record SesionResponse(
            boolean autenticado,
            String usuario,
            String nombreCompleto,
            boolean autorizado,
            boolean mfaLocal,
            String emisor,
            String sujeto,
            String proveedor,
            Object metodosAutenticacion,
            String csrfParameterName,
            String csrfToken) {
    }
}
