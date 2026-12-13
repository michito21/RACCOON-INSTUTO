package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient.LecturaIdentidad;

class IdentidadAccesoServiceTests {
    private final KeycloakAdminClient client = mock(KeycloakAdminClient.class);
    private final IdentidadAccesoService service = new IdentidadAccesoService(client);

    private Map<String, Object> realm() {
        return Map.of("realm", "test", "enabled", true, "browserFlow", "raccoon-browser",
                "ssoSessionIdleTimeout", 1800, "bruteForceProtected", false,
                "adminEventsEnabled", true, "privateKey", "no-publicar");
    }

    @Test void seleccionaCamposYConservaAusencias() {
        when(client.consultarIdentidad()).thenReturn(new LecturaIdentidad(realm(),
                List.of(Map.of("alias", "microsoft365", "enabled", true,
                        "config", Map.of("clientSecret", "no-publicar"))),
                List.of(Map.of("providerId", "auth-otp-form", "requirement", "REQUIRED", "level", 1)), List.of()));
        var r = service.consultar();
        assertEquals(1800, r.sesiones().inactividadSsoSegundos());
        assertEquals(Boolean.FALSE, r.politicas().proteccionFuerzaBruta());
        assertNull(r.politicas().registroPublico());
        assertEquals(Boolean.TRUE, r.auditoria().eventosAdministrativos());
        assertEquals("microsoft365", r.proveedores().getFirst().alias());
        assertEquals("REQUIRED", r.flujoNavegadorRaccoon().getFirst().requisito());
        assertFalse(r.toString().contains("no-publicar"));
    }

    @Test void rechazaRepresentacionParcial() {
        when(client.consultarIdentidad()).thenReturn(new LecturaIdentidad(Map.of("realm", "test"), List.of(), List.of(), List.of()));
        assertEquals(502, assertThrows(ResponseStatusException.class, service::consultar).getStatusCode().value());
    }

    @Test void limitaListaDeProveedores() {
        List<Map<String, Object>> lista = java.util.Collections.nCopies(101, Map.of("alias", "test"));
        when(client.consultarIdentidad()).thenReturn(new LecturaIdentidad(realm(), lista, List.of(), List.of()));
        var r = service.consultar();
        assertEquals(100, r.proveedores().size());
        assertTrue(r.listaProveedoresLimitada());
    }
}
