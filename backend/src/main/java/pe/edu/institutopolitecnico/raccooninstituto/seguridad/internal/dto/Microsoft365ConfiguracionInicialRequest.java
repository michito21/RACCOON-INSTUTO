package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto;

/** La activacion inicial es explicita; no acepta URLs, alias ni opciones de seguridad. */
public record Microsoft365ConfiguracionInicialRequest(String tenantId, String clientId,
        String nuevoClientSecret, boolean confirmarActivacion) {
    @Override
    public String toString() {
        return "Microsoft365ConfiguracionInicialRequest[contenido reservado]";
    }
}
