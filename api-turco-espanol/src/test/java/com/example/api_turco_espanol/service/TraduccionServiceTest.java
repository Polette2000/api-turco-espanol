package com.example.api_turco_espanol.service;

import com.example.api_turco_espanol.dto.TraduccionConsultaResponse;
import com.example.api_turco_espanol.dto.TraduccionRequest;
import com.example.api_turco_espanol.dto.TraduccionResponse;
import com.example.api_turco_espanol.exception.VocabularioException;
import com.example.api_turco_espanol.model.Categoria;
import com.example.api_turco_espanol.model.Traduccion;
import com.example.api_turco_espanol.repository.TraduccionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.example.api_turco_espanol.exception.VocabularioException.Motivo.DUPLICADO;
import static com.example.api_turco_espanol.exception.VocabularioException.Motivo.INVALIDO;
import static com.example.api_turco_espanol.exception.VocabularioException.Motivo.NO_ENCONTRADO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de las reglas del vocabulario. */
@ExtendWith(MockitoExtension.class)
class TraduccionServiceTest {
    @Mock
    private TraduccionRepository repositorio;

    @InjectMocks
    private TraduccionService servicio;

    @Test
    void encuentraUnaTraduccionExistente() {
        when(repositorio.findByEspanolNormalizado("gato"))
            .thenReturn(Optional.of(new Traduccion("gato", "kedi", Categoria.ANIMALES)));

        var resultado = servicio.traducir("gato");

        assertThat(resultado).isEqualTo(new TraduccionConsultaResponse("gato", "kedi"));
    }

    @Test
    void devuelveNoDisponibleSiLaPalabraNoExiste() {
        when(repositorio.findByEspanolNormalizado("computadora")).thenReturn(Optional.empty());

        var resultado = servicio.traducir("computadora");

        assertThat(resultado).isEqualTo(new TraduccionConsultaResponse("computadora", "No disponible"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"árbol", "ÁRBOL", "arbol", "  ÁrBoL  ", "\u00a0A\u0301RBOL\t"})
    void encuentraLaMismaPalabraConMayusculasTildesYEspacios(String palabra) {
        when(repositorio.findByEspanolNormalizado("arbol"))
            .thenReturn(Optional.of(new Traduccion("árbol", "ağaç", Categoria.NATURALEZA)));

        var resultado = servicio.traducir(palabra);

        assertThat(resultado).isEqualTo(new TraduccionConsultaResponse(palabra, "ağaç"));
    }

    @Test
    void reduceEspaciosInternosEnUnaExpresion() {
        when(repositorio.findByEspanolNormalizado("por favor"))
            .thenReturn(Optional.of(new Traduccion("por favor", "lütfen", Categoria.SALUDOS)));

        var resultado = servicio.traducir("  POR   FAVOR  ");

        assertThat(resultado.traduccion()).isEqualTo("lütfen");
    }

    @Test
    void registraUnaTraduccionConTildesYCaracteresTurcos() {
        var solicitud = new TraduccionRequest("  relámpago  ", " şimşek ", " naturaleza ");
        when(repositorio.saveAndFlush(any(Traduccion.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        var resultado = servicio.crear(solicitud);

        assertThat(resultado).isEqualTo(new TraduccionResponse(null, "relámpago", "şimşek", "Naturaleza"));
        verify(repositorio).existsByEspanolNormalizado("relampago");
    }

    @Test
    void rechazaDuplicadosAunqueCambienLasTildesOMayusculas() {
        var solicitud = new TraduccionRequest("  ÁRBOL ", "ağaç", "Naturaleza");
        when(repositorio.existsByEspanolNormalizado("arbol")).thenReturn(true);

        assertThatExceptionOfType(VocabularioException.class)
            .isThrownBy(() -> servicio.crear(solicitud))
            .satisfies(error -> assertThat(error.getMotivo()).isEqualTo(DUPLICADO));
        verify(repositorio, never()).saveAndFlush(any(Traduccion.class));
    }

    @Test
    void permiteActualizarUnRegistroConSuPropiaClaveNormalizada() {
        var registro = new Traduccion("árbol", "ağaç", Categoria.NATURALEZA);
        var solicitud = new TraduccionRequest("Árbol", "ağaç", "Naturaleza");
        when(repositorio.findById(10L)).thenReturn(Optional.of(registro));
        when(repositorio.saveAndFlush(registro)).thenReturn(registro);

        var resultado = servicio.actualizar(10L, solicitud);

        assertThat(resultado.espanol()).isEqualTo("Árbol");
        assertThat(registro.getEspanolNormalizado()).isEqualTo("arbol");
        verify(repositorio).existsByEspanolNormalizadoAndIdNot("arbol", 10L);
    }

    @Test
    void rechazaActualizarConLaPalabraDeOtroRegistro() {
        var registro = new Traduccion("pájaro", "kuş", Categoria.ANIMALES);
        var solicitud = new TraduccionRequest("árbol", "ağaç", "Naturaleza");
        when(repositorio.findById(3L)).thenReturn(Optional.of(registro));
        when(repositorio.existsByEspanolNormalizadoAndIdNot("arbol", 3L)).thenReturn(true);

        assertThatExceptionOfType(VocabularioException.class)
            .isThrownBy(() -> servicio.actualizar(3L, solicitud))
            .satisfies(error -> assertThat(error.getMotivo()).isEqualTo(DUPLICADO));
        assertThat(registro.getEspanol()).isEqualTo("pájaro");
        verify(repositorio, never()).saveAndFlush(any(Traduccion.class));
    }

    @Test
    void detectaQueElRegistroAActualizarNoExiste() {
        var solicitud = new TraduccionRequest("luna", "ay", "Naturaleza");
        when(repositorio.findById(999L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(VocabularioException.class)
            .isThrownBy(() -> servicio.actualizar(999L, solicitud))
            .satisfies(error -> assertThat(error.getMotivo()).isEqualTo(NO_ENCONTRADO));
        verify(repositorio, never()).saveAndFlush(any(Traduccion.class));
    }

    @Test
    void eliminaUnaTraduccionExistente() {
        var registro = new Traduccion("luna", "ay", Categoria.NATURALEZA);
        when(repositorio.findById(38L)).thenReturn(Optional.of(registro));

        servicio.eliminar(38L);

        verify(repositorio).delete(registro);
    }

    @Test
    void buscaPorCategoriaConElNombreNormalizado() {
        when(repositorio.findByCategoriaOrderByIdAsc(Categoria.NUMEROS))
            .thenReturn(List.of(new Traduccion("uno", "bir", Categoria.NUMEROS)));

        var resultado = servicio.listarPorCategoria("  NUMEROS ");

        assertThat(resultado).containsExactly(new TraduccionResponse(null, "uno", "bir", "Números"));
    }

    @Test
    void rechazaUnaCategoriaDesconocida() {
        assertThatExceptionOfType(VocabularioException.class)
            .isThrownBy(() -> servicio.listarPorCategoria("Otro"))
            .satisfies(error -> assertThat(error.getMotivo()).isEqualTo(INVALIDO));
        verifyNoInteractions(repositorio);
    }

    @Test
    void rechazaIdentificadoresNoPositivos() {
        assertThatExceptionOfType(VocabularioException.class)
            .isThrownBy(() -> servicio.buscar(0L))
            .satisfies(error -> assertThat(error.getMotivo()).isEqualTo(INVALIDO));
        verifyNoInteractions(repositorio);
    }
}
