package com.example.api_turco_espanol.service;

import com.example.api_turco_espanol.dto.TraduccionConsultaResponse;
import com.example.api_turco_espanol.dto.TraduccionRequest;
import com.example.api_turco_espanol.dto.TraduccionResponse;
import com.example.api_turco_espanol.exception.VocabularioException;
import com.example.api_turco_espanol.model.Categoria;
import com.example.api_turco_espanol.model.Traduccion;
import com.example.api_turco_espanol.repository.TraduccionRepository;
import com.example.api_turco_espanol.util.TextoEspanol;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.example.api_turco_espanol.exception.VocabularioException.Motivo.INVALIDO;
import static com.example.api_turco_espanol.exception.VocabularioException.Motivo.NO_ENCONTRADO;

@Service
@Transactional(readOnly = true)
public class TraduccionService {
    private final TraduccionRepository repositorio;

    public TraduccionService(TraduccionRepository repositorio) {
        this.repositorio = repositorio;
    }

    public TraduccionConsultaResponse traducir(String palabra) {
        String clave = TextoEspanol.normalizar(palabra);
        String traduccion = repositorio.findByEspanolNormalizado(clave)
            .map(Traduccion::getTurco)
            .orElse("No disponible");
        return new TraduccionConsultaResponse(palabra, traduccion);
    }

    public Map<String, String> listarDiccionario() {
        Map<String, String> diccionario = new LinkedHashMap<>();
        repositorio.findAllByOrderByIdAsc().forEach(traduccion ->
            diccionario.put(traduccion.getEspanolNormalizado(), traduccion.getTurco())
        );
        return Collections.unmodifiableMap(diccionario);
    }

    public List<TraduccionResponse> listar() {
        return repositorio.findAllByOrderByIdAsc().stream().map(TraduccionService::aRespuesta).toList();
    }

    public TraduccionResponse buscar(long id) {
        return aRespuesta(buscarEntidad(id));
    }

    public List<TraduccionResponse> listarPorCategoria(String categoria) {
        return repositorio.findByCategoriaOrderByIdAsc(buscarCategoria(categoria)).stream()
            .map(TraduccionService::aRespuesta)
            .toList();
    }

    public List<String> listarCategorias() {
        return Arrays.stream(Categoria.values()).map(Categoria::getNombre).toList();
    }

    @Transactional
    public TraduccionResponse crear(TraduccionRequest solicitud) {
        String clave = validarPalabras(solicitud);
        Categoria categoria = buscarCategoria(solicitud.categoria());
        if (repositorio.existsByEspanolNormalizado(clave)) {
            throw VocabularioException.palabraDuplicada();
        }

        Traduccion traduccion = new Traduccion(solicitud.espanol(), solicitud.turco(), categoria);
        return aRespuesta(repositorio.saveAndFlush(traduccion));
    }

    @Transactional
    public TraduccionResponse actualizar(long id, TraduccionRequest solicitud) {
        Traduccion traduccion = buscarEntidad(id);
        String clave = validarPalabras(solicitud);
        Categoria categoria = buscarCategoria(solicitud.categoria());
        if (repositorio.existsByEspanolNormalizadoAndIdNot(clave, id)) {
            throw VocabularioException.palabraDuplicada();
        }

        traduccion.actualizar(solicitud.espanol(), solicitud.turco(), categoria);
        return aRespuesta(repositorio.saveAndFlush(traduccion));
    }

    @Transactional
    public void eliminar(long id) {
        repositorio.delete(buscarEntidad(id));
    }

    private Traduccion buscarEntidad(long id) {
        if (id <= 0) {
            throw new VocabularioException(INVALIDO, "El identificador debe ser un entero positivo.");
        }
        return repositorio.findById(id).orElseThrow(() ->
            new VocabularioException(NO_ENCONTRADO, "No existe una traducción con el identificador " + id + ".")
        );
    }

    private static Categoria buscarCategoria(String categoria) {
        String clave = TextoEspanol.normalizar(categoria);
        return Arrays.stream(Categoria.values())
            .filter(valor -> valor.name().equalsIgnoreCase(clave))
            .findFirst()
            .orElseThrow(() -> new VocabularioException(INVALIDO,
                "Categoría inválida. Consulta las opciones en /api/categorias."));
    }

    private static String validarPalabras(TraduccionRequest solicitud) {
        String clave = TextoEspanol.normalizar(solicitud.espanol());
        if (clave.isEmpty() || TextoEspanol.limpiarEspacios(solicitud.turco()).isEmpty()) {
            throw new VocabularioException(INVALIDO, "La palabra en español y su traducción deben contener texto.");
        }
        return clave;
    }

    private static TraduccionResponse aRespuesta(Traduccion traduccion) {
        return new TraduccionResponse(
            traduccion.getId(), traduccion.getEspanol(), traduccion.getTurco(), traduccion.getCategoria().getNombre()
        );
    }
}
