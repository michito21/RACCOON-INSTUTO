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
import org.springframework.web.server.ResponseStatusException;

class KeycloakIdentidadClientTests {
    private static final String BASE = "http://127.0.0.1:8180";
    private static final String ADMIN = BASE + "/admin/realms/test";
    private MockRestServiceServer server;
    private KeycloakAdminClient client;

    @BeforeEach void setup() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new KeycloakAdminClient(builder.build(), BASE, "test", "test-client", "test-secret");
    }

    private void token() {
        server.expect(requestTo(BASE + "/realms/test/protocol/openid-connect/token"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"token-prueba\",\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));
    }

    private void lectura(String ruta, String json) {
        server.expect(requestTo(ADMIN + ruta)).andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer token-prueba"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test void consultaSoloRutasFijasConUnToken() {
        token();
        lectura("", "{\"realm\":\"test\"}");
        lectura("/identity-provider/instances?briefRepresentation=true&first=0&max=101", "[]");
        lectura("/authentication/flows/raccoon-browser/executions", "[]");
        lectura("/authentication/flows/raccoon-first-broker/executions", "[]");
        assertEquals("test", client.consultarIdentidad().realm().get("realm"));
        server.verify();
    }

    @Test void noExponeErrorRemoto() {
        token();
        server.expect(requestTo(ADMIN)).andRespond(withStatus(HttpStatus.FORBIDDEN)
                .body("contenido-reservado"));
        var error = assertThrows(ResponseStatusException.class, client::consultarIdentidad);
        assertEquals(502, error.getStatusCode().value());
        assertFalse(error.toString().contains("contenido-reservado"));
        server.verify();
    }
}
