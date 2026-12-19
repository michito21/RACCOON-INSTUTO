package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.adapter;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdaptadorIdentidadOidcTests {
    private OidcUser usuario(Map<String, Object> claims) {
        var token = mock(OidcIdToken.class);
        when(token.getClaims()).thenReturn(claims);
        when(token.getSubject()).thenReturn("test-user");
        var usuario = mock(OidcUser.class);
        when(usuario.getIdToken()).thenReturn(token);
        return usuario;
    }
    @Test void principalNulo() { assertNull(AdaptadorIdentidadOidc.desde(null)); }
    @Test void tokenNulo() { assertNull(AdaptadorIdentidadOidc.desde(mock(OidcUser.class))); }
    @Test void amrAusente() { assertTrue(AdaptadorIdentidadOidc.desde(usuario(Map.of())).metodosAutenticacion().isEmpty()); }
    @Test void amrInvalido() { assertTrue(AdaptadorIdentidadOidc.desde(usuario(Map.of("amr", "pwd otp"))).metodosAutenticacion().isEmpty()); }
    @Test void amrValido() {
        var identidad = AdaptadorIdentidadOidc.desde(usuario(Map.of("amr", List.of("pwd", "otp", "pwd", 123))));
        assertEquals(Set.of("pwd", "otp"), identidad.metodosAutenticacion());
        assertEquals("test-user", identidad.sujeto());
        assertFalse(identidad.proveedorExterno());
    }
    @Test void proveedorExterno() { assertTrue(AdaptadorIdentidadOidc.desde(usuario(Map.of("raccoon_idp", "entra"))).proveedorExterno()); }
    @Test void proveedorExternoVacio() { assertTrue(AdaptadorIdentidadOidc.desde(usuario(Map.of("raccoon_idp", ""))).proveedorExterno()); }
}
