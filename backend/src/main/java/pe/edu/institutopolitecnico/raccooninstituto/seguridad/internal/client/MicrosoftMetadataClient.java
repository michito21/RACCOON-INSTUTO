package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Cliente publico separado: sin credenciales, URLs arbitrarias ni redirecciones. */
@Component
public class MicrosoftMetadataClient {
    private static final Pattern UUID = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};
    private final RestClient rest;

    public MicrosoftMetadataClient() {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(10));
        rest = RestClient.builder().requestFactory(factory).build();
    }

    MicrosoftMetadataClient(RestClient rest) { this.rest = rest; }

    // null indica una comprobacion no realizada, no un resultado negativo.
    public record Resultado(Boolean metadatos, Boolean coincidencia, Boolean jwks) {}

    public Resultado consultar(String tenant) {
        if (tenant == null || !UUID.matcher(tenant).matches()) return new Resultado(null, null, null);
        String base = "https://login.microsoftonline.com/" + tenant;
        var metadata = leer(base + "/v2.0/.well-known/openid-configuration");
        if (metadata == null) return new Resultado(false, null, null);
        boolean coincide = (base + "/v2.0").equals(metadata.get("issuer"))
                && (base + "/oauth2/v2.0/authorize").equals(metadata.get("authorization_endpoint"))
                && (base + "/oauth2/v2.0/token").equals(metadata.get("token_endpoint"))
                && (base + "/discovery/v2.0/keys").equals(metadata.get("jwks_uri"))
                && (base + "/oauth2/v2.0/logout").equals(metadata.get("end_session_endpoint"))
                && "https://graph.microsoft.com/oidc/userinfo".equals(metadata.get("userinfo_endpoint"));
        if (!coincide) return new Resultado(true, false, null);
        // Nunca seguir una URL recibida en los metadatos, aun si parece confiable.
        var jwks = leer(base + "/discovery/v2.0/keys");
        boolean claves = jwks != null && jwks.get("keys") instanceof Collection<?> keys
                && keys.stream().anyMatch(key -> key instanceof Map<?, ?> k
                    && "RSA".equals(k.get("kty")) && "sig".equals(k.get("use"))
                    && texto(k.get("kid")) && texto(k.get("n")) && texto(k.get("e")));
        return new Resultado(true, true, claves);
    }

    private Map<String, Object> leer(String url) {
        try {
            return rest.get().uri(URI.create(url)).accept(MediaType.APPLICATION_JSON).retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
                    }).body(JSON);
        } catch (RestClientException | ResponseStatusException ex) {
            return null;
        }
    }

    private static boolean texto(Object valor) { return valor instanceof String s && !s.isBlank(); }
}
