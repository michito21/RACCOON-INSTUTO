package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.time.OffsetDateTime;

public record RecursoVisualMetadata(
        TipoRecursoVisual tipo,
        String tipoMime,
        int tamanoBytes,
        int ancho,
        int alto,
        OffsetDateTime fechaActualizacion) {
}
