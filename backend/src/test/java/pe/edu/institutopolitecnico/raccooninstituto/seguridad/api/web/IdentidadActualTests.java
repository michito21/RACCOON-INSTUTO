package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.web;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.IdentidadAutenticada;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IdentidadActualTests {
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        SecurityContextHolder.clearContext();
        mvc = MockMvcBuilders.standaloneSetup(new ControladorPrueba())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void limpiar() { SecurityContextHolder.clearContext(); }

    private void autenticar(Object principal) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    private void oidc(boolean externo) throws Exception {
        OidcUser usuario = mock(OidcUser.class);
        OidcIdToken token = mock(OidcIdToken.class);
        when(usuario.getIdToken()).thenReturn(token);
        when(token.getIssuer()).thenReturn(java.net.URI.create("https://identidad.example.test").toURL());
        when(token.getSubject()).thenReturn("sujeto-real");
        when(token.getClaims()).thenReturn(externo
                ? Map.of("amr", List.of("pwd", "otp"), "raccoon_idp", "entra")
                : Map.of("amr", List.of("pwd", "otp")));
        autenticar(usuario);
    }

    @Test
    void principalOidc() throws Exception {
        oidc(false);
        mvc.perform(get("/prueba-identidad"))
                .andExpect(status().isOk()).andExpect(content().string("sujeto-real:false"));
    }

    @Test
    void sinAutenticacion() throws Exception {
        mvc.perform(get("/prueba-identidad"))
                .andExpect(status().isOk()).andExpect(content().string("sin-identidad"));
    }

    @Test
    void principalNoOidc() throws Exception {
        autenticar("usuario");
        mvc.perform(get("/prueba-identidad"))
                .andExpect(status().isOk()).andExpect(content().string("sin-identidad"));
    }

    @Test
    void proveedorExterno() throws Exception {
        oidc(true);
        mvc.perform(get("/prueba-identidad"))
                .andExpect(status().isOk()).andExpect(content().string("sujeto-real:true"));
    }

    @Test
    void parametrosNoSustituyenPrincipal() throws Exception {
        oidc(false);
        mvc.perform(get("/prueba-identidad").param("sujeto", "falso"))
                .andExpect(status().isOk()).andExpect(content().string("sujeto-real:false"));
    }

    @Test
    void cuerpoNoSustituyePrincipal() throws Exception {
        oidc(false);
        mvc.perform(post("/prueba-identidad").contentType("application/json")
                .content("{\"sujeto\":\"falso\"}"))
                .andExpect(status().isOk()).andExpect(content().string("sujeto-real:false"));
    }

    @RestController
    static class ControladorPrueba {
        @RequestMapping(path = "/prueba-identidad", method = {RequestMethod.GET, RequestMethod.POST})
        public String consultar(@IdentidadActual IdentidadAutenticada identidad) {
            return identidad == null ? "sin-identidad" : identidad.sujeto() + ":" + identidad.proveedorExterno();
        }
    }
}
