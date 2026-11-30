package com.example.api_turco_espanol.repository;

import com.example.api_turco_espanol.ApiTurcoEspanolApplication;
import com.example.api_turco_espanol.model.Categoria;
import com.example.api_turco_espanol.model.Traduccion;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Integración del repositorio con Hibernate y H2 en memoria. */
class TraduccionRepositoryTest {
    private static ConfigurableApplicationContext contexto;
    private static TraduccionRepository repositorio;

    @BeforeAll
    static void iniciarContexto() {
        contexto = new SpringApplicationBuilder(ApiTurcoEspanolApplication.class)
            .web(WebApplicationType.NONE)
            .run("--spring.datasource.url=jdbc:h2:mem:repositorio",
                "--spring.datasource.username=sa", "--spring.datasource.password=",
                "--spring.jpa.hibernate.ddl-auto=create-drop", "--spring.main.banner-mode=off",
                "--debug=false", "--logging.level.root=ERROR");
        repositorio = contexto.getBean(TraduccionRepository.class);
    }

    @AfterAll
    static void cerrarContexto() {
        if (contexto != null) {
            contexto.close();
        }
    }

    @Test
    void guardaYRecuperaUnRegistroConIdentificadorGenerado() {
        var registro = new Traduccion("relámpago", "şimşek", Categoria.NATURALEZA);

        var guardado = repositorio.saveAndFlush(registro);

        assertThat(guardado.getId()).isNotNull();
        assertThat(repositorio.findById(guardado.getId())).hasValueSatisfying(leido -> {
            assertThat(leido.getEspanol()).isEqualTo("relámpago");
            assertThat(leido.getEspanolNormalizado()).isEqualTo("relampago");
            assertThat(leido.getTurco()).isEqualTo("şimşek");
            assertThat(leido.getCategoria()).isEqualTo(Categoria.NATURALEZA);
        });
    }

    @Test
    void consultaUnaCategoriaOrdenadaPorIdentificador() {
        var encontrados = repositorio.findByCategoriaOrderByIdAsc(Categoria.FORMAS);

        assertThat(encontrados).extracting(Traduccion::getEspanol)
            .containsExactly("triángulo", "cuadrado", "círculo", "estrella");
    }

    @Test
    void baseDeDatosImpideDuplicarLaClaveNormalizada() {
        var duplicada = new Traduccion("  ÁRBOL ", "ağaç", Categoria.NATURALEZA);

        assertThatExceptionOfType(DataIntegrityViolationException.class)
            .isThrownBy(() -> repositorio.saveAndFlush(duplicada));
        assertThat(repositorio.findByEspanolNormalizado("arbol"))
            .hasValueSatisfying(original -> assertThat(original.getEspanol()).isEqualTo("árbol"));
    }

    @Test
    void baseDeDatosImpideGuardarTextoVacio() {
        var traduccionVacia = new Traduccion("rama", " ", Categoria.NATURALEZA);

        assertThatExceptionOfType(DataIntegrityViolationException.class)
            .isThrownBy(() -> repositorio.saveAndFlush(traduccionVacia));
        assertThat(repositorio.findByEspanolNormalizado("rama")).isEmpty();
    }
}
