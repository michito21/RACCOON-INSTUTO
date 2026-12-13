package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import java.util.Map;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365Response;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365RotacionRequest;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365ConfiguracionInicialRequest;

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
        return representar(client.consultarMicrosoft365());
    }

    private Microsoft365Response representar(Map<String, Object> idp) {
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

    /** Solo rota la credencial del proveedor actual. No modifica su identidad ni destino. */
    public synchronized void rotarSecreto(Microsoft365RotacionRequest request) {
        if (request == null || request.tenantId() == null || request.clientId() == null
                || !request.tenantId().matches(UUID_REGEX) || !request.clientId().matches(UUID_REGEX)
                || !secretoValido(request.nuevoClientSecret())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos de rotacion invalidos");
        }
        Map<String, Object> actual = client.consultarMicrosoft365();
        Microsoft365Response vista = representar(actual);
        if (!request.tenantId().equalsIgnoreCase(vista.tenantId())
                || !request.clientId().equalsIgnoreCase(vista.clientId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La identidad del proveedor cambio; recargar");
        }
        Map<?, ?> config = (Map<?, ?>) actual.get("config");
        String base = "https://login.microsoftonline.com/" + vista.tenantId();
        if (!Boolean.TRUE.equals(vista.habilitado())
                || !Boolean.FALSE.equals(vista.trustEmail()) || !Boolean.FALSE.equals(vista.storeToken())
                || !"raccoon-first-broker".equals(vista.firstBrokerLoginFlowAlias())
                || !vista.validacionFirmas() || !vista.jwksHabilitado() || !vista.pkceS256()
                || !vista.filtroTenantCorrecto() || !vista.endpointsMicrosoftCorrectos()
                || !"client_secret_post".equals(config.get("clientAuthMethod"))
                || !"https://graph.microsoft.com/oidc/userinfo".equals(config.get("userInfoUrl"))
                || !(base + "/oauth2/v2.0/logout").equals(config.get("logoutUrl"))
                || !Boolean.FALSE.equals(bool(config.get("disableNonce")))
                || !Boolean.FALSE.equals(bool(config.get("disableUserInfo")))
                || !vacio(config.get("tokenIntrospectionUrl"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Configuracion de seguridad incompatible con la rotacion");
        }
        // Copiar la representacion del servidor; nunca aceptar un mapa de configuracion del navegador.
        var nuevoConfig = new LinkedHashMap<String, Object>();
        for (var entry : config.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Configuracion remota invalida");
            }
            nuevoConfig.put(key, entry.getValue());
        }
        nuevoConfig.put("clientSecret", request.nuevoClientSecret());
        var nuevo = new LinkedHashMap<>(actual);
        nuevo.put("config", nuevoConfig);
        client.actualizarMicrosoft365(nuevo);
    }

    /** Solo para una instalacion sin proveedor microsoft365. Nunca elimina ni actualiza uno existente. */
    public synchronized void configurarInicial(Microsoft365ConfiguracionInicialRequest request) {
        if (request == null || !request.confirmarActivacion()
                || request.tenantId() == null || request.clientId() == null
                || !request.tenantId().matches(UUID_REGEX) || !request.clientId().matches(UUID_REGEX)
                || !secretoValido(request.nuevoClientSecret())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos de configuracion inicial invalidos");
        }
        try {
            client.consultarMicrosoft365();
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un proveedor microsoft365; no se permite reemplazarlo");
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().value() != 404) throw ex;
        }
        String tenant = request.tenantId().toLowerCase(Locale.ROOT);
        String clientId = request.clientId().toLowerCase(Locale.ROOT);
        String base = "https://login.microsoftonline.com/" + tenant;
        var config = new LinkedHashMap<String, String>();
        config.put("issuer", base + "/v2.0");
        config.put("authorizationUrl", base + "/oauth2/v2.0/authorize");
        config.put("tokenUrl", base + "/oauth2/v2.0/token");
        config.put("jwksUrl", base + "/discovery/v2.0/keys");
        config.put("logoutUrl", base + "/oauth2/v2.0/logout");
        config.put("userInfoUrl", "https://graph.microsoft.com/oidc/userinfo");
        config.put("clientId", clientId);
        config.put("clientSecret", request.nuevoClientSecret());
        config.put("clientAuthMethod", "client_secret_post");
        config.put("defaultScope", "openid profile email");
        config.put("validateSignature", "true");
        config.put("useJwksUrl", "true");
        config.put("pkceEnabled", "true");
        config.put("pkceMethod", "S256");
        config.put("filteredByClaim", "true");
        config.put("claimFilterName", "tid");
        config.put("claimFilterValue", tenant);
        config.put("disableNonce", "false");
        config.put("disableUserInfo", "false");
        config.put("syncMode", "IMPORT");
        config.put("allowAdminRoleMapping", "false");
        var provider = new LinkedHashMap<String, Object>();
        provider.put("alias", "microsoft365");
        provider.put("displayName", "Microsoft 365");
        provider.put("providerId", "oidc");
        provider.put("enabled", true);
        provider.put("trustEmail", false);
        provider.put("storeToken", false);
        provider.put("addReadTokenRoleOnCreate", false);
        provider.put("linkOnly", false);
        provider.put("hideOnLogin", false);
        provider.put("firstBrokerLoginFlowAlias", "raccoon-first-broker");
        provider.put("config", config);
        // El flujo seguro debe existir previamente en el realm. No se crean flujos ni se conceden roles.
        client.crearMicrosoft365(provider);
    }

    private static boolean vacio(Object value) {
        return value == null || value instanceof String s && s.isBlank();
    }

    private static boolean secretoValido(String value) {
        return value != null && !value.isBlank() && value.length() <= 1024
                && value.equals(value.strip()) && !value.matches("\\*+")
                && !value.contains("${") && value.chars().noneMatch(Character::isISOControl);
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
