package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CatalogosRegionalesTests {
    @Test void catalogosContienenOpcionesEsperadas() {
        var c = CatalogosRegionales.consultar();
        assertTrue(c.paises().stream().anyMatch(p -> p.codigo().equals("PE")));
        assertTrue(c.locales().stream().anyMatch(p -> p.codigo().equals("es-PE")));
        assertTrue(c.monedas().stream().anyMatch(p -> p.codigo().equals("PEN")));
        assertTrue(c.zonasHorarias().contains("America/Lima"));
        assertTrue(c.formatosHora().contains(24));
    }

    @Test void aceptaConfiguracionesDeDiferentesPaises() {
        assertDoesNotThrow(() -> CatalogosRegionales.validar("PE", "es-PE", "PEN", "America/Lima", "dd/MM/yyyy", 24));
        assertDoesNotThrow(() -> CatalogosRegionales.validar("US", "en-US", "USD", "America/New_York", "MM/dd/yyyy", 12));
    }

    @Test void rechazaPaisDesconocido() {
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar("ZZ", "es-PE", "PEN", "America/Lima", "dd/MM/yyyy", 24));
    }

    @Test void rechazaLocaleDesconocido() {
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar("PE", "zz-ZZ", "PEN", "America/Lima", "dd/MM/yyyy", 24));
    }

    @Test void rechazaMonedaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar("PE", "es-PE", "XXX", "America/Lima", "dd/MM/yyyy", 24));
    }

    @Test void rechazaZonaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar("PE", "es-PE", "PEN", "America/Inexistente", "dd/MM/yyyy", 24));
    }

    @Test void rechazaFormatosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar("PE", "es-PE", "PEN", "America/Lima", "yyyy", 24));
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar("PE", "es-PE", "PEN", "America/Lima", "dd/MM/yyyy", 13));
    }

    @Test void rechazaNulos() {
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar(null, "es-PE", "PEN", "America/Lima", "dd/MM/yyyy", 24));
        assertThrows(IllegalArgumentException.class, () -> CatalogosRegionales.validar("PE", "es-PE", "PEN", "America/Lima", "dd/MM/yyyy", null));
    }
}
