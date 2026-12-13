package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

/** El codigo y la sede son asignados por el servidor y no son editables. */
public record DatosLocal(
        @NotBlank @Size(max = 255) String nombre,
        @NotBlank @Pattern(regexp = "[A-Z]{2}") String pais,
        @Size(max = 150) String divisionAdministrativa1,
        @Size(max = 150) String divisionAdministrativa2,
        @NotBlank @Size(max = 150) String localidad,
        @NotBlank @Size(max = 150) String distrito,
        @NotBlank @Size(max = 500) String direccion,
        @Size(max = 500) String referencia,
        @Size(max = 20) String codigoPostal,
        @Size(max = 40) String sistemaCodigoUbicacion,
        @Size(max = 40) String codigoUbicacion,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud,
        @Pattern(regexp = "[0-9]{6,15}") String telefono,
        @Email @Pattern(regexp = "[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+") @Size(max = 255) String correo) { }
