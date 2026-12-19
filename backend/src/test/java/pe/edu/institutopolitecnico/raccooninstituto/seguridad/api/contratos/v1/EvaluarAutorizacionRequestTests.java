package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.contratos.v1;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EvaluarAutorizacionRequestTests {
    private boolean valido(EvaluarAutorizacionRequest solicitud) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(solicitud).isEmpty();
        }
    }

    @Test void permisoValido() {
        assertTrue(valido(new EvaluarAutorizacionRequest("CORE.INSTITUCION.ACTUALIZAR", "INSTITUCION", "1", null, null)));
    }
    @Test void permisoVacio() {
        assertFalse(valido(new EvaluarAutorizacionRequest(" ", null, null, null, null)));
    }
    @Test void permisoNulo() {
        assertFalse(valido(new EvaluarAutorizacionRequest(null, null, null, null, null)));
    }
    @Test void permisoDemasiadoLargo() {
        assertFalse(valido(new EvaluarAutorizacionRequest("A".repeat(129), null, null, null, null)));
    }
    @Test void alcanceInvalido() {
        assertFalse(valido(new EvaluarAutorizacionRequest("CORE.LEER", null, null, 0L, -1L)));
    }
}
