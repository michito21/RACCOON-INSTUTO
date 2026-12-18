package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.time.OffsetDateTime;

public record AmbienteResponse(long idAmbiente, long idNivel, long idTipoAmbiente,
        String codigo, String nombre, String descripcion, String estado,
        Integer aforoMaximo, Integer capacidadAcademica,
        OffsetDateTime fechaCreacion, OffsetDateTime fechaActualizacion,
        long creadoPor, long actualizadoPor) { }
