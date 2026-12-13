package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;

class Microsoft365ServiceTests {
    private static final String TENANT = "11111111-1111-1111-1111-111111111111";
    private static final String BASE = "https://login.microsoftonline.com/" + TENANT;
    private final KeycloakAdminClient client = mock(KeycloakAdminClient.class);
    private final Microsoft365Service service = new Microsoft365Service(client, "http://127.0.0.1:8180/realms/test");

    private Map<String, Object> provider(String filter) {
        var config = new HashMap<String, Object>();
        config.put("issuer", BASE + "/v2.0");
        config.put("clientId", "22222222-2222-2222-2222-222222222222");
        config.put("authorizationUrl", BASE + "/oauth2/v2.0/authorize");
        config.put("tokenUrl", BASE + "/oauth2/v2.0/token");
        config.put("jwksUrl", BASE + "/discovery/v2.0/keys");
        config.put("filteredByClaim", "true");
        config.put("claimFilterName", "tid");
        config.put("claimFilterValue", filter);
        config.put("validateSignature", "true");
        config.put("useJwksUrl", "true");
        config.put("pkceEnabled", "true");
        config.put("pkceMethod", "S256");
        config.put("clientSecret", "no-debe-aparecer");
        return Map.of("alias", "microsoft365", "providerId", "oidc", "enabled", true, "config", config);
    }

    @Test
    void extraeSoloCamposPermitidos() {
        when(client.consultarMicrosoft365()).thenReturn(provider(TENANT));
        var result = service.consultar();
        assertEquals(TENANT, result.tenantId());
        assertTrue(result.filtroTenantCorrecto());
        assertTrue(result.endpointsMicrosoftCorrectos());
        assertTrue(result.pkceS256());
        assertTrue(result.validacionFirmas());
        assertTrue(result.jwksHabilitado());
        assertNull(result.trustEmail());
        assertFalse(result.toString().contains("no-debe-aparecer"));
    }

    @Test
    void detectaFiltroTenantIncorrecto() {
        when(client.consultarMicrosoft365()).thenReturn(provider("otro-tenant"));
        assertFalse(service.consultar().filtroTenantCorrecto());
    }

    @Test
    void rechazaProveedorInesperado() {
        when(client.consultarMicrosoft365()).thenReturn(Map.of("alias", "otro", "providerId", "oidc"));
        assertThrows(ResponseStatusException.class, service::consultar);
    }
}
