package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto;

/** Los identificadores esperados protegen contra una seleccion obsoleta. */
public record Microsoft365RotacionRequest(String tenantId, String clientId, String nuevoClientSecret) {
    @Override
    public String toString() {
        return "Microsoft365RotacionRequest[contenido reservado]";
    }
}
