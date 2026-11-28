package com.prueba.playlist.web;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Prueba de aceptación de la tarea T2 (DECISIONES.md §8). Antes de T3 no hay SecurityConfig: la seguridad por defecto
 * de Boot sigue activa, así que se autentica con spring-security-test (user + csrf). T3 reemplaza estas líneas.
 * Cada test usa un nombre de lista propio porque todos comparten el contexto y la base H2 en memoria.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiContratoVerificacionTest {

    @Autowired
    private MockMvc mvc;

    private static MockHttpServletRequestBuilder crearLista(String json) {
        return post("/lists").with(user("admin").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private static String listaSimple(String nombre) {
        return """
                {"nombre": "%s", "descripcion": "d", "canciones": []}
                """.formatted(nombre);
    }

    @Test
    void post201ConLocationCodificadaYCuerpoCompleto() throws Exception {
        String json = """
                {
                  "nombre": "Lista 1",
                  "descripcion": "Lista de canciones de Spotify",
                  "canciones": [
                    {"titulo": "T1", "artista": "A1", "album": "B1", "anno": "1999", "genero": "Rock"},
                    {"titulo": "T2", "artista": "A2", "album": "B2", "anno": "2001", "genero": "Pop"}
                  ]
                }
                """;
        mvc.perform(crearLista(json))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/lists/Lista%201"))
                .andExpect(jsonPath("$.nombre").value("Lista 1"))
                .andExpect(jsonPath("$.descripcion").value("Lista de canciones de Spotify"))
                .andExpect(jsonPath("$.canciones.length()").value(2))
                .andExpect(jsonPath("$.canciones[0].titulo").value("T1"))
                .andExpect(jsonPath("$.canciones[0].artista").value("A1"))
                .andExpect(jsonPath("$.canciones[0].album").value("B1"))
                .andExpect(jsonPath("$.canciones[0].anno").value("1999"))
                .andExpect(jsonPath("$.canciones[0].genero").value("Rock"))
                .andExpect(jsonPath("$.canciones[1].titulo").value("T2"))
                .andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void jsonLiteralDelPdfConCancionesVaciasDevuelve201() throws Exception {
        // Ejemplo del PDF con la errata corregida (artista y album separados, DECISIONES.md §2.1).
        String json = """
                {
                  "nombre": "Lista PDF",
                  "descripcion": "Lista de canciones de Spotify",
                  "canciones": [
                    {"titulo": "", "artista": "", "album": "", "anno": "", "genero": ""},
                    {"titulo": "", "artista": "", "album": "", "anno": "", "genero": ""}
                  ]
                }
                """;
        mvc.perform(crearLista(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.canciones.length()").value(2))
                .andExpect(jsonPath("$.canciones[0].titulo").value(""));
    }

    @Test
    void nombreNullDevuelve400ProblemJsonConErrorEnNombre() throws Exception {
        mvc.perform(crearLista("""
                        {"nombre": null, "descripcion": "d", "canciones": []}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/lists"))
                .andExpect(jsonPath("$.errores.nombre").isNotEmpty());
    }

    @Test
    void cancionNullDevuelve400() throws Exception {
        // P5 (DECISIONES.md §2.1 y §13): un elemento null dentro de "canciones" es un error del cliente.
        mvc.perform(crearLista("""
                        {"nombre": "Con cancion null", "canciones": [null]}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errores['canciones[0]']").value("no debe ser nulo"));
    }

    @Test
    void nombreConBarraDevuelve400() throws Exception {
        mvc.perform(crearLista(listaSimple("a/b")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores.nombre").isNotEmpty());
    }

    @Test
    void nombreDuplicadoDevuelve409() throws Exception {
        mvc.perform(crearLista(listaSimple("Duplicada"))).andExpect(status().isCreated());
        mvc.perform(crearLista(listaSimple("Duplicada")))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getListasDevuelve200() throws Exception {
        mvc.perform(crearLista(listaSimple("Para listar"))).andExpect(status().isCreated());
        mvc.perform(get("/lists").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", hasItem("Para listar")));
    }

    @Test
    void getPorNombreDevuelve200() throws Exception {
        mvc.perform(crearLista(listaSimple("Para obtener"))).andExpect(status().isCreated());
        mvc.perform(get("/lists/{nombre}", "Para obtener").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Para obtener"))
                .andExpect(jsonPath("$.descripcion").value("d"));
    }

    @Test
    void getInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/lists/{nombre}", "No existe").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteDevuelve204SinCuerpo() throws Exception {
        mvc.perform(crearLista(listaSimple("Para borrar"))).andExpect(status().isCreated());
        mvc.perform(delete("/lists/{nombre}", "Para borrar").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get("/lists/{nombre}", "Para borrar").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteInexistenteDevuelve404() throws Exception {
        mvc.perform(delete("/lists/{nombre}", "Nunca creada").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void postConTextPlainDevuelve415() throws Exception {
        mvc.perform(post("/lists").with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.TEXT_PLAIN).content(listaSimple("Texto plano")))
                .andExpect(status().isUnsupportedMediaType());
    }
}
