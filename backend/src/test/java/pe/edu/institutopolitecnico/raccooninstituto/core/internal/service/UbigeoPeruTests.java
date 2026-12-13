package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;

class UbigeoPeruTests {
    private DatosSede datos(String pais, String dep, String prov, String sistema, String codigo, String tel) {
        return new DatosSede(null, "Sede", pais, dep, prov, "Lima", null, null,
                sistema, codigo, null, null, tel, null);
    }
    @Test void catalogoIncluyeSanIsidro() {
        assertTrue(UbigeoPeru.opciones().stream().anyMatch(o -> o.codigo().equals("150131") && o.nombre().equals("San Isidro")));
    }
    @Test void aceptaJerarquiaCorrecta() {
        assertDoesNotThrow(() -> UbigeoPeru.validar(datos("PE", "Lima", "Lima", "UBIGEO", "150131", null)));
    }
    @Test void rechazaProvinciaAjena() {
        assertThrows(IllegalArgumentException.class, () -> UbigeoPeru.validar(datos("PE", "Lima", "Piura", "UBIGEO", "150131", null)));
    }
    @Test void rechazaDepartamentoComoDistrito() {
        assertThrows(IllegalArgumentException.class, () -> UbigeoPeru.validar(datos("PE", "Lima", "Lima", "UBIGEO", "150000", null)));
    }
    @Test void rechazaUbigeoInventado() {
        assertThrows(IllegalArgumentException.class, () -> UbigeoPeru.validar(datos("PE", "Lima", "Lima", "UBIGEO", "999999", null)));
    }
    @Test void otroPaisNoRequiereCatalogoPeru() {
        assertDoesNotThrow(() -> UbigeoPeru.validar(datos("CO", null, null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> UbigeoPeru.validar(datos("CO", "Lima", "Lima", "UBIGEO", "150131", null)));
    }
    @Test void telefonoSoloDigitosYLongitud() {
        assertEquals("012345678", ValidacionSede.normalizar(datos("CO", null, null, null, null, "012345678")).telefono());
        for (String t : new String[]{"ABC123456", "12345", "1234567890123456", "123 456", "+51912345678"}) {
            assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("CO", null, null, null, null, t)));
        }
        assertNull(ValidacionSede.normalizar(datos("CO", null, null, null, null, null)).telefono());
    }
}
