package pe.edu.institutopolitecnico.raccooninstituto.seguridad.internal.dto;

import java.util.List;

/** Solo estados y mensajes locales; nunca incluye cuerpos remotos ni credenciales. */
public record Microsoft365DiagnosticoResponse(String fecha, List<Comprobacion> comprobaciones) {
    public record Comprobacion(String codigo, String etiqueta, String estado, String detalle) {}
}
