package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.config;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.bind.annotation.*;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig({SecurityConfig.class, SecurityConfigTests.Config.class})
@WebAppConfiguration
@TestPropertySource(properties = "raccoon.public-url=http://localhost:5173")
class SecurityConfigTests {
    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    static class Config {
        @Bean ClientRegistrationRepository registrations() {
            return mock(ClientRegistrationRepository.class);
        }
        @Bean AutorizacionInstitucional autorizacion() {
            return mock(AutorizacionInstitucional.class);
        }
        @Bean Controlador controlador() { return new Controlador(); }
    }
    @RestController
    static class Controlador {
        @RequestMapping({"/api/v1/publico/apariencia", "/api/v1/core/institucion", "/api/v1/no-autorizado", "/api/v1/auth/sesion"})
        String responder() { return "ok"; }
    }
    @Autowired WebApplicationContext context;
    @Autowired AutorizacionInstitucional autorizacion;
    MockMvc mvc;
    @BeforeEach void preparar() {
        reset(autorizacion);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    private UsernamePasswordAuthenticationToken principal(boolean admin) throws Exception {
        OidcUser usuario = mock(OidcUser.class);
        OidcIdToken token = mock(OidcIdToken.class);
        when(usuario.getIdToken()).thenReturn(token);
        when(token.getIssuer()).thenReturn(java.net.URI.create("https://identidad.example.test").toURL());
        when(token.getSubject()).thenReturn("prueba");
        when(token.getClaims()).thenReturn(Map.of("amr", List.of("pwd", "otp")));
        when(autorizacion.esAdministradorIdentidad(any())).thenReturn(admin);
        return new UsernamePasswordAuthenticationToken(usuario, null, List.of());
    }
    @Test void publico() throws Exception {
        mvc.perform(get("/api/v1/publico/apariencia")).andExpect(status().isOk());
        verifyNoInteractions(autorizacion);
    }
    @Test void sinSesion() throws Exception {
        mvc.perform(get("/api/v1/core/institucion")).andExpect(status().isUnauthorized());
    }
    @Test void sinRol() throws Exception {
        mvc.perform(get("/api/v1/core/institucion").with(authentication(principal(false)))).andExpect(status().isForbidden());
    }
    @Test void administrador() throws Exception {
        mvc.perform(get("/api/v1/core/institucion").with(authentication(principal(true)))).andExpect(status().isOk());
    }
    @Test void sinCsrf() throws Exception {
        mvc.perform(put("/api/v1/core/institucion").with(authentication(principal(true)))).andExpect(status().isForbidden());
        verifyNoInteractions(autorizacion);
    }
    @Test void conCsrf() throws Exception {
        mvc.perform(put("/api/v1/core/institucion").with(authentication(principal(true))).with(csrf())).andExpect(status().isOk());
    }
    @Test void rutaDesconocida() throws Exception {
        mvc.perform(get("/api/v1/no-autorizado").with(authentication(principal(true)))).andExpect(status().isForbidden());
    }
    @Test void metodoNoPermitido() throws Exception {
        mvc.perform(post("/api/v1/core/institucion").with(authentication(principal(true))).with(csrf())).andExpect(status().isForbidden());
    }
    @Test void sesionSinRol() throws Exception {
        mvc.perform(get("/api/v1/auth/sesion").with(authentication(principal(false)))).andExpect(status().isOk());
    }
    @Test void principalNoOidc() throws Exception {
        mvc.perform(get("/api/v1/core/institucion").with(user("prueba"))).andExpect(status().isForbidden());
        verifyNoInteractions(autorizacion);
    }
}
