package com.prueba.playlist.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.validation.constraints.Size;

/** Canción del contrato (PDF p. 1-2). Todos los campos son opcionales y de tipo cadena. */
@JsonPropertyOrder({"titulo", "artista", "album", "anno", "genero"})
public record CancionDto(
        @Size(max = 200, message = "no debe superar {max} caracteres") String titulo,
        @Size(max = 200, message = "no debe superar {max} caracteres") String artista,
        @Size(max = 200, message = "no debe superar {max} caracteres") String album,
        @Size(max = 10, message = "no debe superar {max} caracteres") String anno,
        @Size(max = 200, message = "no debe superar {max} caracteres") String genero) {
}
