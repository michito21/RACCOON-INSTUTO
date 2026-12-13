package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

/** Datos editables; la sede principal y su estado tienen operaciones separadas. */
public record DatosSede(
        @Pattern(regexp = "[A-Z0-9][A-Z0-9._-]{0,39}") String codigo,
        @NotBlank @Size(max = 255) String nombre,
        @NotBlank @Pattern(regexp = "[A-Z]{2}") String pais,
        @Size(max = 150) String divisionAdministrativa1,
        @Size(max = 150) String divisionAdministrativa2,
        @Size(max = 150) String localidad,
        @Size(max = 500) String direccion,
        @Size(max = 20) String codigoPostal,
        @Size(max = 40) String sistemaCodigoUbicacion,
        @Size(max = 40) String codigoUbicacion,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud,
        @Pattern(regexp = "[0-9]{6,15}") String telefono,
        @Email @Pattern(regexp = "[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+") @Size(max = 255) String correo) {
}
