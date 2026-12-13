package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosRegionalizacion(
        @NotBlank @Pattern(regexp = "[A-Z]{2}") String pais,
        @NotBlank @Size(max = 64)
        @Pattern(regexp = "[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*") String locale,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String moneda,
        @NotBlank @Size(max = 128) String zonaHoraria,
        @NotBlank @Size(max = 10) String formatoFecha,
        @NotNull Integer formatoHora) {
}
