package com.prueba.playlist.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.prueba.playlist.dto.CancionDto;
import com.prueba.playlist.dto.ListaReproduccionDto;
import com.prueba.playlist.security.SecurityConfig;
import com.prueba.playlist.service.ListaNoEncontradaException;
import com.prueba.playlist.service.ListaReproduccionService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ListaReproduccionController.class)
@ActiveProfiles("test")
@Import(SecurityConfig.class)
class ListaReproduccionControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ListaReproduccionService servicio;

    @Test
    void postCreaListaYDevuelve201ConLocation() throws Exception {
        ListaReproduccionDto dto = new ListaReproduccionDto("Lista 1", "Descripcion",
                List.of(new CancionDto("Titulo", "Artista", "Album", "2020", "Rock")));
        when(servicio.crear(any(ListaReproduccionDto.class))).thenReturn(dto);

        mvc.perform(post("/lists")
                        .with(httpBasic("admin-test", "ficticia-admin-test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Lista 1","descripcion":"Descripcion",
                                 "canciones":[{"titulo":"Titulo","artista":"Artista","album":"Album","anno":"2020","genero":"Rock"}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/lists/Lista%201"))
                .andExpect(jsonPath("$.nombre").value("Lista 1"));
    }

    @Test
    void postConNombreNuloDevuelve400() throws Exception {
        mvc.perform(post("/lists")
                        .with(httpBasic("admin-test", "ficticia-admin-test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":null,\"descripcion\":\"x\",\"canciones\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getDevuelve200ConLaLista() throws Exception {
        ListaReproduccionDto dto = new ListaReproduccionDto("Lista 1", "Descripcion", List.of());
        when(servicio.obtener("Lista 1")).thenReturn(dto);

        mvc.perform(get("/lists/{listName}", "Lista 1")
                        .with(httpBasic("lector-test", "ficticia-lector-test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lista 1"));
    }

    @Test
    void getInexistenteDevuelve404() throws Exception {
        when(servicio.obtener("NoExiste")).thenThrow(new ListaNoEncontradaException("NoExiste"));

        mvc.perform(get("/lists/{listName}", "NoExiste")
                        .with(httpBasic("lector-test", "ficticia-lector-test")))
                .andExpect(status().isNotFound());
    }
}
