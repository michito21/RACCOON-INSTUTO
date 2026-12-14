package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

/** Ambiente con su contexto de ubicacion y clasificacion, sin duplicar el DTO existente. */
public record AmbienteLocalResponse(AmbienteResponse ambiente, long idEdificio,
        String nombreEdificio, String nombreNivel, boolean esAutomatico, String nombreTipo) { }
