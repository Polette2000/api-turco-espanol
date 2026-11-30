package com.example.api_turco_espanol.config;

import com.example.api_turco_espanol.model.CargaInicial;
import com.example.api_turco_espanol.model.Categoria;
import com.example.api_turco_espanol.model.Traduccion;
import com.example.api_turco_espanol.repository.TraduccionRepository;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class DataInitializer implements ApplicationRunner {
    private static final String VOCABULARIO_INICIAL = "vocabulario-inicial-v1";

    private final TraduccionRepository repositorio;
    private final EntityManager entityManager;

    public DataInitializer(TraduccionRepository repositorio, EntityManager entityManager) {
        this.repositorio = repositorio;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // La marca se guarda junto con las filas y sobrevive aunque se elimine todo el vocabulario.
        if (entityManager.find(CargaInicial.class, VOCABULARIO_INICIAL) != null) {
            return;
        }

        Set<String> palabrasExistentes = repositorio.findAllByOrderByIdAsc().stream()
            .map(Traduccion::getEspanolNormalizado)
            .collect(Collectors.toSet());
        List<Traduccion> nuevas = vocabularioInicial().stream()
            .filter(traduccion -> !palabrasExistentes.contains(traduccion.getEspanolNormalizado()))
            .toList();
        repositorio.saveAll(nuevas);
        entityManager.persist(new CargaInicial(VOCABULARIO_INICIAL));
    }

    private static List<Traduccion> vocabularioInicial() {
        return List.of(
            new Traduccion("gato", "kedi", Categoria.ANIMALES),
            new Traduccion("perro", "köpek", Categoria.ANIMALES),
            new Traduccion("pájaro", "kuş", Categoria.ANIMALES),
            new Traduccion("pez", "balık", Categoria.ANIMALES),

            new Traduccion("manzana", "elma", Categoria.FRUTAS),
            new Traduccion("plátano", "muz", Categoria.FRUTAS),
            new Traduccion("naranja", "portakal", Categoria.FRUTAS),
            new Traduccion("fresa", "çilek", Categoria.FRUTAS),

            new Traduccion("árbol", "ağaç", Categoria.NATURALEZA),
            new Traduccion("flor", "çiçek", Categoria.NATURALEZA),
            new Traduccion("sol", "güneş", Categoria.NATURALEZA),
            new Traduccion("lluvia", "yağmur", Categoria.NATURALEZA),

            new Traduccion("rojo", "kırmızı", Categoria.COLORES),
            new Traduccion("azul", "mavi", Categoria.COLORES),
            new Traduccion("amarillo", "sarı", Categoria.COLORES),
            new Traduccion("verde", "yeşil", Categoria.COLORES),

            new Traduccion("triángulo", "üçgen", Categoria.FORMAS),
            new Traduccion("cuadrado", "kare", Categoria.FORMAS),
            new Traduccion("círculo", "daire", Categoria.FORMAS),
            new Traduccion("estrella", "yıldız", Categoria.FORMAS),

            new Traduccion("uno", "bir", Categoria.NUMEROS),
            new Traduccion("dos", "iki", Categoria.NUMEROS),
            new Traduccion("tres", "üç", Categoria.NUMEROS),
            new Traduccion("cuatro", "dört", Categoria.NUMEROS),

            new Traduccion("hola", "merhaba", Categoria.SALUDOS),
            new Traduccion("adiós", "hoşça kal", Categoria.SALUDOS),
            new Traduccion("gracias", "teşekkürler", Categoria.SALUDOS),
            new Traduccion("por favor", "lütfen", Categoria.SALUDOS),

            new Traduccion("madre", "anne", Categoria.FAMILIA),
            new Traduccion("padre", "baba", Categoria.FAMILIA),
            new Traduccion("hermana", "kız kardeş", Categoria.FAMILIA),
            new Traduccion("hermano", "erkek kardeş", Categoria.FAMILIA),

            new Traduccion("feliz", "mutlu", Categoria.EMOCIONES),
            new Traduccion("triste", "üzgün", Categoria.EMOCIONES),
            new Traduccion("enojado", "kızgın", Categoria.EMOCIONES),
            new Traduccion("tranquilo", "sakin", Categoria.EMOCIONES),

            new Traduccion("agua", "su", Categoria.NATURALEZA)
        );
    }
}
