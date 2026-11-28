package com.prueba.playlist.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * 401 en problem+json (DECISIONES.md §6). Si la petición trae {@code X-Requested-With: XMLHttpRequest} (el front),
 * no se envía {@code WWW-Authenticate}, para que el navegador no abra su ventana nativa de Basic.
 */
final class EntradaNoAutenticada implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(EntradaNoAutenticada.class);
    static final String CABECERA_AJAX = "X-Requested-With";
    static final String VALOR_AJAX = "XMLHttpRequest";
    static final String DESAFIO_BASIC = "Basic realm=\"playlist-api\"";

    private final RespuestaProblema respuesta;

    EntradaNoAutenticada(RespuestaProblema respuesta) {
        this.respuesta = respuesta;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException ex) throws IOException {
        // Solo el tipo de excepción y la ruta: nunca la cabecera Authorization ni el usuario enviado.
        log.debug("401 en {}: {}", request.getRequestURI(), ex.getClass().getSimpleName());
        if (!VALOR_AJAX.equalsIgnoreCase(request.getHeader(CABECERA_AJAX))) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, DESAFIO_BASIC);
        }
        respuesta.escribir(request, response, HttpStatus.UNAUTHORIZED,
                "Se requieren credenciales válidas");
    }
}
