package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;

final class ValidacionSede {
    private static final Set<String> PAISES = Set.of(Locale.getISOCountries());
    private ValidacionSede() { }

    static DatosSede normalizar(DatosSede d) {
        exigir(d != null, "Datos requeridos");
        exigir(d.codigo() == null || d.codigo().matches("[A-Z0-9][A-Z0-9._-]{0,39}"), "Codigo invalido");
        exigir(texto(d.nombre()) != null, "Nombre requerido");
        exigir(d.pais() != null && PAISES.contains(d.pais()), "Pais no reconocido");
        exigir(d.telefono() == null || d.telefono().matches("[0-9]{6,15}"),
                "Telefono: solo 6 a 15 digitos");
        String sistema = texto(d.sistemaCodigoUbicacion());
        String ubicacion = texto(d.codigoUbicacion());
        exigir((sistema == null) == (ubicacion == null), "Indique sistema y codigo de ubicacion juntos");
        exigir((d.latitud() == null) == (d.longitud() == null), "Indique ambas coordenadas");
        if (d.latitud() != null) {
            coordenada(d.latitud(), 90);
            coordenada(d.longitud(), 180);
        }
        return new DatosSede(d.codigo(), d.nombre().strip(), d.pais(),
                texto(d.divisionAdministrativa1()), texto(d.divisionAdministrativa2()),
                texto(d.localidad()), texto(d.direccion()), texto(d.codigoPostal()), sistema,
                ubicacion, d.latitud(), d.longitud(), texto(d.telefono()), texto(d.correo()));
    }

    static DatosSede normalizarOrganizativa(DatosSede datos) {
        DatosSede d = normalizar(datos);
        exigir(d.divisionAdministrativa1() == null && d.divisionAdministrativa2() == null
                && d.direccion() == null && d.codigoPostal() == null
                && d.sistemaCodigoUbicacion() == null && d.codigoUbicacion() == null
                && d.latitud() == null && d.longitud() == null
                && d.telefono() == null && d.correo() == null,
                "Los datos fisicos y de contacto se administraran en Locales");
        return d;
    }

    private static void coordenada(BigDecimal valor, int limite) {
        exigir(valor.abs().compareTo(BigDecimal.valueOf(limite)) <= 0 && valor.scale() <= 6,
                "Coordenada fuera de rango o precision permitida");
    }

    private static String texto(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new IllegalArgumentException(mensaje);
    }
}
