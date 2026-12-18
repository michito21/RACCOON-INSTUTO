package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosLocal;

class ValidacionLocalTests {
    private DatosLocal datos(String pais, String direccion, String telefono, String correo,
            String sistema, String ubicacion, BigDecimal latitud, BigDecimal longitud) {
        return new DatosLocal(" Local ", pais, null, null, "Lima", "San Isidro", direccion,
                null, null, sistema, ubicacion, latitud, longitud, telefono, correo);
    }
    @Test void normaliza() {
        var d = ValidacionLocal.normalizar(datos("PE", " Direccion ", "0123456", "a@b.pe", null, null, null, null));
        assertEquals("Local", d.nombre()); assertEquals("Direccion", d.direccion()); assertEquals("0123456", d.telefono());
    }
    @Test void paisInvalido() { assertThrows(IllegalArgumentException.class, () -> ValidacionLocal.normalizar(datos("ZZ", "A", null, null, null, null, null, null))); }
    @Test void direccionVacia() { assertThrows(IllegalArgumentException.class, () -> ValidacionLocal.normalizar(datos("PE", " ", null, null, null, null, null, null))); }
    @Test void telefonoInvalido() { assertThrows(IllegalArgumentException.class, () -> ValidacionLocal.normalizar(datos("PE", "A", "123abc", null, null, null, null, null))); }
    @Test void correoInvalido() { assertThrows(IllegalArgumentException.class, () -> ValidacionLocal.normalizar(datos("PE", "A", null, "a@b", null, null, null, null))); }
    @Test void ubicacionIncompleta() { assertThrows(IllegalArgumentException.class, () -> ValidacionLocal.normalizar(datos("PE", "A", null, null, "UBIGEO", null, null, null))); }
    @Test void coordenadasIncompletas() { assertThrows(IllegalArgumentException.class, () -> ValidacionLocal.normalizar(datos("PE", "A", null, null, null, null, BigDecimal.ZERO, null))); }
    @Test void coordenadasFueraRango() { assertThrows(IllegalArgumentException.class, () -> ValidacionLocal.normalizar(datos("PE", "A", null, null, null, null, new BigDecimal("91"), BigDecimal.ZERO))); }
    @Test void admiteCamposLibres() { assertEquals("001", ValidacionLocal.normalizar(datos("PE", "A", null, null, "OTRO", "001", null, null)).codigoUbicacion()); }
}
