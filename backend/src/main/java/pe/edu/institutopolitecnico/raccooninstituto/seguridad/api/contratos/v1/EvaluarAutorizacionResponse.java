package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.contratos.v1;

public record EvaluarAutorizacionResponse(
        boolean permitido, Long usuarioId, String codigo) {

    public EvaluarAutorizacionResponse {
        if (permitido) {
            if (usuarioId == null || usuarioId <= 0 || !"AUTORIZADO".equals(codigo)) {
                throw new IllegalArgumentException("Resultado autorizado invalido");
            }
        } else if (usuarioId != null || !"ACCESO_DENEGADO".equals(codigo)) {
            throw new IllegalArgumentException("Resultado denegado invalido");
        }
    }

    public static EvaluarAutorizacionResponse autorizado(long usuarioId) {
        return new EvaluarAutorizacionResponse(true, usuarioId, "AUTORIZADO");
    }

    public static EvaluarAutorizacionResponse denegado() {
        return new EvaluarAutorizacionResponse(false, null, "ACCESO_DENEGADO");
    }
}
