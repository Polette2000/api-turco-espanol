package com.example.api_turco_espanol.model;

public enum Categoria {
    ANIMALES("Animales"),
    FRUTAS("Frutas"),
    NATURALEZA("Naturaleza"),
    COLORES("Colores"),
    FORMAS("Formas"),
    NUMEROS("Números"),
    SALUDOS("Saludos"),
    FAMILIA("Familia"),
    EMOCIONES("Emociones");

    private final String nombre;

    Categoria(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }
}
