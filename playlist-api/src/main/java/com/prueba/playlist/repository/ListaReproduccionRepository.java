package com.prueba.playlist.repository;

import com.prueba.playlist.domain.ListaReproduccion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ListaReproduccionRepository extends JpaRepository<ListaReproduccion, Long> {

    @EntityGraph(attributePaths = "canciones")
    Optional<ListaReproduccion> findByNombre(String nombre);

    boolean existsByNombre(String nombre);

    @Override
    @EntityGraph(attributePaths = "canciones")
    List<ListaReproduccion> findAll(Sort sort);
}
