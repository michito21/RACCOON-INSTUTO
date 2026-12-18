package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigInteger;
import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;

final class CodigoLocal {
    private CodigoLocal() { }

    static String prefijo(String ciudad, String distrito) {
        return abreviar(ciudad, 3, "LOC") + "-" + abreviar(distrito, 6, "ZONA");
    }

    private static String abreviar(String texto, int max, String alternativa) {
        if (texto == null || texto.codePoints().noneMatch(Character::isLetter)) {
            throw new IllegalArgumentException("Ciudad y distrito deben contener letras");
        }
        String letras = Normalizer.normalize(texto, Normalizer.Form.NFKD)
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        return letras.isEmpty() ? alternativa : letras.substring(0, Math.min(max, letras.length()));
    }

    static String siguiente(String prefijo, Collection<String> existentes) {
        String inicio = prefijo + "-";
        BigInteger maximo = BigInteger.ZERO;
        for (String codigo : existentes) {
            if (!codigo.startsWith(inicio)) continue;
            String numero = codigo.substring(inicio.length());
            if (numero.matches("[0-9]+")) maximo = maximo.max(new BigInteger(numero));
        }
        String numero = maximo.add(BigInteger.ONE).toString();
        String resultado = inicio + (numero.length() == 1 ? "0" : "") + numero;
        if (resultado.length() > 40) throw new IllegalStateException("Serie de local agotada");
        return resultado;
    }
}
