package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReglasInfraestructuraTests {
    @Test void primerEdificio() { assertEquals("EDI-01", ReglasInfraestructura.siguiente("EDI-", List.of())); }
    @Test void reservaHistoricos() { assertEquals("EDI-04", ReglasInfraestructura.siguiente("EDI-", List.of("EDI-01", "EDI-03"))); }
    @Test void niveles() { assertEquals("N100", ReglasInfraestructura.siguiente("N", List.of("N99", "N-A"))); }
    @Test void serieAgotada() { assertThrows(IllegalStateException.class, () -> ReglasInfraestructura.siguiente("N", List.of("N" + "9".repeat(39)))); }
    @Test void nombreNormalizado() { assertEquals("Piso 1", ReglasInfraestructura.nombre(" Piso 1 ")); }
    @Test void nombreInvalido() { assertThrows(IllegalArgumentException.class, () -> ReglasInfraestructura.nombre(" ")); }
    @Test void nombreLargo() { assertThrows(IllegalArgumentException.class, () -> ReglasInfraestructura.nombre("x".repeat(256))); }
    @Test void descripcionOpcional() { assertNull(ReglasInfraestructura.descripcion(" ")); }
    @Test void descripcionLarga() { assertThrows(IllegalArgumentException.class, () -> ReglasInfraestructura.descripcion("x".repeat(501))); }
    @Test void ordenNegativo() { assertEquals(-1, ReglasInfraestructura.orden(-1)); }
    @Test void ordenNulo() { assertThrows(IllegalArgumentException.class, () -> ReglasInfraestructura.orden(null)); }
}
