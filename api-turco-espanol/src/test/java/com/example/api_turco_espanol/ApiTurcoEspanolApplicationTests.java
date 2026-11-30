package com.example.api_turco_espanol;

import com.example.api_turco_espanol.dto.TraduccionRequest;
import com.example.api_turco_espanol.dto.TraduccionResponse;
import com.example.api_turco_espanol.repository.TraduccionRepository;
import com.example.api_turco_espanol.service.TraduccionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Path;
import java.util.Map;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

/** Integración de la aplicación con dos arranques sobre el mismo archivo de H2. */
class ApiTurcoEspanolApplicationTests {
    private static final Map<String, String> DICCIONARIO_ORIGINAL = Map.ofEntries(
        entry("gato", "kedi"), entry("perro", "köpek"), entry("pajaro", "kuş"), entry("pez", "balık"),
        entry("manzana", "elma"), entry("platano", "muz"), entry("naranja", "portakal"), entry("fresa", "çilek"),
        entry("arbol", "ağaç"), entry("flor", "çiçek"), entry("sol", "güneş"), entry("lluvia", "yağmur"),
        entry("rojo", "kırmızı"), entry("azul", "mavi"), entry("amarillo", "sarı"), entry("verde", "yeşil"),
        entry("triangulo", "üçgen"), entry("cuadrado", "kare"), entry("circulo", "daire"), entry("estrella", "yıldız"),
        entry("uno", "bir"), entry("dos", "iki"), entry("tres", "üç"), entry("cuatro", "dört"),
        entry("hola", "merhaba"), entry("adios", "hoşça kal"), entry("gracias", "teşekkürler"), entry("por favor", "lütfen"),
        entry("madre", "anne"), entry("padre", "baba"), entry("hermana", "kız kardeş"), entry("hermano", "erkek kardeş"),
        entry("feliz", "mutlu"), entry("triste", "üzgün"), entry("enojado", "kızgın"), entry("tranquilo", "sakin"),
        entry("agua", "su")
    );

    @Test
    void cargaLas37TraduccionesYConservaAltasCambiosYBajasTrasReiniciar(@TempDir Path directorio) {
        String ruta = directorio.resolve("diccionario").toAbsolutePath().toString().replace('\\', '/');
        String url = "jdbc:h2:file:" + ruta + ";DB_CLOSE_ON_EXIT=FALSE";
        long idGato;
        long idLuna;
        try (var contexto = iniciarAplicacion(url)) {
            var servicio = contexto.getBean(TraduccionService.class);
            var repositorio = contexto.getBean(TraduccionRepository.class);
            assertThat(servicio.listarDiccionario()).containsExactlyInAnyOrderEntriesOf(DICCIONARIO_ORIGINAL);
            idGato = repositorio.findByEspanolNormalizado("gato").orElseThrow().getId();
            long idPerro = repositorio.findByEspanolNormalizado("perro").orElseThrow().getId();

            servicio.actualizar(idGato, new TraduccionRequest("gato doméstico", "ev kedisi", "Animales"));
            servicio.eliminar(idPerro);
            idLuna = servicio.crear(new TraduccionRequest("luna", "ay", "Naturaleza")).id();
        }

        assertThat(directorio.resolve("diccionario.mv.db")).exists();
        try (var contexto = iniciarAplicacion(url)) {
            var servicio = contexto.getBean(TraduccionService.class);

            assertThat(servicio.buscar(idGato))
                .isEqualTo(new TraduccionResponse(idGato, "gato doméstico", "ev kedisi", "Animales"));
            assertThat(servicio.buscar(idLuna)).isEqualTo(new TraduccionResponse(idLuna, "luna", "ay", "Naturaleza"));
            assertThat(servicio.listarDiccionario()).hasSize(37)
                .containsEntry("gato domestico", "ev kedisi")
                .containsEntry("luna", "ay")
                .doesNotContainKeys("gato", "perro");
        }
    }

    private static ConfigurableApplicationContext iniciarAplicacion(String url) {
        return new SpringApplicationBuilder(ApiTurcoEspanolApplication.class)
            .web(WebApplicationType.NONE)
            .run("--spring.datasource.url=" + url, "--spring.datasource.username=sa",
                "--spring.datasource.password=", "--spring.main.banner-mode=off", "--debug=false",
                "--logging.level.root=ERROR");
    }
}
