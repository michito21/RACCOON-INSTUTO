package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;

@Configuration(proxyBeanMethods = false)
public class KeycloakAdminConfig {

    @Bean
    KeycloakAdminClient keycloakAdminClient(
            @Value("${raccoon.keycloak.admin.base-url}") String baseUrl,
            @Value("${raccoon.keycloak.admin.realm}") String realm,
            @Value("${raccoon.keycloak.admin.client-id}") String clientId,
            @Value("${raccoon.keycloak.admin.client-secret}") String clientSecret) {
        var http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(10));
        var rest = RestClient.builder().requestFactory(factory).build();
        return new KeycloakAdminClient(rest, baseUrl, realm, clientId, clientSecret);
    }
}
