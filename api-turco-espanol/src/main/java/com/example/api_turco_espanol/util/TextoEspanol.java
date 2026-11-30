package com.example.api_turco_espanol.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TextoEspanol {
    private static final Pattern ESPACIOS = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern TILDES = Pattern.compile("\\p{M}+");

    private TextoEspanol() {
    }

    public static String limpiarEspacios(String texto) {
        return ESPACIOS.matcher(texto).replaceAll(" ").trim();
    }

    public static String normalizar(String texto) {
        String minusculas = texto.toLowerCase(Locale.ROOT);
        String descompuesto = Normalizer.normalize(minusculas, Normalizer.Form.NFD);
        return limpiarEspacios(TILDES.matcher(descompuesto).replaceAll(""));
    }
}
