package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosApariencia(
        @Size(max = 150) String nombrePlataforma,
        @Size(max = 150) String tituloNavegador,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colorPrincipal,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colorSecundario,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colorMenuLateral
) {}
