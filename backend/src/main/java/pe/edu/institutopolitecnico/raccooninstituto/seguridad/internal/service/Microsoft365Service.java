package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365Response;

@Service
public class Microsoft365Service {
    private static final String UUID_REGEX = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
    private static final Pattern ISSUER = Pattern.compile(
            "https://login\\.microsoftonline\\.com/(" + UUID_REGEX + ")/v2\\.0");
    private final KeycloakAdminClient client;
    private final String redirectUri;

    public Microsoft365Service(KeycloakAdminClient client,
            @Value("${spring.security.oauth2.client.provider.keycloak.issuer-uri}") String keycloakIssuer) {
        this.client = client;
        this.redirectUri = keycloakIssuer.replaceAll("/+$", "") + "/broker/microsoft365/endpoint";
    }

    public Microsoft365Response consultar() {
        Map<String, Object> idp = client.consultarMicrosoft365();
        if (!"microsoft365".equals(idp.get("alias")) || !"oidc".equals(idp.get("providerId"))
                || !(idp.get("config") instanceof Map<?, ?> config)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Proveedor inesperado de Keycloak");
        }
        String issuer = text(config.get("issuer"));
        var match = ISSUER.matcher(issuer == null ? "" : issuer);
        String tenant = match.matches() ? match.group(1) : null;
        String clientId = text(config.get("clientId"));
        if (clientId != null && !clientId.matches(UUID_REGEX)) {
            clientId = null;
        }
        String base = tenant == null ? null : "https://login.microsoftonline.com/" + tenant;
        boolean endpoints = base != null
                && (base + "/oauth2/v2.0/authorize").equals(config.get("authorizationUrl"))
                && (base + "/oauth2/v2.0/token").equals(config.get("tokenUrl"))
                && (base + "/discovery/v2.0/keys").equals(config.get("jwksUrl"));
        boolean tenantFilter = tenant != null && enabled(config.get("filteredByClaim"))
                && "tid".equals(config.get("claimFilterName"))
                && tenant.equalsIgnoreCase(text(config.get("claimFilterValue")));
        return new Microsoft365Response(
                "microsoft365", "oidc", bool(idp.get("enabled")), tenant, clientId, redirectUri,
                bool(idp.get("trustEmail")), bool(idp.get("storeToken")),
                text(idp.get("firstBrokerLoginFlowAlias")), text(config.get("defaultScope")),
                enabled(config.get("validateSignature")), enabled(config.get("useJwksUrl")),
                enabled(config.get("pkceEnabled")) && "S256".equals(config.get("pkceMethod")),
                tenantFilter, endpoints);
    }

    private static String text(Object value) {
        return value instanceof String s ? s : null;
    }

    private static Boolean bool(Object value) {
        if (value instanceof Boolean b) return b;
        if ("true".equals(value)) return true;
        if ("false".equals(value)) return false;
        return null;
    }

    private static boolean enabled(Object value) {
        return Boolean.TRUE.equals(bool(value));
    }
}
