package com.prueba.playlist.web;

import com.prueba.playlist.dto.ListaReproduccionDto;
import com.prueba.playlist.service.ListaReproduccionService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/lists")
public class ListaReproduccionController {

    private final ListaReproduccionService servicio;

    public ListaReproduccionController(ListaReproduccionService servicio) {
        this.servicio = servicio;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ListaReproduccionDto> crear(@Valid @RequestBody ListaReproduccionDto dto) {
        ListaReproduccionDto creada = servicio.crear(dto);
        // encode() antes de expandir: el nombre se codifica estrictamente (espacio, ñ, ?, #, +).
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/lists/{nombre}").encode().buildAndExpand(creada.nombre()).toUri();
        return ResponseEntity.created(location).body(creada);
    }

    @GetMapping
    public List<ListaReproduccionDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/{listName}")
    public ListaReproduccionDto obtener(@PathVariable String listName) {
        return servicio.obtener(listName);
    }

    @DeleteMapping("/{listName}")
    public ResponseEntity<Void> eliminar(@PathVariable String listName) {
        servicio.eliminar(listName);
        return ResponseEntity.noContent().build();
    }
}
