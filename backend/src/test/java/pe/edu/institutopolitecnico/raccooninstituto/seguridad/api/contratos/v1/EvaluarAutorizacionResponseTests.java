package pe.edu.institutopolitecnico.raccooninstituto.seguridad.api.contratos.v1;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EvaluarAutorizacionResponseTests {
    @Test void autorizado() {
        var resultado = EvaluarAutorizacionResponse.autorizado(1L);
        assertTrue(resultado.permitido());
        assertEquals(1L, resultado.usuarioId());
        assertEquals("AUTORIZADO", resultado.codigo());
    }
    @Test void denegado() {
        var resultado = EvaluarAutorizacionResponse.denegado();
        assertFalse(resultado.permitido());
        assertNull(resultado.usuarioId());
        assertEquals("ACCESO_DENEGADO", resultado.codigo());
    }
    @Test void autorizadoSinUsuario() {
        assertThrows(IllegalArgumentException.class, () -> new EvaluarAutorizacionResponse(true, null, "AUTORIZADO"));
    }
    @Test void autorizadoConIdInvalido() {
        assertThrows(IllegalArgumentException.class, () -> EvaluarAutorizacionResponse.autorizado(0));
    }
    @Test void denegadoConUsuario() {
        assertThrows(IllegalArgumentException.class, () -> new EvaluarAutorizacionResponse(false, 1L, "ACCESO_DENEGADO"));
    }
    @Test void codigoInconsistente() {
        assertThrows(IllegalArgumentException.class, () -> new EvaluarAutorizacionResponse(true, 1L, "ACCESO_DENEGADO"));
    }
}
