package com.prueba.playlist.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.prueba.playlist.domain.ListaReproduccion;
import com.prueba.playlist.dto.ListaReproduccionDto;
import com.prueba.playlist.repository.ListaReproduccionRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * S5 (T5b), H5 (carrera): dos POST con el mismo nombre pasan a la vez el existsByNombre y el segundo choca con la
 * restriccion UNIQUE. Mockito puro, con el mapper real y el repositorio simulado (DECISIONES.md §4 y §5).
 * Los mensajes imitan a los de H2: el nombre de la restriccion llega en mayusculas y en una causa anidada.
 */
class ListaReproduccionServiceCarreraTest {

    private ListaReproduccionRepository repositorio;
    private ListaReproduccionService servicio;
    private final ListaReproduccionDto dto = new ListaReproduccionDto("carrera", "d", List.of());

    @BeforeEach
    void preparar() {
        repositorio = mock(ListaReproduccionRepository.class);
        servicio = new ListaReproduccionService(repositorio, new ListaReproduccionMapper());
        when(repositorio.existsByNombre("carrera")).thenReturn(false);
    }

    @Test
    void violacionDeUkListaNombreSeConvierteEnListaDuplicada() {
        when(repositorio.saveAndFlush(any(ListaReproduccion.class))).thenThrow(new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException("Unique index or primary key violation: \"PUBLIC.UK_LISTA_NOMBRE_INDEX_2 ON "
                        + "PUBLIC.LISTA_REPRODUCCION(NOMBRE NULLS FIRST) VALUES ( /* 1 */ 'carrera' )\"")));

        assertThatThrownBy(() -> servicio.crear(dto))
                .isInstanceOf(ListaDuplicadaException.class)
                .hasMessage("Ya existe una lista con el nombre 'carrera'");
        verify(repositorio).saveAndFlush(any(ListaReproduccion.class));
    }

    @Test
    void otraViolacionDeIntegridadNoSeConvierteEnConflictoYSePropaga() {
        DataIntegrityViolationException otra = new DataIntegrityViolationException("could not execute statement",
                new RuntimeException("NULL not allowed for column \"NOMBRE\""));
        when(repositorio.saveAndFlush(any(ListaReproduccion.class))).thenThrow(otra);

        assertThatThrownBy(() -> servicio.crear(dto))
                .isNotInstanceOf(ListaDuplicadaException.class)
                .isSameAs(otra);
    }

    @Test
    void unaViolacionSinCausaNiMensajeSePropagaIgual() {
        DataIntegrityViolationException sinPistas = new DataIntegrityViolationException(null);
        when(repositorio.saveAndFlush(any(ListaReproduccion.class))).thenThrow(sinPistas);

        assertThatThrownBy(() -> servicio.crear(dto)).isSameAs(sinPistas);
    }
}
