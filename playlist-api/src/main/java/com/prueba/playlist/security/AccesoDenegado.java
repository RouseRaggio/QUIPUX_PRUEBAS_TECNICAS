package com.prueba.playlist.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

/** 403 en problem+json (DECISIONES.md §6): autenticado pero sin el rol necesario (o petición rechazada por CSRF). */
final class AccesoDenegado implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(AccesoDenegado.class);

    private final RespuestaProblema respuesta;

    AccesoDenegado(RespuestaProblema respuesta) {
        this.respuesta = respuesta;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException ex) throws IOException {
        log.debug("403 en {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getClass().getSimpleName());
        respuesta.escribir(request, response, HttpStatus.FORBIDDEN,
                "No tiene permisos para esta operación");
    }
}
