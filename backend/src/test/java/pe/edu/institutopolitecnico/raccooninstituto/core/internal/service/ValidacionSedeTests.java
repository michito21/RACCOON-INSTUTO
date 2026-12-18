package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;

class ValidacionSedeTests {
    private DatosSede datos(String codigo, String pais, String sistema, String ubicacion,
            String lat, String lon) {
        return new DatosSede(codigo, "  Sede de prueba  ", pais, null, null, " ", null, null,
                sistema, ubicacion, lat == null ? null : new BigDecimal(lat),
                lon == null ? null : new BigDecimal(lon), null, null);
    }

    @Test void normalizaTextosYConservaCodigoTerritorial() {
        var d = ValidacionSede.normalizar(datos("SED-01", "PE", " UBIGEO ", " 010101 ", null, null));
        assertEquals("Sede de prueba", d.nombre());
        assertEquals("UBIGEO", d.sistemaCodigoUbicacion());
        assertEquals("010101", d.codigoUbicacion());
        assertNull(d.localidad());
    }
    @Test void aceptaSinDatosOpcionales() {
        assertNull(ValidacionSede.normalizar(datos("A", "CO", null, null, null, null)).latitud());
    }
    @Test void sedePeruSinUbigeoNiLocalidad() {
        var d = ValidacionSede.normalizarOrganizativa(datos(null, "PE", null, null, null, null));
        assertNull(d.localidad());
        assertNull(d.codigoUbicacion());
    }
    @Test void sedeOrganizativaRechazaDatosFisicos() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizarOrganizativa(datos(null, "PE", "UBIGEO", "150131", null, null)));
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizarOrganizativa(datos(null, "PE", null, null, "-12", "-77")));
    }
    @Test void rechazaPaisNoReconocido() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("A", "ZZ", null, null, null, null)));
    }
    @Test void rechazaCodigoNoCanonico() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("a", "PE", null, null, null, null)));
    }
    @Test void rechazaUbicacionIncompleta() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("A", "PE", "UBIGEO", null, null, null)));
    }
    @Test void rechazaCoordenadasIncompletas() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("A", "PE", null, null, "-12", null)));
    }
    @Test void rechazaCoordenadasFueraDeRango() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("A", "PE", null, null, "91", "0")));
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("A", "PE", null, null, "0", "181")));
    }
    @Test void rechazaPrecisionExcesiva() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionSede.normalizar(datos("A", "PE", null, null, "0.1234567", "0")));
    }
    @Test void aceptaLimitesGeograficos() {
        assertEquals(new BigDecimal("-90"), ValidacionSede.normalizar(datos("A", "PE", null, null, "-90", "180")).latitud());
    }
}
