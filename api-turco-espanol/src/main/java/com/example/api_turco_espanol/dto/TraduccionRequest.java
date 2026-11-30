package com.example.api_turco_espanol.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TraduccionRequest(
    @NotBlank(message = "Escribe la palabra en español.")
    @Size(max = 120, message = "La palabra en español admite hasta 120 caracteres.")
    @Schema(description = "Palabra o expresión en español", example = "luna")
    String espanol,

    @NotBlank(message = "Escribe la traducción al turco.")
    @Size(max = 160, message = "La traducción al turco admite hasta 160 caracteres.")
    @Schema(description = "Traducción al turco", example = "ay")
    String turco,

    @NotBlank(message = "Indica una categoría.")
    @Size(max = 30, message = "La categoría admite hasta 30 caracteres.")
    @Schema(description = "Nombre de una categoría de GET /api/categorias", example = "Naturaleza")
    String categoria
) {
}
