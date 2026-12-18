package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ValidacionTipoAmbienteTests {
    @Test void codigoMayusculas() { assertEquals("LAB2", ValidacionTipoAmbiente.codigo("lab2")); }
    @Test void codigoInvalido() {
        for (String c : new String[]{"", "2LAB", "LAB-2", "A B", "ABCDEFGHIJK", null})
            assertThrows(IllegalArgumentException.class, () -> ValidacionTipoAmbiente.codigo(c));
    }
    @Test void nombreNormalizado() { assertEquals("Aula", ValidacionTipoAmbiente.nombre(" Aula ")); }
    @Test void nombreVacio() { assertThrows(IllegalArgumentException.class, () -> ValidacionTipoAmbiente.nombre("  ")); }
    @Test void nombreLargo() { assertThrows(IllegalArgumentException.class, () -> ValidacionTipoAmbiente.nombre("x".repeat(151))); }
    @Test void descripcionOpcional() { assertNull(ValidacionTipoAmbiente.descripcion("  ")); assertNull(ValidacionTipoAmbiente.descripcion(null)); }
    @Test void descripcionNormalizada() { assertEquals("Texto", ValidacionTipoAmbiente.descripcion(" Texto ")); }
    @Test void descripcionLarga() { assertThrows(IllegalArgumentException.class, () -> ValidacionTipoAmbiente.descripcion("x".repeat(501))); }
}
