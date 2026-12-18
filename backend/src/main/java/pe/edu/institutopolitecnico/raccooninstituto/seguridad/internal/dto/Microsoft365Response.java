package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto;

/** Contrato explicito: no contiene secretos, tokens ni el mapa de configuracion remoto. */
public record Microsoft365Response(
        String alias,
        String providerId,
        Boolean habilitado,
        String tenantId,
        String clientId,
        String uriRedireccion,
        Boolean trustEmail,
        Boolean storeToken,
        String firstBrokerLoginFlowAlias,
        String defaultScope,
        boolean validacionFirmas,
        boolean jwksHabilitado,
        boolean pkceS256,
        boolean filtroTenantCorrecto,
        boolean endpointsMicrosoftCorrectos) {
}
