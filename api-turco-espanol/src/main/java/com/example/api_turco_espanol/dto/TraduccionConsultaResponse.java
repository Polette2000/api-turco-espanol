package com.example.api_turco_espanol.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record TraduccionConsultaResponse(
    @Schema(description = "Texto original recibido en el parámetro palabra", example = "gato") String palabra,
    @Schema(description = "Equivalente en turco o el texto No disponible", example = "kedi") String traduccion
) {
}
