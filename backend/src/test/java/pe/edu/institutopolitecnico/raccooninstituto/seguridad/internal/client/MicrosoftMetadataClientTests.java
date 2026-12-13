package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MicrosoftMetadataClientTests {
    private static final String TENANT = "11111111-1111-1111-1111-111111111111";
    private static final String BASE = "https://login.microsoftonline.com/" + TENANT;
    private static final String METADATA = BASE + "/v2.0/.well-known/openid-configuration";
    private static final String JWKS = BASE + "/discovery/v2.0/keys";
    private MockRestServiceServer server;
    private MicrosoftMetadataClient client;

    @BeforeEach
    void setup() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new MicrosoftMetadataClient(builder.build());
    }

    private String documento(String jwks) {
        return """
            {"issuer":"%s/v2.0","authorization_endpoint":"%s/oauth2/v2.0/authorize",
             "token_endpoint":"%s/oauth2/v2.0/token","jwks_uri":"%s",
             "end_session_endpoint":"%s/oauth2/v2.0/logout",
             "userinfo_endpoint":"https://graph.microsoft.com/oidc/userinfo"}
            """.formatted(BASE, BASE, BASE, jwks, BASE);
    }

    @Test
    void consultaSoloUrlsFijasSinCredenciales() {
        server.expect(requestTo(METADATA)).andExpect(method(HttpMethod.GET))
                .andExpect(headerDoesNotExist("Authorization")).andExpect(headerDoesNotExist("Cookie"))
                .andRespond(withSuccess(documento(JWKS), MediaType.APPLICATION_JSON));
        server.expect(requestTo(JWKS)).andExpect(method(HttpMethod.GET))
                .andExpect(headerDoesNotExist("Authorization")).andExpect(headerDoesNotExist("Cookie"))
                .andRespond(withSuccess("""
                    {"keys":[{"kty":"RSA","use":"sig","kid":"ejemplo","n":"abc","e":"AQAB"}]}
                    """, MediaType.APPLICATION_JSON));
        assertEquals(new MicrosoftMetadataClient.Resultado(true, true, true), client.consultar(TENANT));
        server.verify();
    }

    @Test
    void noSigueJwksAjeno() {
        server.expect(requestTo(METADATA)).andRespond(withSuccess(documento("https://ejemplo.invalid/keys"), MediaType.APPLICATION_JSON));
        assertEquals(new MicrosoftMetadataClient.Resultado(true, false, null), client.consultar(TENANT));
        server.verify();
    }

    @Test
    void tenantInvalidoNoHaceSolicitudes() {
        assertEquals(new MicrosoftMetadataClient.Resultado(null, null, null), client.consultar("../otro"));
        server.verify();
    }

    @Test
    void metadatosNoDisponibles() {
        server.expect(requestTo(METADATA)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertEquals(new MicrosoftMetadataClient.Resultado(false, null, null), client.consultar(TENANT));
        server.verify();
    }

    @Test
    void jwksSinClavesDeFirma() {
        server.expect(requestTo(METADATA)).andRespond(withSuccess(documento(JWKS), MediaType.APPLICATION_JSON));
        server.expect(requestTo(JWKS)).andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));
        assertEquals(new MicrosoftMetadataClient.Resultado(true, true, false), client.consultar(TENANT));
        server.verify();
    }
}
