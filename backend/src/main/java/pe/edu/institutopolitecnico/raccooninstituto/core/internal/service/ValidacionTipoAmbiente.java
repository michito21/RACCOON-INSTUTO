package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.util.Locale;

final class ValidacionTipoAmbiente {
    private ValidacionTipoAmbiente() { }

    static String codigo(String valor) {
        if (valor == null || !valor.strip().matches("[A-Za-z][A-Za-z0-9]{0,9}")) {
            throw new IllegalArgumentException("Codigo: 1 a 10 caracteres alfanumericos, inicia con letra");
        }
        return valor.strip().toUpperCase(Locale.ROOT);
    }

    static String nombre(String valor) {
        if (valor == null || valor.isBlank() || valor.strip().length() > 150) {
            throw new IllegalArgumentException("Nombre obligatorio, maximo 150 caracteres");
        }
        return valor.strip();
    }

    static String descripcion(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String limpia = valor.strip();
        if (limpia.length() > 500) throw new IllegalArgumentException("Descripcion: maximo 500 caracteres");
        return limpia;
    }
}
