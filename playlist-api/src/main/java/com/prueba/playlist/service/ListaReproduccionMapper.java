package com.prueba.playlist.service;

import com.prueba.playlist.domain.Cancion;
import com.prueba.playlist.domain.ListaReproduccion;
import com.prueba.playlist.dto.CancionDto;
import com.prueba.playlist.dto.ListaReproduccionDto;
import java.util.List;
import org.springframework.stereotype.Component;

/** Mapeo explícito entidad a DTO (sin MapStruct: DECISIONES.md §11). */
@Component
public class ListaReproduccionMapper {

    public ListaReproduccion aEntidad(ListaReproduccionDto dto) {
        List<CancionDto> origen = dto.canciones() == null ? List.of() : dto.canciones();
        List<Cancion> canciones = origen.stream()
                .map(c -> new Cancion(c.titulo(), c.artista(), c.album(), c.anno(), c.genero()))
                .toList();
        return new ListaReproduccion(dto.nombre(), dto.descripcion(), canciones);
    }

    public ListaReproduccionDto aDto(ListaReproduccion lista) {
        List<CancionDto> canciones = lista.getCanciones().stream()
                .map(c -> new CancionDto(c.getTitulo(), c.getArtista(), c.getAlbum(), c.getAnno(), c.getGenero()))
                .toList();
        return new ListaReproduccionDto(lista.getNombre(), lista.getDescripcion(), canciones);
    }
}
