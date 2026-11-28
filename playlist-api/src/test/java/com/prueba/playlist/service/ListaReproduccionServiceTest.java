package com.prueba.playlist.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.prueba.playlist.domain.ListaReproduccion;
import com.prueba.playlist.dto.ListaReproduccionDto;
import com.prueba.playlist.repository.ListaReproduccionRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListaReproduccionServiceTest {

    @Mock
    private ListaReproduccionRepository repositorio;

    @Mock
    private ListaReproduccionMapper mapper;

    @InjectMocks
    private ListaReproduccionService servicio;

    @Test
    void crearGuardaYDevuelveElDto() {
        ListaReproduccionDto dto = new ListaReproduccionDto("Lista 1", "Descripcion", List.of());
        ListaReproduccion entidad = new ListaReproduccion("Lista 1", "Descripcion", List.of());
        when(repositorio.existsByNombre("Lista 1")).thenReturn(false);
        when(mapper.aEntidad(dto)).thenReturn(entidad);
        when(repositorio.saveAndFlush(entidad)).thenReturn(entidad);
        when(mapper.aDto(entidad)).thenReturn(dto);

        ListaReproduccionDto resultado = servicio.crear(dto);

        assertThat(resultado).isEqualTo(dto);
        verify(repositorio).saveAndFlush(entidad);
    }

    @Test
    void crearDuplicadaLanzaListaDuplicadaException() {
        ListaReproduccionDto dto = new ListaReproduccionDto("Lista 1", "Descripcion", List.of());
        when(repositorio.existsByNombre("Lista 1")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(dto)).isInstanceOf(ListaDuplicadaException.class);
        verify(repositorio, never()).saveAndFlush(any());
    }

    @Test
    void obtenerDevuelveElDto() {
        ListaReproduccion entidad = new ListaReproduccion("Lista 1", "Descripcion", List.of());
        ListaReproduccionDto dto = new ListaReproduccionDto("Lista 1", "Descripcion", List.of());
        when(repositorio.findByNombre("Lista 1")).thenReturn(Optional.of(entidad));
        when(mapper.aDto(entidad)).thenReturn(dto);

        assertThat(servicio.obtener("Lista 1")).isEqualTo(dto);
    }

    @Test
    void obtenerInexistenteLanzaListaNoEncontradaException() {
        when(repositorio.findByNombre("NoExiste")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtener("NoExiste")).isInstanceOf(ListaNoEncontradaException.class);
    }
}
