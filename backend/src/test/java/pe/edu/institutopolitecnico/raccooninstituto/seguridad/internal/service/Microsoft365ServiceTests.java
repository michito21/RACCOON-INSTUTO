package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.mockito.ArgumentCaptor;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365RotacionRequest;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365ConfiguracionInicialRequest;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.MicrosoftMetadataClient;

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
    private static final String CLIENT = "22222222-2222-2222-2222-222222222222";

    @SuppressWarnings("unchecked")
    private Map<String, Object> providerSeguro() {
        var idp = new HashMap<>(provider(TENANT));
        idp.put("trustEmail", false);
        idp.put("storeToken", false);
        idp.put("firstBrokerLoginFlowAlias", "raccoon-first-broker");
        var config = (Map<String, Object>) idp.get("config");
        config.put("clientAuthMethod", "client_secret_post");
        config.put("userInfoUrl", "https://graph.microsoft.com/oidc/userinfo");
        config.put("logoutUrl", BASE + "/oauth2/v2.0/logout");
        config.put("disableNonce", "false");
        config.put("disableUserInfo", "false");
        config.put("syncMode", "IMPORT");
        config.put("clientSecret", "**********");
        config.put("otroParametro", "conservar");
        return idp;
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void rotacionCambiaSoloSecreto() {
        var actual = providerSeguro();
        when(client.consultarMicrosoft365()).thenReturn(actual);
        service.rotarSecreto(new Microsoft365RotacionRequest(TENANT, CLIENT, "nuevo-solo-prueba"));
        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(client).actualizarMicrosoft365(captor.capture());
        var esperado = new HashMap<>(actual);
        var configEsperado = new HashMap<>((Map<String, Object>) actual.get("config"));
        configEsperado.put("clientSecret", "nuevo-solo-prueba");
        esperado.put("config", configEsperado);
        assertEquals(esperado, captor.getValue());
        assertEquals("**********", ((Map<?, ?>) actual.get("config")).get("clientSecret"));
    }

    @Test
    void noPermiteSecretosInvalidos() {
        for (String value : new String[]{null, "", "**********", "${vault.test}", " con-espacio", "x\ny", "x".repeat(1025)}) {
            var request = new Microsoft365RotacionRequest(TENANT, CLIENT, value);
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                    () -> service.rotarSecreto(request)).getStatusCode());
        }
        verifyNoInteractions(client);
    }

    @Test
    void noPermiteCambiarTenantOClientId() {
        when(client.consultarMicrosoft365()).thenReturn(providerSeguro());
        for (var request : new Microsoft365RotacionRequest[]{
                new Microsoft365RotacionRequest(CLIENT, CLIENT, "nuevo"),
                new Microsoft365RotacionRequest(TENANT, TENANT, "nuevo")}) {
            assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                    () -> service.rotarSecreto(request)).getStatusCode());
        }
        verify(client, never()).actualizarMicrosoft365(anyMap());
    }

    @Test
    @SuppressWarnings("unchecked")
    void rechazaDestinoOConfiguracionInseguros() {
        for (var key : new String[]{"tokenUrl", "userInfoUrl", "logoutUrl", "tokenIntrospectionUrl",
                "disableNonce", "validateSignature", "clientAuthMethod", "claimFilterValue"}) {
            var actual = providerSeguro();
            ((Map<String, Object>) actual.get("config")).put(key, "incorrecto");
            when(client.consultarMicrosoft365()).thenReturn(actual);
            assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                    () -> service.rotarSecreto(new Microsoft365RotacionRequest(TENANT, CLIENT, "nuevo"))).getStatusCode());
        }
        verify(client, never()).actualizarMicrosoft365(anyMap());
    }

    @Test
    void requestNoExponeSecretoEnToString() {
        assertFalse(new Microsoft365RotacionRequest(TENANT, CLIENT, "valor-reservado").toString()
                .contains("valor-reservado"));
    }

    private Microsoft365ConfiguracionInicialRequest inicial() {
        return new Microsoft365ConfiguracionInicialRequest(TENANT, CLIENT, "solo-prueba", true);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void creaProveedorSoloSiNoExisteConConfiguracionSegura() {
        when(client.consultarMicrosoft365()).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        service.configurarInicial(inicial());
        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(client).crearMicrosoft365(captor.capture());
        Map<?, ?> p = captor.getValue();
        Map<?, ?> c = (Map<?, ?>) p.get("config");
        assertEquals("microsoft365", p.get("alias"));
        assertEquals("oidc", p.get("providerId"));
        assertEquals(true, p.get("enabled"));
        assertEquals(false, p.get("trustEmail"));
        assertEquals(false, p.get("storeToken"));
        assertEquals("raccoon-first-broker", p.get("firstBrokerLoginFlowAlias"));
        assertEquals(BASE + "/v2.0", c.get("issuer"));
        assertEquals(BASE + "/oauth2/v2.0/authorize", c.get("authorizationUrl"));
        assertEquals(BASE + "/oauth2/v2.0/token", c.get("tokenUrl"));
        assertEquals(BASE + "/discovery/v2.0/keys", c.get("jwksUrl"));
        assertEquals(BASE + "/oauth2/v2.0/logout", c.get("logoutUrl"));
        assertEquals("https://graph.microsoft.com/oidc/userinfo", c.get("userInfoUrl"));
        assertEquals(CLIENT, c.get("clientId"));
        assertEquals("solo-prueba", c.get("clientSecret"));
        assertEquals("true", c.get("validateSignature"));
        assertEquals("true", c.get("useJwksUrl"));
        assertEquals("true", c.get("pkceEnabled"));
        assertEquals("S256", c.get("pkceMethod"));
        assertEquals("true", c.get("filteredByClaim"));
        assertEquals("tid", c.get("claimFilterName"));
        assertEquals(TENANT, c.get("claimFilterValue"));
        assertEquals("false", c.get("disableNonce"));
        assertEquals("false", c.get("allowAdminRoleMapping"));
        verify(client, never()).actualizarMicrosoft365(anyMap());
    }

    @Test
    void noReemplazaProveedorExistenteInclusoDeshabilitado() {
        var actual = providerSeguro();
        actual.put("enabled", false);
        when(client.consultarMicrosoft365()).thenReturn(actual);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.configurarInicial(inicial())).getStatusCode());
        verify(client, never()).crearMicrosoft365(anyMap());
        verify(client, never()).actualizarMicrosoft365(anyMap());
    }

    @Test
    void noConfundeErrorDeConexionConProveedorAusente() {
        when(client.consultarMicrosoft365()).thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(ResponseStatusException.class,
                () -> service.configurarInicial(inicial())).getStatusCode());
        verify(client, never()).crearMicrosoft365(anyMap());
    }

    @Test
    void validaIdentificadoresSecretoYConfirmacionAntesDeConsultar() {
        for (var request : new Microsoft365ConfiguracionInicialRequest[]{
                new Microsoft365ConfiguracionInicialRequest(TENANT, CLIENT, "solo-prueba", false),
                new Microsoft365ConfiguracionInicialRequest("https://ejemplo.invalid", CLIENT, "solo-prueba", true),
                new Microsoft365ConfiguracionInicialRequest(TENANT, "invalido", "solo-prueba", true),
                new Microsoft365ConfiguracionInicialRequest(TENANT, CLIENT, "**********", true)}) {
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                    () -> service.configurarInicial(request)).getStatusCode());
        }
        verifyNoInteractions(client);
    }

    @Test
    void configuracionInicialNoExponeSecretoEnToString() {
        assertFalse(inicial().toString().contains("solo-prueba"));
    }

    @Test
    void diagnosticoNoExponeSecretosNiConfirmaAutenticacionReal() {
        var p = providerSeguro();
        when(client.diagnosticarMicrosoft365()).thenReturn(new KeycloakAdminClient.LecturaDiagnostica("OK", "OK", p));
        var microsoft = mock(MicrosoftMetadataClient.class);
        when(microsoft.consultar(TENANT)).thenReturn(new MicrosoftMetadataClient.Resultado(true, true, true));
        var r = new Microsoft365DiagnosticoService(client, service, microsoft).ejecutar();
        assertEquals(16, r.comprobaciones().size());
        assertEquals(15, r.comprobaciones().stream().filter(c -> c.estado().equals("CORRECTO")).count());
        assertTrue(r.comprobaciones().stream().anyMatch(c -> c.codigo().equals("login") && c.estado().equals("NO_VERIFICADO")));
        assertFalse(r.toString().contains("**********"));
        assertFalse(r.toString().contains("otroParametro"));
        verify(client, never()).actualizarMicrosoft365(anyMap());
        verify(client, never()).crearMicrosoft365(anyMap());
    }

    @Test
    void diagnosticoNoConsultaMicrosoftSiProveedorAusente() {
        when(client.diagnosticarMicrosoft365()).thenReturn(new KeycloakAdminClient.LecturaDiagnostica("OK", "AUSENTE", null));
        var microsoft = mock(MicrosoftMetadataClient.class);
        var r = new Microsoft365DiagnosticoService(client, service, microsoft).ejecutar();
        assertTrue(r.comprobaciones().stream().anyMatch(c -> c.codigo().equals("proveedor") && c.estado().equals("REVISAR")));
        verifyNoInteractions(microsoft);
    }
}
