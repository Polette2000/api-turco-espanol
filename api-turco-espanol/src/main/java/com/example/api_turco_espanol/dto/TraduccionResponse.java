package com.example.api_turco_espanol.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record TraduccionResponse(
    @Schema(description = "Identificador generado por la base de datos", example = "38") Long id,
    @Schema(description = "Palabra en español", example = "luna") String espanol,
    @Schema(description = "Traducción al turco", example = "ay") String turco,
    @Schema(description = "Nombre de la categoría", example = "Naturaleza") String categoria
) {
}
