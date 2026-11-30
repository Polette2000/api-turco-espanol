package com.example.api_turco_espanol.controller;

import com.example.api_turco_espanol.dto.TraduccionConsultaResponse;
import com.example.api_turco_espanol.dto.TraduccionRequest;
import com.example.api_turco_espanol.dto.TraduccionResponse;
import com.example.api_turco_espanol.exception.GlobalExceptionHandler;
import com.example.api_turco_espanol.exception.VocabularioException;
import com.example.api_turco_espanol.service.TraduccionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.sql.SQLException;
import java.util.Map;

import static com.example.api_turco_espanol.exception.VocabularioException.Motivo.NO_ENCONTRADO;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Integración MVC con el controlador real y un servicio simulado. */
@ExtendWith(MockitoExtension.class)
class TraduccionControllerTest {
    private static final String LUNA_JSON = """
        {"espanol":"luna","turco":"ay","categoria":"Naturaleza"}
        """;

    @Mock
    private TraduccionService servicio;

    private MockMvc mvc;

    @BeforeEach
    void configurarMvc() {
        mvc = MockMvcBuilders.standaloneSetup(new TraduccionController(servicio))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    void devuelveLosDosCamposEsperadosPorRetrofit() throws Exception {
        when(servicio.traducir("gato")).thenReturn(new TraduccionConsultaResponse("gato", "kedi"));

        var resultado = mvc.perform(get("/api/traduccion").param("palabra", "gato"));

        resultado.andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(content().json("""
                {"palabra":"gato","traduccion":"kedi"}
                """, JsonCompareMode.STRICT));
    }

    @Test
    void conservaElTextoOriginalYElEstado200ParaUnaPalabraDesconocida() throws Exception {
        String palabra = " Computadora ";
        when(servicio.traducir(palabra)).thenReturn(new TraduccionConsultaResponse(palabra, "No disponible"));

        var resultado = mvc.perform(get("/api/traduccion").param("palabra", palabra));

        resultado.andExpect(status().isOk())
            .andExpect(content().json("""
                {"palabra":" Computadora ","traduccion":"No disponible"}
                """, JsonCompareMode.STRICT));
    }

    @Test
    void mantieneElDiccionarioComoObjetoDeClavesNormalizadas() throws Exception {
        when(servicio.listarDiccionario()).thenReturn(Map.of("pajaro", "kuş", "agua", "su"));

        var resultado = mvc.perform(get("/api/traducciones"));

        resultado.andExpect(status().isOk())
            .andExpect(content().json("""
                {"pajaro":"kuş","agua":"su"}
                """, JsonCompareMode.STRICT));
    }

    @Test
    void indicaCuandoFaltaElParametroPalabra() throws Exception {
        var resultado = mvc.perform(get("/api/traduccion"));

        resultado.andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensaje").value("Falta el parámetro obligatorio palabra."));
        verifyNoInteractions(servicio);
    }

    @Test
    void respondeConRegistroCreadoYLocation() throws Exception {
        var solicitud = new TraduccionRequest("luna", "ay", "Naturaleza");
        when(servicio.crear(solicitud)).thenReturn(new TraduccionResponse(38L, "luna", "ay", "Naturaleza"));

        var resultado = mvc.perform(post("/api/vocabulario").contentType(MediaType.APPLICATION_JSON).content(LUNA_JSON));

        resultado.andExpect(status().isCreated())
            .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost/api/vocabulario/38"))
            .andExpect(content().json("""
                {"id":38,"espanol":"luna","turco":"ay","categoria":"Naturaleza"}
                """, JsonCompareMode.STRICT));
    }

    @Test
    void informaCamposVaciosNulosYAusentes() throws Exception {
        String solicitud = """
            {"espanol":"  ","turco":null}
            """;

        var resultado = mvc.perform(post("/api/vocabulario").contentType(MediaType.APPLICATION_JSON).content(solicitud));

        resultado.andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.estado").value(400))
            .andExpect(jsonPath("$.ruta").value("/api/vocabulario"))
            .andExpect(jsonPath("$.campos.espanol").value("Escribe la palabra en español."))
            .andExpect(jsonPath("$.campos.turco").value("Escribe la traducción al turco."))
            .andExpect(jsonPath("$.campos.categoria").value("Indica una categoría."));
        verifyNoInteractions(servicio);
    }

    @Test
    void rechazaJsonMalFormado() throws Exception {
        var resultado = mvc.perform(post("/api/vocabulario").contentType(MediaType.APPLICATION_JSON).content("{"));

        resultado.andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensaje").value("Envía un objeto JSON válido con espanol, turco y categoria."));
        verifyNoInteractions(servicio);
    }

    @Test
    void rechazaIdentificadorNoNumerico() throws Exception {
        var resultado = mvc.perform(get("/api/vocabulario/abc"));

        resultado.andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensaje").value("El parámetro id debe ser un entero positivo."));
        verifyNoInteractions(servicio);
    }

    @Test
    void devuelve404AlActualizarUnRegistroInexistente() throws Exception {
        var solicitud = new TraduccionRequest("luna", "ay", "Naturaleza");
        when(servicio.actualizar(999L, solicitud))
            .thenThrow(new VocabularioException(NO_ENCONTRADO, "No existe una traducción con el identificador 999."));

        var resultado = mvc.perform(put("/api/vocabulario/999").contentType(MediaType.APPLICATION_JSON).content(LUNA_JSON));

        resultado.andExpect(status().isNotFound())
            .andExpect(jsonPath("$.estado").value(404))
            .andExpect(jsonPath("$.ruta").value("/api/vocabulario/999"));
    }

    @Test
    void devuelve409SiLaBaseDeDatosDetectaUnDuplicado() throws Exception {
        var solicitud = new TraduccionRequest("luna", "ay", "Naturaleza");
        when(servicio.crear(solicitud))
            .thenThrow(new DataIntegrityViolationException("Error SQL", new SQLException("Duplicado", "23505")));

        var resultado = mvc.perform(post("/api/vocabulario").contentType(MediaType.APPLICATION_JSON).content(LUNA_JSON));

        resultado.andExpect(status().isConflict())
            .andExpect(jsonPath("$.mensaje").value("Ya existe una traducción para esa palabra en español."));
    }

    @Test
    void respondeSinCuerpoAlEliminar() throws Exception {
        var resultado = mvc.perform(delete("/api/vocabulario/38"));

        resultado.andExpect(status().isNoContent())
            .andExpect(content().string(""));
        verify(servicio).eliminar(38L);
    }
}
