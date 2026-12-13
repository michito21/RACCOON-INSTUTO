package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Cliente administrativo; no acepta destinos ni alias suministrados por el navegador. */
public final class KeycloakAdminClient {
    private static final ParameterizedTypeReference<Map<String, Object>> JSON =
            new ParameterizedTypeReference<>() {};
    private final RestClient rest;
    private static final ParameterizedTypeReference<List<Map<String, Object>>> JSON_LIST =
            new ParameterizedTypeReference<>() {};
    private final URI realmUri;
    private final URI tokenUri;
    private final URI providerUri;
    private final URI providersUri;
    private final String clientId;
    private final String secret;

    public KeycloakAdminClient(RestClient rest, String baseUrl, String realm,
            String clientId, String secret) {
        this.rest = rest;
        this.clientId = clientId;
        this.secret = secret;
        URI base = URI.create(baseUrl);
        boolean loopback = base.getHost() != null && Set.of("127.0.0.1", "localhost", "[::1]", "::1")
                .contains(base.getHost().toLowerCase(java.util.Locale.ROOT));
        if (base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null
                || base.getFragment() != null || !("https".equalsIgnoreCase(base.getScheme())
                || ("http".equalsIgnoreCase(base.getScheme()) && loopback))) {
            throw new IllegalArgumentException("Keycloak Admin requiere HTTPS o HTTP local y URL sin credenciales");
        }
        if (!realm.matches("[A-Za-z0-9_-]+") || clientId.isBlank()) {
            throw new IllegalArgumentException("Realm o cliente tecnico invalido");
        }
        String root = base.toString().replaceAll("/+$", "");
        tokenUri = URI.create(root + "/realms/" + realm + "/protocol/openid-connect/token");
        realmUri = URI.create(root + "/admin/realms/" + realm);
        providersUri = URI.create(realmUri + "/identity-provider/instances");
        providerUri = URI.create(providersUri + "/microsoft365");
    }

    public Map<String, Object> consultarMicrosoft365() {
        try {
            String accessToken = obtenerToken();
            var provider = rest.get().uri(providerUri)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .accept(MediaType.APPLICATION_JSON).retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                                    "Proveedor microsoft365 no encontrado");
                        }
                        throw upstreamError();
                    }).body(JSON);
            if (provider == null) {
                throw upstreamError();
            }
            return provider;
        } catch (RestClientException ex) {
            // No propagar el cuerpo remoto, tokens, credenciales ni la excepcion original.
            throw upstreamError();
        }
    }

    /** Actualiza exclusivamente la instancia fija, sin reintentos ni redirecciones. */
    public void actualizarMicrosoft365(Map<String, Object> provider) {
        try {
            String accessToken = obtenerToken();
            var response = rest.put().uri(providerUri)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(provider).retrieve()
                    .onStatus(status -> status.value() != 204, (request, remote) -> {
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                                "Keycloak no confirmo la actualizacion; verificar antes de reintentar");
                    }).toBodilessEntity();
            if (response.getStatusCode().value() != 204) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Keycloak no confirmo la actualizacion; verificar antes de reintentar");
            }
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Resultado de actualizacion no confirmado; verificar antes de reintentar");
        }
    }

    /** Crea solamente el alias fijo; Keycloak rechaza duplicados incluso ante concurrencia. */
    public void crearMicrosoft365(Map<String, Object> provider) {
        if (!"microsoft365".equals(provider.get("alias")) || !"oidc".equals(provider.get("providerId"))) {
            throw new IllegalArgumentException("Proveedor no permitido");
        }
        try {
            String accessToken = obtenerToken();
            var response = rest.post().uri(providersUri)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(provider).retrieve()
                    .onStatus(status -> status.value() != 201, (request, remote) -> {
                        if (remote.getStatusCode().value() == 409) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT,
                                    "El proveedor microsoft365 ya existe");
                        }
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                                "Keycloak no confirmo la creacion; verificar antes de reintentar");
                    }).toBodilessEntity();
            if (response.getStatusCode().value() != 201) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Keycloak no confirmo la creacion; verificar antes de reintentar");
            }
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Resultado de creacion no confirmado; verificar antes de reintentar");
        }
    }

    /** Resultado interno: el mapa remoto nunca debe llegar a la respuesta HTTP ni a logs. */
    public record LecturaDiagnostica(String token, String proveedor, Map<String, Object> datos) {
        @Override public String toString() { return "LecturaDiagnostica[contenido reservado]"; }
    }

    private static final class EstadoRemoto extends RuntimeException {
        private final int estado;
        EstadoRemoto(int estado) { this.estado = estado; }
    }

    public LecturaDiagnostica diagnosticarMicrosoft365() {
        if (secret == null || secret.isBlank()) {
            return new LecturaDiagnostica("NO_CONFIGURADO", "NO_VERIFICADO", null);
        }
        final String token;
        try {
            token = obtenerToken(true);
        } catch (EstadoRemoto ex) {
            String estado = switch (ex.estado) {
                case 400, 401, 403 -> "RECHAZADO";
                default -> "HTTP_ERROR";
            };
            return new LecturaDiagnostica(estado, "NO_VERIFICADO", null);
        } catch (RestClientException | ResponseStatusException ex) {
            return new LecturaDiagnostica("NO_CONFIRMADO", "NO_VERIFICADO", null);
        }
        try {
            var datos = rest.get().uri(providerUri)
                    .headers(headers -> headers.setBearerAuth(token))
                    .accept(MediaType.APPLICATION_JSON).retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                        throw new EstadoRemoto(response.getStatusCode().value());
                    }).body(JSON);
            return new LecturaDiagnostica("OK", datos == null ? "NO_CONFIRMADO" : "OK", datos);
        } catch (EstadoRemoto ex) {
            String estado = switch (ex.estado) {
                case 401, 403 -> "DENEGADO";
                case 404 -> "AUSENTE";
                default -> "HTTP_ERROR";
            };
            return new LecturaDiagnostica("OK", estado, null);
        } catch (RestClientException ex) {
            return new LecturaDiagnostica("OK", "NO_CONFIRMADO", null);
        }
    }

    /** Lectura interna: nunca serializar estas representaciones remotas. */
    public record LecturaIdentidad(Map<String, Object> realm,
            List<Map<String, Object>> proveedores, List<Map<String, Object>> navegador,
            List<Map<String, Object>> primerAcceso) {
        @Override public String toString() { return "LecturaIdentidad[contenido reservado]"; }
    }

    public LecturaIdentidad consultarIdentidad() {
        try {
            String token = obtenerToken();
            var realm = leerIdentidad(realmUri, token, JSON);
            var proveedores = leerIdentidad(URI.create(providersUri + "?briefRepresentation=true&first=0&max=101"), token, JSON_LIST);
            var navegador = leerIdentidad(URI.create(realmUri + "/authentication/flows/raccoon-browser/executions"), token, JSON_LIST);
            var primerAcceso = leerIdentidad(URI.create(realmUri + "/authentication/flows/raccoon-first-broker/executions"), token, JSON_LIST);
            return new LecturaIdentidad(realm, proveedores, navegador, primerAcceso);
        } catch (RestClientException ex) {
            throw upstreamError();
        }
    }

    private <T> T leerIdentidad(URI uri, String token, ParameterizedTypeReference<T> tipo) {
        T resultado = rest.get().uri(uri).headers(h -> h.setBearerAuth(token))
                .accept(MediaType.APPLICATION_JSON).retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                            "No se pudo consultar la configuracion de identidad de Keycloak");
                }).body(tipo);
        if (resultado == null) throw upstreamError();
        return resultado;
    }

    private String obtenerToken() {
        return obtenerToken(false);
    }

    private String obtenerToken(boolean diagnostico) {
        if (secret == null || secret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Cliente tecnico de Keycloak no configurado");
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", secret);
        var token = rest.post().uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON)
                .body(form).retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                    if (diagnostico) throw new EstadoRemoto(response.getStatusCode().value());
                    throw upstreamError();
                }).body(JSON);
        if (token == null || !(token.get("access_token") instanceof String accessToken)
                || !accessToken.matches("[A-Za-z0-9._~+/=-]+")
                || !(token.get("token_type") instanceof String kind)
                || !"Bearer".equalsIgnoreCase(kind)) {
            throw upstreamError();
        }
        return accessToken;
    }

    private static ResponseStatusException upstreamError() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "No se pudo consultar Keycloak");
    }
}
