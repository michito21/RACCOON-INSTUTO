package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.time.OffsetDateTime;

public record SedeResponse(long idSede, long idInstitucion, DatosSede datos,
        boolean principal, boolean activo, OffsetDateTime fechaCreacion,
        OffsetDateTime fechaActualizacion, long creadoPor, long actualizadoPor) {
}
