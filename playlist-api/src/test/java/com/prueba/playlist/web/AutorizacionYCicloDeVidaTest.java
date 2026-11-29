package com.prueba.playlist.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Tests de H2 (autorización) y H3 (ciclo de vida del DELETE). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AutorizacionYCicloDeVidaTest {

    private static final RequestPostProcessor ADMIN =
            httpBasic("admin-test", "ficticia-admin-test");

    private static final RequestPostProcessor LECTOR =
            httpBasic("lector-test", "ficticia-lector-test");

    private static final MediaType PROBLEM_JSON =
            MediaType.valueOf("application/problem+json");

    @Autowired
    private MockMvc mvc;

    // ---------- H2: autorización por roles ----------

    @Test
    void lectorNoPuedeCrearLista() throws Exception {
        String nombre = nombreUnico("h2-crear");

        // Un lector intenta crear una lista: debe recibir 403.
        mvc.perform(post("/lists")
                        .with(LECTOR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listaJson(nombre)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        // Comprobamos que la lista realmente no fue creada.
        mvc.perform(get("/lists/{listName}", nombre)
                        .with(ADMIN))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void lectorNoPuedeBorrarLista() throws Exception {
        String nombre = nombreUnico("h2-borrar");

        // ADMIN crea la lista.
        mvc.perform(post("/lists")
                        .with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listaJson(nombre)))
                .andExpect(status().isCreated());

        // USER intenta eliminarla: debe recibir 403.
        mvc.perform(delete("/lists/{listName}", nombre)
                        .with(LECTOR))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        // El lector todavía puede consultar la lista.
        mvc.perform(get("/lists/{listName}", nombre)
                        .with(LECTOR))
                .andExpect(status().isOk());
    }

    @Test
    void lectorPuedeLeer() throws Exception {
        String nombre = nombreUnico("h2-leer");

        // ADMIN crea una lista.
        mvc.perform(post("/lists")
                        .with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listaJson(nombre)))
                .andExpect(status().isCreated());

        // USER puede consultar todas las listas.
        mvc.perform(get("/lists")
                        .with(LECTOR))
                .andExpect(status().isOk());

        // USER también puede consultar una lista específica.
        mvc.perform(get("/lists/{listName}", nombre)
                        .with(LECTOR))
                .andExpect(status().isOk());
    }

    // ---------- H3: ciclo de vida del DELETE ----------

    @Test
    void borrarDevuelve204YLuegoLaListaYaNoExiste() throws Exception {
        String nombre = nombreUnico("h3-ciclo");

        // 1. Crear la lista.
        mvc.perform(post("/lists")
                        .with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listaJson(nombre)))
                .andExpect(status().isCreated());

        // 2. Eliminar la lista: debe responder 204 sin contenido.
        mvc.perform(delete("/lists/{listName}", nombre)
                        .with(ADMIN))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        // 3. Consultar la lista eliminada: debe responder 404.
        mvc.perform(get("/lists/{listName}", nombre)
                        .with(ADMIN))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        // 4. Intentar eliminarla nuevamente: debe responder 404.
        mvc.perform(delete("/lists/{listName}", nombre)
                        .with(ADMIN))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    // ---------- Datos de prueba ----------

    private String nombreUnico(String prefijo) {
        return prefijo + "-" + UUID.randomUUID();
    }

    private String listaJson(String nombre) {
        return """
                {
                    "nombre": "%s",
                    "descripcion": "Lista de prueba T5a",
                    "canciones": [
                        {
                            "titulo": "Cancion de prueba",
                            "artista": "Artista de prueba",
                            "album": "Album de prueba",
                            "anno": "2024",
                            "genero": "Pop"
                        }
                    ]
                }
                """.formatted(nombre);
    }
}
