package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Set;

final class ReglasAmbiente {
    private ReglasAmbiente() { }
    static void capacidades(Integer aforo, Integer capacidad) {
        if (aforo != null && aforo <= 0) throw new IllegalArgumentException("Aforo debe ser positivo");
        if (capacidad != null && capacidad < 0) throw new IllegalArgumentException("Capacidad no puede ser negativa");
        if (aforo != null && capacidad != null && capacidad > aforo)
            throw new IllegalArgumentException("Capacidad no puede superar el aforo");
    }
    static String estado(String valor) {
        if (valor == null || !Set.of("ACTIVO", "INACTIVO", "MANTENIMIENTO").contains(valor))
            throw new IllegalArgumentException("Estado de ambiente invalido");
        return valor;
    }
    static long tipo(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Tipo de ambiente requerido");
        return id;
    }
    static String siguiente(String tipo, Collection<String> existentes) {
        String prefijo = tipo + "-";
        BigInteger max = BigInteger.ZERO;
        for (String codigo : existentes) {
            if (!codigo.startsWith(prefijo)) continue;
            String sufijo = codigo.substring(prefijo.length());
            if (sufijo.matches("[0-9]+")) max = max.max(new BigInteger(sufijo));
        }
        String n = max.add(BigInteger.ONE).toString();
        String codigo = prefijo + "0".repeat(Math.max(0, 3 - n.length())) + n;
        if (codigo.length() > 40) throw new IllegalStateException("Serie de ambiente agotada");
        return codigo;
    }
}
