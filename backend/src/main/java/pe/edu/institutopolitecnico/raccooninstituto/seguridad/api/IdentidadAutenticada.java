package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api;

import java.util.Set;

/**
 * Identidad obtenida de un contexto de autenticacion validado.
 * No debe construirse directamente desde datos de una solicitud HTTP.
 */
public record IdentidadAutenticada(
        String emisor,
        String sujeto,
        boolean proveedorExterno,
        Set<String> metodosAutenticacion) {

    public IdentidadAutenticada {
        metodosAutenticacion = metodosAutenticacion == null
                ? Set.of()
                : Set.copyOf(metodosAutenticacion);
    }
}
