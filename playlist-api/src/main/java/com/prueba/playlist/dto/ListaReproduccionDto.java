package com.prueba.playlist.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Lista de reproducción: una sola representación para petición y respuesta (ADR-03). */
@JsonPropertyOrder({"nombre", "descripcion", "canciones"})
public record ListaReproduccionDto(
        @NotBlank(message = "no debe estar vacío")
        @Size(max = 100, message = "no debe superar {max} caracteres")
        // Sin / \ % ; ni caracteres de control (incluye U+2028 y U+2029) y distinto de "." y ".." (ADR-05)
        @Pattern(regexp = "(?!\\.{1,2}$)[^/\\\\%;\\p{Cntrl}\\u2028\\u2029]*",
                // Sin "\" en el mensaje: Hibernate Validator lo trata como carácter de escape al interpolar.
                message = "contiene caracteres no permitidos (/, barra invertida, %, ; o de control) o es '.' o '..'")
        String nombre,
        @Size(max = 500, message = "no debe superar {max} caracteres") String descripcion,
        @Size(max = 100, message = "no debe tener más de {max} canciones")
        List<@NotNull(message = "no debe ser nulo") @Valid CancionDto> canciones) {
}
