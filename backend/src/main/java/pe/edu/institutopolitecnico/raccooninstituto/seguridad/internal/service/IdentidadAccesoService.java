package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.service;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.client.KeycloakAdminClient;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.IdentidadAccesoResponse;
import pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto.IdentidadAccesoResponse.*;

@Service
public class IdentidadAccesoService {
    private final KeycloakAdminClient client;

    public IdentidadAccesoService(KeycloakAdminClient client) { this.client = client; }

    public IdentidadAccesoResponse consultar() {
        var lectura = client.consultarIdentidad();
        var r = lectura.realm();
        // Un HTTP 200 puede contener una representacion parcial. No presentarla como completa.
        if (texto(r, "realm") == null || bool(r, "enabled") == null
                || entero(r, "ssoSessionIdleTimeout") == null || texto(r, "browserFlow") == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Representacion del realm incompleta");
        }
        return new IdentidadAccesoResponse(texto(r, "realm"), bool(r, "enabled"), texto(r, "browserFlow"),
                new Politicas(bool(r, "registrationAllowed"), bool(r, "resetPasswordAllowed"),
                        bool(r, "bruteForceProtected"), bool(r, "permanentLockout"), entero(r, "failureFactor")),
                new Sesiones(entero(r, "ssoSessionIdleTimeout"), entero(r, "ssoSessionMaxLifespan"),
                        entero(r, "accessTokenLifespan"), bool(r, "revokeRefreshToken"), entero(r, "refreshTokenMaxReuse")),
                new Otp(texto(r, "otpPolicyType"), entero(r, "otpPolicyDigits"),
                        entero(r, "otpPolicyPeriod"), texto(r, "otpPolicyAlgorithm")),
                new Auditoria(bool(r, "eventsEnabled"), bool(r, "adminEventsEnabled"),
                        bool(r, "adminEventsDetailsEnabled"), largo(r, "adminEventsExpiration")),
                lectura.proveedores().stream().limit(100).map(p -> new Proveedor(texto(p, "alias"),
                        texto(p, "displayName"), texto(p, "providerId"), bool(p, "enabled"))).toList(),
                lectura.proveedores().size() >= 100,
                ejecuciones(lectura.navegador()), ejecuciones(lectura.primerAcceso()));
    }

    private static List<Ejecucion> ejecuciones(List<Map<String, Object>> datos) {
        return datos.stream().map(e -> new Ejecucion(texto(e, "displayName"), texto(e, "providerId"),
                texto(e, "requirement"), entero(e, "level"))).toList();
    }

    private static String texto(Map<String, Object> datos, String clave) {
        return datos.get(clave) instanceof String s ? s : null;
    }

    private static Boolean bool(Map<String, Object> datos, String clave) {
        return datos.get(clave) instanceof Boolean b ? b : null;
    }

    private static Long largo(Map<String, Object> datos, String clave) {
        Object v = datos.get(clave);
        if (v instanceof Integer i && i >= 0) return i.longValue();
        if (v instanceof Long l && l >= 0) return l;
        return null;
    }

    private static Integer entero(Map<String, Object> datos, String clave) {
        Long n = largo(datos, clave);
        return n != null && n <= Integer.MAX_VALUE ? n.intValue() : null;
    }
}
