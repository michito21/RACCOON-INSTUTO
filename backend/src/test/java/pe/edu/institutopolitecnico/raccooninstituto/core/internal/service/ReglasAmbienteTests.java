package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReglasAmbienteTests {
    @Test void primerCodigo() { assertEquals("QLAB-001", ReglasAmbiente.siguiente("QLAB", List.of())); }
    @Test void reservaHistoricos() { assertEquals("QLAB-004", ReglasAmbiente.siguiente("QLAB", List.of("QLAB-001", "QLAB-003", "AUL-999"))); }
    @Test void serieLarga() { assertEquals("QLAB-1000", ReglasAmbiente.siguiente("QLAB", List.of("QLAB-999"))); }
    @Test void serieAgotada() { assertThrows(IllegalStateException.class, () -> ReglasAmbiente.siguiente("A", List.of("A-" + "9".repeat(38)))); }
    @Test void capacidadesOpcionales() { assertDoesNotThrow(() -> ReglasAmbiente.capacidades(null, null)); }
    @Test void capacidadCero() { assertDoesNotThrow(() -> ReglasAmbiente.capacidades(1, 0)); }
    @Test void capacidadIgualAforo() { assertDoesNotThrow(() -> ReglasAmbiente.capacidades(30, 30)); }
    @Test void aforoInvalido() { assertThrows(IllegalArgumentException.class, () -> ReglasAmbiente.capacidades(0, null)); }
    @Test void capacidadNegativa() { assertThrows(IllegalArgumentException.class, () -> ReglasAmbiente.capacidades(null, -1)); }
    @Test void capacidadExcesiva() { assertThrows(IllegalArgumentException.class, () -> ReglasAmbiente.capacidades(20, 21)); }
    @Test void mantenimiento() { assertEquals("MANTENIMIENTO", ReglasAmbiente.estado("MANTENIMIENTO")); }
    @Test void estadoInvalido() { assertThrows(IllegalArgumentException.class, () -> ReglasAmbiente.estado("OTRO")); }
    @Test void tipoInvalido() { assertThrows(IllegalArgumentException.class, () -> ReglasAmbiente.tipo(0L)); }
}
