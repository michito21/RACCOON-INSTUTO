package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigInteger;
import java.util.Collection;

final class ReglasInfraestructura {
    private ReglasInfraestructura() { }

    static String nombre(String valor) {
        if (valor == null || valor.isBlank() || valor.strip().length() > 255)
            throw new IllegalArgumentException("Nombre requerido, maximo 255 caracteres");
        return valor.strip();
    }
    static String descripcion(String valor) {
        if (valor == null || valor.isBlank()) return null;
        if (valor.strip().length() > 500) throw new IllegalArgumentException("Descripcion demasiado larga");
        return valor.strip();
    }
    static int orden(Integer valor) {
        if (valor == null) throw new IllegalArgumentException("Orden requerido");
        return valor;
    }
    static String siguiente(String prefijo, Collection<String> existentes) {
        BigInteger max = BigInteger.ZERO;
        for (String codigo : existentes) {
            if (!codigo.startsWith(prefijo)) continue;
            String sufijo = codigo.substring(prefijo.length());
            if (sufijo.matches("[0-9]+")) max = max.max(new BigInteger(sufijo));
        }
        String n = max.add(BigInteger.ONE).toString();
        String codigo = prefijo + (n.length() < 2 ? "0" : "") + n;
        if (codigo.length() > 40) throw new IllegalStateException("Serie agotada");
        return codigo;
    }
}
