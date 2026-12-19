package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api;

import java.util.Optional;

/**
 * Contrato publico de autorizacion institucional.
 */
public interface AutorizacionInstitucional {

    boolean tieneMfaLocalIdentidad(
            IdentidadAutenticada identidad);

    boolean esAdministradorIdentidad(
            IdentidadAutenticada identidad);

    Optional<Long> obtenerAdministradorIdIdentidad(
            IdentidadAutenticada identidad);

}
