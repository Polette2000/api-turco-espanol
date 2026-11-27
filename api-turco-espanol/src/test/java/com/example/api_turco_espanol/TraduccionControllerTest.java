package com.example.api_turco_espanol;

import org.junit.jupiter.api.Test;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TraduccionControllerTest {
    private final TraduccionController api = new TraduccionController();

    @Test
    void traduceLas36PalabrasDeAndroid() {
        Map<String, String> vocabulario = Map.ofEntries(
            Map.entry("Gato", "kedi"),
            Map.entry("Perro", "köpek"),
            Map.entry("Pájaro", "kuş"),
            Map.entry("Pez", "balık"),
            Map.entry("Manzana", "elma"),
            Map.entry("Plátano", "muz"),
            Map.entry("Naranja", "portakal"),
            Map.entry("Fresa", "çilek"),
            Map.entry("Árbol", "ağaç"),
            Map.entry("Flor", "çiçek"),
            Map.entry("Sol", "güneş"),
            Map.entry("Lluvia", "yağmur"),
            Map.entry("Rojo", "kırmızı"),
            Map.entry("Azul", "mavi"),
            Map.entry("Amarillo", "sarı"),
            Map.entry("Verde", "yeşil"),
            Map.entry("Triángulo", "üçgen"),
            Map.entry("Cuadrado", "kare"),
            Map.entry("Círculo", "daire"),
            Map.entry("Estrella", "yıldız"),
            Map.entry("Uno", "bir"),
            Map.entry("Dos", "iki"),
            Map.entry("Tres", "üç"),
            Map.entry("Cuatro", "dört"),
            Map.entry("Hola", "merhaba"),
            Map.entry("Adiós", "hoşça kal"),
            Map.entry("Gracias", "teşekkürler"),
            Map.entry("Por favor", "lütfen"),
            Map.entry("Madre", "anne"),
            Map.entry("Padre", "baba"),
            Map.entry("Hermana", "kız kardeş"),
            Map.entry("Hermano", "erkek kardeş"),
            Map.entry("Feliz", "mutlu"),
            Map.entry("Triste", "üzgün"),
            Map.entry("Enojado", "kızgın"),
            Map.entry("Tranquilo", "sakin")
        );

        assertEquals(36, vocabulario.size());
        vocabulario.forEach((espanol, turco) ->
            assertEquals(turco, api.traducir(espanol).get("traduccion"), espanol)
        );
    }

    @Test
    void admiteMayusculasEspaciosYPalabrasSinTilde() {
        assertEquals("elma", api.traducir("  MANZANA  ").get("traduccion"));
        assertEquals("muz", api.traducir("PLATANO").get("traduccion"));
        assertEquals("ağaç", api.traducir("arbol").get("traduccion"));
        assertEquals("hoşça kal", api.traducir("Adios").get("traduccion"));
    }

    @Test
    void desconocidaDevuelveNoDisponibleYConservaLaPalabra() {
        Map<String, String> respuesta = api.traducir("Inexistente");
        assertEquals("Inexistente", respuesta.get("palabra"));
        assertEquals("No disponible", respuesta.get("traduccion"));
    }

    @Test
    void conservaPalabraOriginalAgua() {
        assertEquals("su", api.traducir("agua").get("traduccion"));
    }

    @Test
    void listaDiccionarioCompletoSinPermitirCambios() {
        Map<String, String> todas = api.listarTraducciones();
        assertEquals(37, todas.size());
        assertTrue(todas.containsKey("manzana"));
    }
}
