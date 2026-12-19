package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.contratos.v1;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EvaluarAutorizacionRequest(
        @NotBlank @Size(max = 128) String permiso,
        @Size(max = 64) String tipoRecurso,
        @Size(max = 128) String recursoId,
        @Positive Long sedeId,
        @Positive Long localId) {
}
