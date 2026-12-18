package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.time.OffsetDateTime;

public record LocalResponse(long idLocal, long idSede, String codigo, DatosLocal datos,
        boolean activo, OffsetDateTime fechaCreacion, OffsetDateTime fechaActualizacion,
        long creadoPor, long actualizadoPor) { }
