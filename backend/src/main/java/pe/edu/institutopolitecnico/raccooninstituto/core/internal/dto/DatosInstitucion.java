
package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DatosInstitucion(

        @NotBlank(message = "La razon social es obligatoria") @Size(max = 250) String razonSocial,

        @NotBlank(message = "El nombre comercial es obligatorio") @Size(max = 200) String nombreComercial,

        @Size(max = 80) String nombreAbreviado,

        @NotBlank(message = "El RUC es obligatorio") @Pattern(regexp = "[0-9]{11}", message = "El RUC debe contener 11 digitos") String ruc,

        @Size(max = 500) String direccion,

        @Size(max = 50) String telefono,

        @Email(message = "El correo institucional no es valido") @Size(max = 254) String correoInstitucional,

        @Size(max = 500) String sitioWeb

) {
}
