package com.prueba.playlist.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import tools.jackson.databind.json.JsonMapper;

/**
 * Escribe un 401 o un 403 en application/problem+json con el mismo formato que ManejadorErrores (DECISIONES.md §2.3):
 * title, status, detail e instance; sin type (equivale a about:blank). Se usa el JsonMapper de Boot, que ya incluye
 * el mixin de ProblemDetail.
 */
final class RespuestaProblema {

    private final JsonMapper jsonMapper;

    RespuestaProblema(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    void escribir(HttpServletRequest request, HttpServletResponse response, HttpStatus estado, String detalle)
            throws IOException {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setInstance(URI.create(request.getRequestURI()));
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getOutputStream().write(jsonMapper.writeValueAsBytes(problema));
    }
}
