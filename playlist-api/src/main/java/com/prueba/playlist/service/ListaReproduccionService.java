package com.prueba.playlist.service;

import com.prueba.playlist.domain.ListaReproduccion;
import com.prueba.playlist.dto.ListaReproduccionDto;
import com.prueba.playlist.repository.ListaReproduccionRepository;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ListaReproduccionService {

    private static final Logger log = LoggerFactory.getLogger(ListaReproduccionService.class);

    private final ListaReproduccionRepository repositorio;
    private final ListaReproduccionMapper mapper;

    public ListaReproduccionService(ListaReproduccionRepository repositorio, ListaReproduccionMapper mapper) {
        this.repositorio = repositorio;
        this.mapper = mapper;
    }

    public ListaReproduccionDto crear(ListaReproduccionDto dto) {
        if (repositorio.existsByNombre(dto.nombre())) {
            throw new ListaDuplicadaException(dto.nombre());
        }
        try {
            return mapper.aDto(repositorio.saveAndFlush(mapper.aEntidad(dto)));
        } catch (DataIntegrityViolationException e) {
            if (nombraRestriccionUnica(e)) {
                // Carrera entre dos POST con el mismo nombre: la restricción UNIQUE es la garantía real.
                log.warn("Violación de {} al crear una lista", ListaReproduccion.UK_NOMBRE);
                throw new ListaDuplicadaException(dto.nombre());
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<ListaReproduccionDto> listar() {
        return repositorio.findAll(Sort.by("nombre").ascending()).stream().map(mapper::aDto).toList();
    }

    @Transactional(readOnly = true)
    public ListaReproduccionDto obtener(String nombre) {
        return repositorio.findByNombre(nombre)
                .map(mapper::aDto)
                .orElseThrow(() -> new ListaNoEncontradaException(nombre));
    }

    public void eliminar(String nombre) {
        ListaReproduccion lista = repositorio.findByNombre(nombre)
                .orElseThrow(() -> new ListaNoEncontradaException(nombre));
        repositorio.delete(lista);
    }

    private static boolean nombraRestriccionUnica(Throwable error) {
        Throwable t = error;
        while (t != null) {
            String mensaje = t.getMessage();
            // H2 informa el nombre en mayúsculas (UK_LISTA_NOMBRE); Locale.ROOT evita sorpresas de configuración regional.
            if (mensaje != null && mensaje.toLowerCase(Locale.ROOT).contains(ListaReproduccion.UK_NOMBRE)) {
                return true;
            }
            t = t.getCause() == t ? null : t.getCause();
        }
        return false;
    }
}
