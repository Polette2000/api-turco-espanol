package com.example.api_turco_espanol;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.Normalizer;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** API de vocabulario español-turco utilizada por la aplicación Android. */
@RestController
@RequestMapping("/api")
public class TraduccionController {

    private static final Map<String, String> PALABRAS = crearDiccionario();

    private static Map<String, String> crearDiccionario() {
        Map<String, String> palabras = new LinkedHashMap<>();

        // Animales
        palabras.put("gato", "kedi");
        palabras.put("perro", "köpek");
        palabras.put("pajaro", "kuş");
        palabras.put("pez", "balık");

        // Frutas
        palabras.put("manzana", "elma");
        palabras.put("platano", "muz");
        palabras.put("naranja", "portakal");
        palabras.put("fresa", "çilek");

        // Naturaleza
        palabras.put("arbol", "ağaç");
        palabras.put("flor", "çiçek");
        palabras.put("sol", "güneş");
        palabras.put("lluvia", "yağmur");

        // Colores
        palabras.put("rojo", "kırmızı");
        palabras.put("azul", "mavi");
        palabras.put("amarillo", "sarı");
        palabras.put("verde", "yeşil");

        // Formas
        palabras.put("triangulo", "üçgen");
        palabras.put("cuadrado", "kare");
        palabras.put("circulo", "daire");
        palabras.put("estrella", "yıldız");

        // Números
        palabras.put("uno", "bir");
        palabras.put("dos", "iki");
        palabras.put("tres", "üç");
        palabras.put("cuatro", "dört");

        // Saludos
        palabras.put("hola", "merhaba");
        palabras.put("adios", "hoşça kal");
        palabras.put("gracias", "teşekkürler");
        palabras.put("por favor", "lütfen");

        // Familia
        palabras.put("madre", "anne");
        palabras.put("padre", "baba");
        palabras.put("hermana", "kız kardeş");
        palabras.put("hermano", "erkek kardeş");

        // Emociones
        palabras.put("feliz", "mutlu");
        palabras.put("triste", "üzgün");
        palabras.put("enojado", "kızgın");
        palabras.put("tranquilo", "sakin");

        // Palabra adicional que ya estaba disponible en la API original.
        palabras.put("agua", "su");
        return Collections.unmodifiableMap(palabras);
    }

    /** Mantiene la respuesta JSON esperada por Retrofit: palabra + traduccion. */
    @GetMapping("/traduccion")
    public Map<String, String> traducir(@RequestParam("palabra") String palabra) {
        String clave = normalizar(palabra);
        return Map.of(
            "palabra", palabra,
            "traduccion", PALABRAS.getOrDefault(clave, "No disponible")
        );
    }

    /** Endpoint opcional para visualizar el diccionario completo en el navegador. */
    @GetMapping("/traducciones")
    public Map<String, String> listarTraducciones() {
        return PALABRAS;
    }

    private static String normalizar(String palabra) {
        String minusculas = palabra.trim().toLowerCase(Locale.ROOT);
        return Normalizer.normalize(minusculas, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "");
    }
}
