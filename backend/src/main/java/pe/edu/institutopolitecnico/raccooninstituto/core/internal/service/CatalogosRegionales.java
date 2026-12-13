package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.time.ZoneId;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Catalogos inmutables derivados del JDK, sin consultas externas. */
public final class CatalogosRegionales {
    private static final Locale ESPANOL = Locale.forLanguageTag("es");
    private static final List<String> FECHAS = List.of("dd/MM/yyyy", "MM/dd/yyyy", "yyyy-MM-dd");
    private static final List<Integer> HORAS = List.of(12, 24);
    private static final List<Opcion> PAISES = Arrays.stream(Locale.getISOCountries())
            .sorted().map(c -> new Opcion(c, new Locale.Builder().setRegion(c).build()
                    .getDisplayCountry(ESPANOL))).toList();
    private static final List<Opcion> LOCALES = Arrays.stream(Locale.getAvailableLocales())
            .filter(l -> !l.getLanguage().isEmpty() && !l.hasExtensions())
            .map(Locale::toLanguageTag)
            .filter(t -> t.length() <= 64 && t.matches("[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*"))
            .distinct().sorted()
            .map(t -> new Opcion(t, Locale.forLanguageTag(t).getDisplayName(ESPANOL))).toList();
    // El catalogo JDK incluye monedas historicas; no certifica curso legal vigente.
    // Excluir unidades sin digitos fraccionarios definidos (p. ej. XXX y metales).
    private static final List<Opcion> MONEDAS = Currency.getAvailableCurrencies().stream()
            .filter(c -> c.getDefaultFractionDigits() >= 0)
            .map(Currency::getCurrencyCode).sorted()
            .map(c -> new Opcion(c, Currency.getInstance(c).getDisplayName(ESPANOL))).toList();
    private static final List<String> ZONAS = ZoneId.getAvailableZoneIds().stream()
            .filter(z -> z.length() <= 128).sorted().toList();
    private static final Set<String> CODIGOS_PAISES = codigos(PAISES);
    private static final Set<String> CODIGOS_LOCALES = codigos(LOCALES);
    private static final Set<String> CODIGOS_MONEDAS = codigos(MONEDAS);
    private static final Set<String> CODIGOS_ZONAS = Set.copyOf(ZONAS);
    private static final Catalogos CATALOGOS = new Catalogos(PAISES, LOCALES, MONEDAS, ZONAS, FECHAS, HORAS);

    private CatalogosRegionales() { }

    public record Opcion(String codigo, String nombre) { }
    public record Catalogos(List<Opcion> paises, List<Opcion> locales, List<Opcion> monedas,
            List<String> zonasHorarias, List<String> formatosFecha, List<Integer> formatosHora) { }

    public static Catalogos consultar() { return CATALOGOS; }

    private static Set<String> codigos(List<Opcion> opciones) {
        return opciones.stream().map(Opcion::codigo).collect(Collectors.toUnmodifiableSet());
    }

    /** Validacion exacta: la API acepta los mismos codigos que publica. */
    public static void validar(String pais, String locale, String moneda, String zona,
            String fecha, Integer hora) {
        exigir(pais != null && CODIGOS_PAISES.contains(pais), "Pais no reconocido");
        exigir(locale != null && CODIGOS_LOCALES.contains(locale), "Locale no reconocido");
        exigir(moneda != null && CODIGOS_MONEDAS.contains(moneda), "Moneda no reconocida");
        exigir(zona != null && CODIGOS_ZONAS.contains(zona), "Zona horaria no reconocida");
        exigir(fecha != null && FECHAS.contains(fecha), "Formato de fecha no permitido");
        exigir(hora != null && HORAS.contains(hora), "Formato de hora no permitido");
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new IllegalArgumentException(mensaje);
    }
}
