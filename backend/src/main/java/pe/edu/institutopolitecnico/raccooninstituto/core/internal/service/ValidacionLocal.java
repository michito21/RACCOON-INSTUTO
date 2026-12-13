package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosLocal;

final class ValidacionLocal {
    private static final Set<String> PAISES = Set.of(Locale.getISOCountries());
    private ValidacionLocal() { }

    static DatosLocal normalizar(DatosLocal d) {
        exigir(d != null, "Datos requeridos");
        exigir(texto(d.nombre()) != null, "Nombre requerido");
        exigir(d.pais() != null && PAISES.contains(d.pais()), "Pais no reconocido");
        exigir(texto(d.localidad()) != null && texto(d.distrito()) != null, "Ciudad y distrito requeridos");
        CodigoLocal.prefijo(d.localidad(), d.distrito());
        exigir(texto(d.direccion()) != null, "Direccion requerida");
        String telefono = texto(d.telefono());
        String correo = texto(d.correo());
        exigir(telefono == null || telefono.matches("[0-9]{6,15}"), "Telefono: solo 6 a 15 digitos");
        exigir(correo == null || correo.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+"), "Correo invalido");
        String sistema = texto(d.sistemaCodigoUbicacion());
        String ubicacion = texto(d.codigoUbicacion());
        exigir((sistema == null) == (ubicacion == null), "Indique sistema y codigo de ubicacion juntos");
        exigir((d.latitud() == null) == (d.longitud() == null), "Indique ambas coordenadas");
        if (d.latitud() != null) {
            coordenada(d.latitud(), 90);
            coordenada(d.longitud(), 180);
        }
        return new DatosLocal(d.nombre().strip(), d.pais(), texto(d.divisionAdministrativa1()),
                texto(d.divisionAdministrativa2()), d.localidad().strip(), d.distrito().strip(),
                d.direccion().strip(), texto(d.referencia()), texto(d.codigoPostal()), sistema,
                ubicacion, d.latitud(), d.longitud(), telefono, correo);
    }

    private static void coordenada(BigDecimal valor, int limite) {
        exigir(valor.abs().compareTo(BigDecimal.valueOf(limite)) <= 0 && valor.scale() <= 6,
                "Coordenada fuera de rango o precision permitida");
    }
    private static String texto(String s) { return s == null || s.isBlank() ? null : s.strip(); }
    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new IllegalArgumentException(mensaje);
    }
}
