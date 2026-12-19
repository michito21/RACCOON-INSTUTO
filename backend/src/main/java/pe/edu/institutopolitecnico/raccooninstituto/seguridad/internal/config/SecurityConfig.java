
package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.config;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import org.springframework.security.authorization.AuthorizationDecision;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;

import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;

import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.AutorizacionInstitucional;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.adapter.AdaptadorIdentidadOidc;

import org.springframework.security.authorization.AuthorizationManager;

import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfig {

    // ==================================================
    // CADENA PRINCIPAL DE SEGURIDAD
    // ==================================================

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ClientRegistrationRepository registrations,
            AutorizacionInstitucional autorizacionService,
            @Value("${raccoon.public-url}") String publicUrl) throws Exception {

        // ==============================================
        // AUTENTICACION INSTITUCIONAL NORMAL
        // ==============================================

        var normalResolver = new DefaultOAuth2AuthorizationRequestResolver(
                registrations,
                "/oauth2/authorization");

        normalResolver.setAuthorizationRequestCustomizer(
                OAuth2AuthorizationRequestCustomizers.withPkce());

        // ==============================================
        // AUTENTICACION LOCAL DE EMERGENCIA
        // ==============================================

        var emergenciaResolver = new DefaultOAuth2AuthorizationRequestResolver(
                registrations,
                "/oauth2/authorization");

        emergenciaResolver.setAuthorizationRequestCustomizer(
                builder -> {

                    OAuth2AuthorizationRequestCustomizers
                            .withPkce()
                            .accept(builder);

                    builder.additionalParameters(params -> {

                        // Omitir el proveedor predeterminado.
                        params.put("kc_idp_hint", "");

                        // Solicitar una nueva autenticacion.
                        params.put("prompt", "login");
                    });
                });

        // ==============================================
        // SELECCION DEL MODO DE AUTENTICACION
        // ==============================================

        OAuth2AuthorizationRequestResolver authorizationResolver = new OAuth2AuthorizationRequestResolver() {

            private OAuth2AuthorizationRequestResolver seleccionar(
                    HttpServletRequest request) {

                return "emergencia".equals(
                        request.getParameter("modo"))
                                ? emergenciaResolver
                                : normalResolver;
            }

            @Override
            public OAuth2AuthorizationRequest resolve(
                    HttpServletRequest request) {

                return seleccionar(request)
                        .resolve(request);
            }

            @Override
            public OAuth2AuthorizationRequest resolve(
                    HttpServletRequest request,
                    String registrationId) {

                return seleccionar(request)
                        .resolve(
                                request,
                                registrationId);
            }
        };

        // ==============================================
        // CIERRE DE SESION OPENID CONNECT
        // ==============================================

        var logoutHandler = new OidcClientInitiatedLogoutSuccessHandler(
                registrations);

        logoutHandler.setPostLogoutRedirectUri(
                publicUrl + "/sesion-cerrada");

        logoutHandler.setDefaultTargetUrl(
                publicUrl + "/sesion-cerrada");

        AuthorizationManager<RequestAuthorizationContext> administrador = (authentication, context) -> {

            var authActual = authentication.get();

            boolean permitido = authActual != null
                    && authActual.isAuthenticated()
                    && authActual.getPrincipal() instanceof OidcUser usuario
                    && autorizacionService
                            .esAdministradorIdentidad(AdaptadorIdentidadOidc.desde(usuario));

            return new AuthorizationDecision(permitido);
        };

        // ==============================================
        // CONFIGURACION HTTP
        // ==============================================

        http

                // ==========================================
                // AUTORIZACION DE SOLICITUDES
                // ==========================================

                .authorizeHttpRequests(auth -> auth

                        // Estado publico de salud del backend.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health",
                                "/actuator/health/**")
                        .permitAll()

                        // Endpoints necesarios para OIDC.
                        .requestMatchers(
                                "/oauth2/**",
                                "/login/**",
                                "/error")
                        .permitAll()

                        // Identidad visual publica: unicamente lecturas explicitas.
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/publico/apariencia",
                                "/api/v1/publico/apariencia/recursos/LOGOTIPO",
                                "/api/v1/publico/apariencia/recursos/LOGOTIPO_OSCURO",
                                "/api/v1/publico/apariencia/recursos/FAVICON")
                        .permitAll()

                        // Sesion autenticada, incluso sin rol institucional.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/auth/sesion")
                        .authenticated()

                        // Consultas administrativas.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/core/instalacion/estado",
                                "/api/v1/core/institucion")
                        .access(administrador)

                        // Registro y actualizacion institucional.
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/core/institucion")
                        .access(administrador)

                        // Configuracion de apariencia institucional.
                        .requestMatchers(HttpMethod.GET, "/api/v1/core/apariencia")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/apariencia")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/apariencia")
                        .access(administrador)

                        // Recursos visuales: solo administradores.
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/core/apariencia/recursos",
                                "/api/v1/core/apariencia/recursos/{tipo}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT,
                                "/api/v1/core/apariencia/recursos/{tipo}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/v1/core/apariencia/recursos/{tipo}")
                        .access(administrador)

                        // Consulta administrativa de Microsoft 365.
                        .requestMatchers(HttpMethod.GET, "/api/v1/seguridad/microsoft365",
                                "/api/v1/seguridad/microsoft365/diagnostico")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/seguridad/microsoft365/secreto")
                        .access(administrador)

                        .requestMatchers(HttpMethod.POST, "/api/v1/seguridad/microsoft365/configuracion-inicial")
                        .access(administrador)

                        // Identidad y acceso: solo consulta administrativa.
                        .requestMatchers(HttpMethod.GET, "/api/v1/seguridad/identidad-acceso")
                        .access(administrador)

                        // Regionalizacion institucional: lectura y escritura administrativa.
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/core/regionalizacion",
                                "/api/v1/core/regionalizacion/catalogos")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/regionalizacion")
                        .access(administrador)

                        // Sedes institucionales: operaciones administrativas explicitas.
                        .requestMatchers(HttpMethod.GET, "/api/v1/core/sedes", "/api/v1/core/sedes/{id}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.POST, "/api/v1/core/sedes")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/sedes/{id}",
                                "/api/v1/core/sedes/{id}/estado", "/api/v1/core/sedes/{id}/principal")
                        .access(administrador)

                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/sedes/{id}")
                        .access(administrador)

                        // Locales fisicos: operaciones administrativas explicitas.
                        .requestMatchers(HttpMethod.GET, "/api/v1/core/sedes/{id}/locales",
                                "/api/v1/core/sedes/{id}/locales/{localId}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.POST, "/api/v1/core/sedes/{id}/locales")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/sedes/{id}/locales/{localId}",
                                "/api/v1/core/sedes/{id}/locales/{localId}/estado")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/sedes/{id}/locales/{localId}")
                        .access(administrador)

                        // Tipos de ambiente: catalogo institucional administrativo.
                        .requestMatchers(HttpMethod.GET, "/api/v1/core/tipos-ambiente",
                                "/api/v1/core/tipos-ambiente/{id}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.POST, "/api/v1/core/tipos-ambiente")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/tipos-ambiente/{id}",
                                "/api/v1/core/tipos-ambiente/{id}/estado")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/tipos-ambiente/{id}")
                        .access(administrador)

                        // Edificios y niveles: operaciones administrativas explicitas.
                        .requestMatchers(HttpMethod.GET, "/api/v1/core/sedes/{sede}/locales/{local}/edificios",
                                "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{id}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.POST, "/api/v1/core/sedes/{sede}/locales/{local}/edificios")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{id}",
                                "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{id}/estado")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{id}")
                        .access(administrador)

                        .requestMatchers(HttpMethod.GET, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles",
                                "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{id}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.POST, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{id}",
                                "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{id}/estado")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{id}")
                        .access(administrador)

                        // Ambientes: operaciones administrativas explicitas.
                        .requestMatchers(HttpMethod.GET, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{nivel}/ambientes",
                                "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{nivel}/ambientes/{id}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.POST, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{nivel}/ambientes")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{nivel}/ambientes/{id}",
                                "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{nivel}/ambientes/{id}/estado")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/sedes/{sede}/locales/{local}/edificios/{edificio}/niveles/{nivel}/ambientes/{id}")
                        .access(administrador)

                        // Ambientes por local: misma autorizacion que la jerarquia explicita.
                        .requestMatchers(HttpMethod.GET, "/api/v1/core/sedes/{sede}/locales/{local}/ambientes",
                                "/api/v1/core/sedes/{sede}/locales/{local}/ambientes/{id}")
                        .access(administrador)
                        .requestMatchers(HttpMethod.POST, "/api/v1/core/sedes/{sede}/locales/{local}/ambientes")
                        .access(administrador)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/core/sedes/{sede}/locales/{local}/ambientes/{id}",
                                "/api/v1/core/sedes/{sede}/locales/{local}/ambientes/{id}/estado")
                        .access(administrador)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/core/sedes/{sede}/locales/{local}/ambientes/{id}")
                        .access(administrador)

                        // Denegar recursos no autorizados explicitamente.
                        .anyRequest().denyAll())

                // ==========================================
                // RESPUESTAS DE AUTENTICACION
                // ==========================================

                .exceptionHandling(exceptions -> exceptions

                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED)))

                // ==========================================
                // AUTENTICACION OPENID CONNECT
                // ==========================================

                .oauth2Login(oauth -> oauth

                        .authorizationEndpoint(endpoint -> endpoint

                                .authorizationRequestResolver(
                                        authorizationResolver))

                        // Los tokens permanecen en el servidor,
                        // asociados a la sesion HTTP.

                        .authorizedClientRepository(
                                new HttpSessionOAuth2AuthorizedClientRepository())

                        // Redireccion despues de autenticar.

                        .defaultSuccessUrl(
                                publicUrl + "/",
                                true)

                        // Redireccion controlada ante errores.

                        .failureUrl(
                                publicUrl + "/?loginError=1"))

                // ==========================================
                // CIERRE DE SESION
                // ==========================================

                .logout(logout -> logout

                        .logoutSuccessHandler(
                                logoutHandler)

                        .invalidateHttpSession(true)

                        .clearAuthentication(true)

                        .deleteCookies(
                                "RACCOON_SESSION")

                        .permitAll());

        // La proteccion CSRF permanece habilitada
        // mediante la configuracion predeterminada
        // de Spring Security.

        return http.build();
    }
}
