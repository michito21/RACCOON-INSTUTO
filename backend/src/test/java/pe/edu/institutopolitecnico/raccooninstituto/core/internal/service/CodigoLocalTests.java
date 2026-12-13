package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CodigoLocalTests {
    @Test void sanIsidro() { assertEquals("LIM-SANISI", CodigoLocal.prefijo("Lima", "San Isidro")); }
    @Test void acentos() { assertEquals("CAN-JESUSM", CodigoLocal.prefijo("Canete".replace("n", "\u00f1"), "Jes\u00fas Mar\u00eda")); }
    @Test void primerCodigo() { assertEquals("LIM-SANISI-01", CodigoLocal.siguiente("LIM-SANISI", List.of())); }
    @Test void reservaHistorica() { assertEquals("LIM-SANISI-04", CodigoLocal.siguiente("LIM-SANISI", List.of("LIM-SANISI-01", "LIM-SANISI-03", "LIM-MIRAFL-99"))); }
    @Test void superaDosDigitos() { assertEquals("LIM-SANISI-100", CodigoLocal.siguiente("LIM-SANISI", List.of("LIM-SANISI-99"))); }
    @Test void noLatin() { assertEquals("LOC-ZONA", CodigoLocal.prefijo("\u6771\u4eac", "\u65b0\u5bbf")); }
    @Test void sinLetras() { assertThrows(IllegalArgumentException.class, () -> CodigoLocal.prefijo("Lima", "123")); }
}
