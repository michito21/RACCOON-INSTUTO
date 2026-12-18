package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto;

import java.util.List;

/** Lista explicita de campos permitidos. Los valores ausentes se conservan como null. */
public record IdentidadAccesoResponse(String realm, Boolean habilitado, String flujoNavegadorActivo,
        Politicas politicas, Sesiones sesiones, Otp otp, Auditoria auditoria,
        List<Proveedor> proveedores, boolean listaProveedoresLimitada,
        List<Ejecucion> flujoNavegadorRaccoon, List<Ejecucion> flujoPrimerAccesoRaccoon) {
    public record Politicas(Boolean registroPublico, Boolean restablecimientoPublico,
            Boolean proteccionFuerzaBruta, Boolean bloqueoPermanente, Integer intentosFallidos) {}
    public record Sesiones(Integer inactividadSsoSegundos, Integer maximaSsoSegundos,
            Integer accessTokenSegundos, Boolean revocarRefreshToken, Integer reutilizacionMaximaRefreshToken) {}
    public record Otp(String tipo, Integer digitos, Integer periodoSegundos, String algoritmo) {}
    public record Auditoria(Boolean eventosUsuarios, Boolean eventosAdministrativos,
            Boolean incluirRepresentacion, Long expiracionSegundos) {}
    public record Proveedor(String alias, String nombre, String tipo, Boolean habilitado) {}
    public record Ejecucion(String nombre, String proveedor, String requisito, Integer nivel) {}
}
