package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CodigoSedeTests {
    @Test void derivaPrefijo() {
        assertEquals("LIM", CodigoSede.prefijo(" Lima "));
        assertEquals("ICA", CodigoSede.prefijo("Ica"));
        assertEquals("ARE", CodigoSede.prefijo("Arequipa"));
        assertEquals("SAO", CodigoSede.prefijo("São Paulo"));
    }
    @Test void exigeLocalidad() {
        assertThrows(IllegalArgumentException.class, () -> CodigoSede.prefijo(null));
        assertThrows(IllegalArgumentException.class, () -> CodigoSede.prefijo("123"));
    }
    @Test void ciudadOpcionalUsaNombre() {
        assertEquals("VIR", CodigoSede.prefijoParaSede(null, "Virtual"));
        assertEquals("VIR", CodigoSede.prefijoParaSede("  ", "Virtual"));
        assertEquals("LIM", CodigoSede.prefijoParaSede("Lima", "Sede Central"));
        assertThrows(IllegalArgumentException.class, () -> CodigoSede.prefijoParaSede(null, "123"));
    }
    @Test void admiteOtrosAlfabetos() {
        assertEquals("LOC", CodigoSede.prefijo("東京"));
    }
    @Test void iniciaSerie() {
        assertEquals("LIM-01", CodigoSede.siguiente("LIM", List.of("PRUEBA-01", "ICA-01")));
    }
    @Test void noReutilizaHuecos() {
        assertEquals("LIM-04", CodigoSede.siguiente("LIM", List.of("LIM-01", "LIM-03", "LIM-ABC")));
    }
    @Test void superaDosDigitos() {
        assertEquals("LIM-100", CodigoSede.siguiente("LIM", List.of("LIM-99")));
    }
    @Test void limiteDeLongitud() {
        assertThrows(IllegalStateException.class, () -> CodigoSede.siguiente("LIM", List.of("LIM-" + "9".repeat(36))));
    }
}
