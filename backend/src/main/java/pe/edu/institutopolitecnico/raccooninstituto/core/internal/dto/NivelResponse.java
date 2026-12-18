package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.time.OffsetDateTime;

public record NivelResponse(long idNivel, long idEdificio, String codigo, String nombre,
        String descripcion, int orden, boolean activo, OffsetDateTime fechaCreacion,
        OffsetDateTime fechaActualizacion, long creadoPor, long actualizadoPor, boolean esAutomatico) { }
