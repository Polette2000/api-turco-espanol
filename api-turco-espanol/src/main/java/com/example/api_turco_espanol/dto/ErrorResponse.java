package com.example.api_turco_espanol.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

public record ErrorResponse(
    @Schema(description = "Código HTTP", example = "400") int estado,
    @Schema(description = "Descripción del error", example = "Revisa los campos indicados.") String mensaje,
    @Schema(description = "Ruta solicitada", example = "/api/vocabulario") String ruta,
    @Schema(description = "Mensajes asociados a los campos con errores") Map<String, String> campos
) {
}
