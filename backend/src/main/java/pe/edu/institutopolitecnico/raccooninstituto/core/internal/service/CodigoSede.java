package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigInteger;
import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;

/** Identificadores internos, no codigos geograficos oficiales. */
final class CodigoSede {
    private CodigoSede() { }

    static String prefijo(String localidad) {
        if (localidad == null || localidad.isBlank() ||
                localidad.codePoints().noneMatch(Character::isLetter)) {
            throw new IllegalArgumentException("Indique un nombre o ciudad de referencia con letras");
        }
        String letras = Normalizer.normalize(localidad, Normalizer.Form.NFKD)
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        return letras.isEmpty() ? "LOC" : letras.substring(0, Math.min(3, letras.length()));
    }

    static String prefijoParaSede(String localidad, String nombre) {
        return prefijo(localidad == null || localidad.isBlank() ? nombre : localidad);
    }

    static String siguiente(String prefijo, Collection<String> existentes) {
        String inicio = prefijo + "-";
        BigInteger maximo = BigInteger.ZERO;
        for (String codigo : existentes) {
            if (!codigo.startsWith(inicio)) continue;
            String sufijo = codigo.substring(inicio.length());
            if (sufijo.matches("[0-9]+")) maximo = maximo.max(new BigInteger(sufijo));
        }
        String numero = maximo.add(BigInteger.ONE).toString();
        String resultado = inicio + (numero.length() == 1 ? "0" : "") + numero;
        if (resultado.length() > 40) throw new IllegalStateException("Serie de sede agotada");
        return resultado;
    }
}
