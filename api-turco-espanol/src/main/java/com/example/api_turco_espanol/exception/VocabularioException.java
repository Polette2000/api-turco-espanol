package com.example.api_turco_espanol.exception;

public class VocabularioException extends RuntimeException {
    public enum Motivo {
        INVALIDO,
        NO_ENCONTRADO,
        DUPLICADO
    }

    private final Motivo motivo;

    public VocabularioException(Motivo motivo, String mensaje) {
        super(mensaje);
        this.motivo = motivo;
    }

    public Motivo getMotivo() {
        return motivo;
    }

    public static VocabularioException palabraDuplicada() {
        return new VocabularioException(Motivo.DUPLICADO, "Ya existe una traducción para esa palabra en español.");
    }
}
