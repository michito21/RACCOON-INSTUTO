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

class KeycloakAdminClientTests {
    private static final String BASE = "http://127.0.0.1:8180";
    private static final String TOKEN = BASE + "/realms/test/protocol/openid-connect/token";
    private static final String PROVIDER = BASE + "/admin/realms/test/identity-provider/instances/microsoft365";
    private MockRestServiceServer server;
    private RestClient rest;

    @BeforeEach
    void setup() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        rest = builder.build();
    }

    private KeycloakAdminClient client(String secret) {
        return new KeycloakAdminClient(rest, BASE, "test", "test-client", secret);
    }

    private void tokenOk() {
        server.expect(requestTo(TOKEN)).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andRespond(withSuccess("{\"access_token\":\"token-prueba\",\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));
    }

    @Test
    void consultaConToken() {
        tokenOk();
        server.expect(requestTo(PROVIDER)).andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer token-prueba"))
                .andRespond(withSuccess("{\"alias\":\"microsoft365\"}", MediaType.APPLICATION_JSON));
        assertEquals("microsoft365", client("solo-pruebas").consultarMicrosoft365().get("alias"));
        server.verify();
    }

    @Test
    void sinSecretoNoHaceSolicitud() {
        var error = assertThrows(ResponseStatusException.class, () -> client("").consultarMicrosoft365());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        server.verify();
    }

    @Test
    void tokenRechazadoNoExponeRespuesta() {
        server.expect(requestTo(TOKEN)).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("dato-remoto-sensible"));
        var error = assertThrows(ResponseStatusException.class, () -> client("solo-pruebas").consultarMicrosoft365());
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        assertFalse(error.toString().contains("dato-remoto-sensible"));
        server.verify();
    }

    @Test
    void proveedorSinPermisos() {
        tokenOk();
        server.expect(requestTo(PROVIDER)).andRespond(withStatus(HttpStatus.FORBIDDEN));
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(ResponseStatusException.class,
                () -> client("solo-pruebas").consultarMicrosoft365()).getStatusCode());
        server.verify();
    }

    @Test
    void proveedorNoExiste() {
        tokenOk();
        server.expect(requestTo(PROVIDER)).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> client("solo-pruebas").consultarMicrosoft365()).getStatusCode());
        server.verify();
    }
    @Test
    void actualizaSoloAliasFijoConToken() {
        tokenOk();
        server.expect(requestTo(PROVIDER)).andExpect(method(HttpMethod.PUT))
                .andExpect(header("Authorization", "Bearer token-prueba"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"config\":{\"clientSecret\":\"solo-prueba\"}}"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));
        client("solo-pruebas").actualizarMicrosoft365(java.util.Map.of("config",
                java.util.Map.of("clientSecret", "solo-prueba")));
        server.verify();
    }

    @Test
    void actualizacionRechazadaNoExponeCuerpoRemoto() {
        tokenOk();
        server.expect(requestTo(PROVIDER)).andExpect(method(HttpMethod.PUT))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).body("dato-remoto-sensible"));
        var error = assertThrows(ResponseStatusException.class, () -> client("solo-pruebas")
                .actualizarMicrosoft365(java.util.Map.of()));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        assertFalse(error.toString().contains("dato-remoto-sensible"));
        server.verify();
    }

    private static final String PROVIDERS = BASE + "/admin/realms/test/identity-provider/instances";

    @Test
    void creaProveedorPorPostConToken() {
        tokenOk();
        server.expect(requestTo(PROVIDERS)).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-prueba"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andRespond(withStatus(HttpStatus.CREATED));
        client("solo-pruebas").crearMicrosoft365(java.util.Map.of("alias", "microsoft365", "providerId", "oidc"));
        server.verify();
    }

    @Test
    void creacionDuplicadaDevuelveConflictoSinExponerRespuesta() {
        tokenOk();
        server.expect(requestTo(PROVIDERS)).andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT).body("dato-remoto-sensible"));
        var error = assertThrows(ResponseStatusException.class, () -> client("solo-pruebas")
                .crearMicrosoft365(java.util.Map.of("alias", "microsoft365", "providerId", "oidc")));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertFalse(error.toString().contains("dato-remoto-sensible"));
        server.verify();
    }

    @Test
    void creacionRechazadaNoExponeCuerpoRemoto() {
        tokenOk();
        server.expect(requestTo(PROVIDERS)).andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).body("dato-remoto-sensible"));
        var error = assertThrows(ResponseStatusException.class, () -> client("solo-pruebas")
                .crearMicrosoft365(java.util.Map.of("alias", "microsoft365", "providerId", "oidc")));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        assertFalse(error.toString().contains("dato-remoto-sensible"));
        server.verify();
    }

    @Test
    void diagnosticoDistingueTokenRechazado() {
        server.expect(requestTo(TOKEN)).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("reservado"));
        var r = client("solo-pruebas").diagnosticarMicrosoft365();
        assertEquals("RECHAZADO", r.token());
        assertEquals("NO_VERIFICADO", r.proveedor());
        assertNull(r.datos());
        server.verify();
    }

    @Test
    void diagnosticoDistinguePermisosInsuficientes() {
        tokenOk();
        server.expect(requestTo(PROVIDER)).andExpect(method(HttpMethod.GET)).andRespond(withStatus(HttpStatus.FORBIDDEN));
        var r = client("solo-pruebas").diagnosticarMicrosoft365();
        assertEquals("OK", r.token());
        assertEquals("DENEGADO", r.proveedor());
        server.verify();
    }

    @Test
    void diagnosticoDistingueProveedorAusente() {
        tokenOk();
        server.expect(requestTo(PROVIDER)).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertEquals("AUSENTE", client("solo-pruebas").diagnosticarMicrosoft365().proveedor());
        server.verify();
    }

    @Test
    void diagnosticoSinSecretoNoHaceSolicitudes() {
        var r = client("").diagnosticarMicrosoft365();
        assertEquals("NO_CONFIGURADO", r.token());
        assertEquals("NO_VERIFICADO", r.proveedor());
        server.verify();
    }
}
