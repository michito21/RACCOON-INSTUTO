package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.DatosSede;

/** Catalogo territorial local, independiente de la base de datos y de Internet. */
public final class UbigeoPeru {
    public record Opcion(String codigo, String nombre) { }
    private static final Map<String, Opcion> INDICE = cargar();
    private static final List<Opcion> OPCIONES = INDICE.values().stream()
            .sorted(java.util.Comparator.comparing(Opcion::codigo)).toList();
    private UbigeoPeru() { }
    public static List<Opcion> opciones() { return OPCIONES; }

    private static Map<String, Opcion> cargar() {
        var datos = new LinkedHashMap<String, Opcion>();
        try (var lector = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                UbigeoPeru.class.getResourceAsStream("/catalogos/ubigeo-pe.tsv")), StandardCharsets.UTF_8))) {
            for (String linea; (linea = lector.readLine()) != null;) {
                if (linea.startsWith("#") || linea.isBlank()) continue;
                String[] partes = linea.split("\t", -1);
                if (partes.length != 2 || !partes[0].matches("[0-9]{6}") || partes[1].isBlank()
                        || datos.putIfAbsent(partes[0], new Opcion(partes[0], partes[1])) != null) {
                    throw new IllegalStateException("Catalogo territorial invalido");
                }
            }
        } catch (IOException e) { throw new IllegalStateException("No se pudo leer el catalogo territorial", e); }
        for (String codigo : datos.keySet()) {
            if (!datos.containsKey(codigo.substring(0, 2) + "0000")
                    || !datos.containsKey(codigo.substring(0, 4) + "00")) {
                throw new IllegalStateException("Jerarquia territorial incompleta");
            }
        }
        if (datos.isEmpty()) throw new IllegalStateException("Catalogo territorial vacio");
        return Map.copyOf(datos);
    }

    static void validar(DatosSede d) {
        if (!"PE".equals(d.pais())) {
            if ("UBIGEO".equalsIgnoreCase(d.sistemaCodigoUbicacion()))
                throw new IllegalArgumentException("UBIGEO solo corresponde a Peru");
            return;
        }
        String codigo = d.codigoUbicacion();
        if (!"UBIGEO".equals(d.sistemaCodigoUbicacion()) || codigo == null
                || !codigo.matches("[0-9]{6}") || codigo.endsWith("00") || !INDICE.containsKey(codigo)) {
            throw new IllegalArgumentException("Seleccione departamento, provincia y distrito de Peru");
        }
        if (!INDICE.get(codigo.substring(0, 2) + "0000").nombre().equals(d.divisionAdministrativa1())
                || !INDICE.get(codigo.substring(0, 4) + "00").nombre().equals(d.divisionAdministrativa2())) {
            throw new IllegalArgumentException("El distrito no corresponde al departamento y provincia");
        }
    }
}
