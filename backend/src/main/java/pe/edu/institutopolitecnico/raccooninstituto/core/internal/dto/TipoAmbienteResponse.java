package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.time.OffsetDateTime;

public record TipoAmbienteResponse(long idTipoAmbiente, String codigo, String nombre,
        String descripcion, boolean activo, OffsetDateTime fechaCreacion,
        OffsetDateTime fechaActualizacion, long creadoPor, long actualizadoPor) { }
