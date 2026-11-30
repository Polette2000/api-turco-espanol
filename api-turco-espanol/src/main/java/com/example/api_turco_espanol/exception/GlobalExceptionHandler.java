package com.example.api_turco_espanol.exception;

import com.example.api_turco_espanol.controller.TraduccionController;
import com.example.api_turco_espanol.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(assignableTypes = TraduccionController.class)
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(VocabularioException.class)
    public ResponseEntity<ErrorResponse> manejarVocabulario(VocabularioException error, HttpServletRequest solicitud) {
        HttpStatus estado = switch (error.getMotivo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case DUPLICADO -> HttpStatus.CONFLICT;
        };
        return respuesta(estado, error.getMessage(), solicitud, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarCampos(MethodArgumentNotValidException error, HttpServletRequest solicitud) {
        Map<String, String> campos = new LinkedHashMap<>();
        error.getBindingResult().getFieldErrors().forEach(campo ->
            campos.putIfAbsent(campo.getField(), campo.getDefaultMessage())
        );
        return respuesta(HttpStatus.BAD_REQUEST, "Revisa los campos indicados.", solicitud, campos);
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MissingServletRequestParameterException.class,
        MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ErrorResponse> manejarSolicitudIncorrecta(Exception error, HttpServletRequest solicitud) {
        String mensaje = switch (error) {
            case MissingServletRequestParameterException parametro ->
                "Falta el parámetro obligatorio " + parametro.getParameterName() + ".";
            case MethodArgumentTypeMismatchException tipo ->
                "El parámetro " + tipo.getName() + " debe ser un entero positivo.";
            default -> "Envía un objeto JSON válido con espanol, turco y categoria.";
        };
        return respuesta(HttpStatus.BAD_REQUEST, mensaje, solicitud, Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> manejarIntegridad(DataIntegrityViolationException error,
                                                          HttpServletRequest solicitud) {
        // H2 comunica con 23505 una infracción de unicidad, incluso entre solicitudes concurrentes.
        if (error.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
            return manejarVocabulario(VocabularioException.palabraDuplicada(), solicitud);
        }
        return manejarInesperado(error, solicitud);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarInesperado(Exception error, HttpServletRequest solicitud) {
        if (error instanceof org.springframework.web.ErrorResponse errorMvc) {
            String mensaje = "No se pudo procesar la solicitud HTTP.";
            ErrorResponse cuerpo = new ErrorResponse(errorMvc.getStatusCode().value(), mensaje,
                solicitud.getRequestURI(), Map.of());
            return ResponseEntity.status(errorMvc.getStatusCode()).headers(errorMvc.getHeaders()).body(cuerpo);
        }

        LOG.error("Error al procesar {} {}", solicitud.getMethod(), solicitud.getRequestURI(), error);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno.", solicitud, Map.of());
    }

    private static ResponseEntity<ErrorResponse> respuesta(HttpStatus estado, String mensaje,
                                                           HttpServletRequest solicitud, Map<String, String> campos) {
        return ResponseEntity.status(estado)
            .body(new ErrorResponse(estado.value(), mensaje, solicitud.getRequestURI(), campos));
    }
}
