package com.example.api_turco_espanol.controller;

import com.example.api_turco_espanol.dto.ErrorResponse;
import com.example.api_turco_espanol.dto.TraduccionConsultaResponse;
import com.example.api_turco_espanol.dto.TraduccionRequest;
import com.example.api_turco_espanol.dto.TraduccionResponse;
import com.example.api_turco_espanol.service.TraduccionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(path = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Vocabulario", description = "Consultas para Android y mantenimiento del vocabulario.")
@ApiResponse(responseCode = "500", description = "Error interno del servidor",
    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class TraduccionController {
    private final TraduccionService servicio;

    public TraduccionController(TraduccionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/traduccion")
    @Operation(summary = "Consultar una traducción",
        description = "Conserva el texto consultado. Si la palabra no existe, responde No disponible con HTTP 200.")
    @ApiResponse(responseCode = "200", description = "Resultado de la consulta")
    @ApiResponse(responseCode = "400", description = "Falta el parámetro palabra",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TraduccionConsultaResponse traducir(
        @Parameter(description = "Palabra o expresión en español", example = "gato")
        @RequestParam("palabra") String palabra
    ) {
        return servicio.traducir(palabra);
    }

    @GetMapping("/traducciones")
    @Operation(summary = "Consultar el diccionario original",
        description = "Devuelve las claves en español normalizadas y las traducciones al turco.")
    @ApiResponse(responseCode = "200", description = "Objeto con palabras y traducciones",
        useReturnTypeSchema = true, content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
            examples = @ExampleObject(value = "{\"gato\":\"kedi\",\"pajaro\":\"kuş\"}")))
    public Map<String, String> listarTraducciones() {
        return servicio.listarDiccionario();
    }

    @GetMapping("/vocabulario")
    @Operation(summary = "Listar el vocabulario completo")
    @ApiResponse(responseCode = "200", description = "Registros ordenados por identificador")
    public List<TraduccionResponse> listar() {
        return servicio.listar();
    }

    @GetMapping("/vocabulario/{id}")
    @Operation(summary = "Buscar un registro por identificador")
    @ApiResponse(responseCode = "200", description = "Registro encontrado")
    @ApiResponse(responseCode = "400", description = "El identificador debe ser un entero positivo",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "El registro no existe",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TraduccionResponse buscar(
        @Parameter(description = "Identificador del registro", example = "1") @PathVariable("id") long id
    ) {
        return servicio.buscar(id);
    }

    @GetMapping("/vocabulario/categoria/{categoria}")
    @Operation(summary = "Filtrar el vocabulario por categoría",
        description = "Devuelve una lista vacía si la categoría es válida y todavía no tiene registros.")
    @ApiResponse(responseCode = "200", description = "Registros de la categoría")
    @ApiResponse(responseCode = "400", description = "La categoría no es válida",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public List<TraduccionResponse> listarPorCategoria(
        @Parameter(description = "Nombre de una categoría", example = "Naturaleza")
        @PathVariable("categoria") String categoria
    ) {
        return servicio.listarPorCategoria(categoria);
    }

    @PostMapping(path = "/vocabulario", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Crear una traducción")
    @ApiResponse(responseCode = "201", description = "Registro creado",
        headers = @Header(name = "Location", description = "URL del registro creado"))
    @ApiResponse(responseCode = "400", description = "El JSON o los campos no son válidos",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Ya existe la palabra en español",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "415", description = "Se requiere Content-Type application/json")
    public ResponseEntity<TraduccionResponse> crear(@Valid @RequestBody TraduccionRequest solicitud) {
        TraduccionResponse respuesta = servicio.crear(solicitud);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
            .buildAndExpand(respuesta.id()).toUri();
        return ResponseEntity.created(ubicacion).body(respuesta);
    }

    @PutMapping(path = "/vocabulario/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Actualizar una traducción", description = "Reemplaza sus tres campos de vocabulario.")
    @ApiResponse(responseCode = "200", description = "Registro actualizado")
    @ApiResponse(responseCode = "400", description = "El identificador, el JSON o los campos no son válidos",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "El registro no existe",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "La palabra se usa en otro registro",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "415", description = "Se requiere Content-Type application/json")
    public TraduccionResponse actualizar(
        @Parameter(description = "Identificador del registro", example = "38") @PathVariable("id") long id,
        @Valid @RequestBody TraduccionRequest solicitud
    ) {
        return servicio.actualizar(id, solicitud);
    }

    @DeleteMapping("/vocabulario/{id}")
    @Operation(summary = "Eliminar una traducción")
    @ApiResponse(responseCode = "204", description = "Registro eliminado", content = @Content)
    @ApiResponse(responseCode = "400", description = "El identificador debe ser un entero positivo",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "El registro no existe",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> eliminar(
        @Parameter(description = "Identificador del registro", example = "38") @PathVariable("id") long id
    ) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/categorias")
    @Operation(summary = "Listar las categorías admitidas")
    @ApiResponse(responseCode = "200", description = "Nombres de las nueve categorías")
    public List<String> listarCategorias() {
        return servicio.listarCategorias();
    }
}
