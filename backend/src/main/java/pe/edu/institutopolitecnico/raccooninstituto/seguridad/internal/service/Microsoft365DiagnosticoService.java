package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.MicrosoftMetadataClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365DiagnosticoResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.Microsoft365DiagnosticoResponse.Comprobacion;

@Service
public class Microsoft365DiagnosticoService {
    private final KeycloakAdminClient keycloak;
    private final Microsoft365Service configuracion;
    private final MicrosoftMetadataClient microsoft;

    public Microsoft365DiagnosticoService(KeycloakAdminClient keycloak, Microsoft365Service configuracion,
            MicrosoftMetadataClient microsoft) {
        this.keycloak = keycloak;
        this.configuracion = configuracion;
        this.microsoft = microsoft;
    }

    public Microsoft365DiagnosticoResponse ejecutar() {
        var lista = new ArrayList<Comprobacion>();
        var lectura = keycloak.diagnosticarMicrosoft365();
        String token = lectura.token();
        Boolean conexion = switch (token) {
            case "OK", "RECHAZADO", "HTTP_ERROR" -> true;
            case "NO_CONFIGURADO" -> null;
            default -> false;
        };
        agregar(lista, "keycloak", "Respuesta HTTP de Keycloak", conexion,
                "Respuesta del endpoint tecnico recibida.", "No se confirmo una respuesta valida.");
        agregar(lista, "token", "Autenticacion del cliente tecnico", "OK".equals(token),
                "Token tecnico obtenido.", switch (token) {
                    case "NO_CONFIGURADO" -> "Cliente tecnico sin secreto configurado.";
                    case "RECHAZADO" -> "Solicitud de token rechazada; revisar cliente, credencial y configuracion.";
                    default -> "No se pudo confirmar la autenticacion tecnica.";
                });
        String proveedor = lectura.proveedor();
        agregar(lista, "proveedor", "Consulta del proveedor Microsoft 365",
                "NO_VERIFICADO".equals(proveedor) ? null : "OK".equals(proveedor),
                "Lectura administrativa completada.", switch (proveedor) {
                    case "AUSENTE" -> "Keycloak devolvio HTTP 404; revisar el realm y el proveedor.";
                    case "DENEGADO" -> "Acceso administrativo rechazado (401/403); revisar audiencia y permisos.";
                    default -> "No se pudo confirmar la lectura del proveedor.";
                });
        var remota = new MicrosoftMetadataClient.Resultado(null, null, null);
        if ("OK".equals(proveedor)) {
            try {
                var datos = configuracion.representar(lectura.datos());
                var config = (Map<?, ?>) lectura.datos().get("config");
                agregar(lista, "habilitado", "Proveedor habilitado", Boolean.TRUE.equals(datos.habilitado()), "Activo.", "Deshabilitado o desconocido.");
                agregar(lista, "identificadores", "Tenant ID y Client ID", datos.tenantId() != null && datos.clientId() != null, "Formato UUID reconocido.", "Identificadores invalidos o ausentes.");
                agregar(lista, "firmas", "Validacion de firmas y JWKS", datos.validacionFirmas() && datos.jwksHabilitado(), "Ambos habilitados.", "Revisar validacion de firmas y JWKS.");
                agregar(lista, "pkce_nonce", "PKCE S256 y nonce", datos.pkceS256() && falso(config.get("disableNonce")), "Configuracion esperada.", "Revisar PKCE o nonce.");
                agregar(lista, "tenant", "Filtro del tenant", datos.filtroTenantCorrecto(), "Filtro tid coincide con el emisor.", "El filtro no coincide o esta deshabilitado.");
                String base = "https://login.microsoftonline.com/" + datos.tenantId();
                boolean endpoints = datos.endpointsMicrosoftCorrectos()
                        && (base + "/oauth2/v2.0/logout").equals(config.get("logoutUrl"))
                        && "https://graph.microsoft.com/oidc/userinfo".equals(config.get("userInfoUrl"));
                agregar(lista, "endpoints", "Endpoints guardados", endpoints, "Coinciden con los destinos esperados.", "Revisar los endpoints del proveedor.");
                agregar(lista, "broker", "Flujo de primer acceso (alias)", "raccoon-first-broker".equals(datos.firstBrokerLoginFlowAlias()), "Alias esperado; no verifica las ejecuciones del flujo.", "Alias distinto del esperado.");
                agregar(lista, "vinculacion", "Confianza de correo y tokens", Boolean.FALSE.equals(datos.trustEmail()) && Boolean.FALSE.equals(datos.storeToken()), "Ambos deshabilitados.", "Revisar confianza de correo y almacenamiento de tokens.");
                agregar(lista, "credencial", "Credencial configurada", config.get("clientSecret") instanceof String s && !s.isBlank(), "Keycloak informa un valor presente; no valida su vigencia.", "No se informo una credencial.");
                if (datos.tenantId() != null) remota = microsoft.consultar(datos.tenantId());
            } catch (ResponseStatusException ex) {
                agregar(lista, "estructura", "Estructura del proveedor", false, "", "Representacion inesperada de Keycloak.");
            }
        }
        agregar(lista, "metadata", "Metadatos publicos OIDC de Microsoft", remota.metadatos(), "Documento recibido por Spring Boot.", "No se obtuvo el documento publico.");
        agregar(lista, "coincidencia", "Coincidencia de metadatos oficiales", remota.coincidencia(), "Emisor y endpoints esperados.", "El documento no coincide con los destinos esperados.");
        agregar(lista, "jwks_publico", "Claves publicas JWKS de Microsoft", remota.jwks(), "Documento con al menos una clave RSA de firma.", "No se confirmaron claves publicas de firma.");
        lista.add(new Comprobacion("login", "Autenticacion real y vigencia del secreto", "NO_VERIFICADO", "Requiere iniciar sesion desde un navegador nuevo. No se envia el secreto a Microsoft durante el diagnostico."));
        return new Microsoft365DiagnosticoResponse(Instant.now().toString(), List.copyOf(lista));
    }

    private static boolean falso(Object v) { return Boolean.FALSE.equals(v) || "false".equals(v); }

    private static void agregar(List<Comprobacion> lista, String codigo, String etiqueta, Boolean ok, String correcto, String revisar) {
        lista.add(new Comprobacion(codigo, etiqueta, ok == null ? "NO_VERIFICADO" : ok ? "CORRECTO" : "REVISAR",
                ok == null ? "No comprobado por falta de condiciones previas." : ok ? correcto : revisar));
    }
}
