package com.prueba.playlist.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * S5 (T5b), H7: el contrato JSON del PDF (DECISIONES.md §2.1): todos los campos, el orden de las propiedades, el
 * ejemplo literal (campos de cancion en "") y la Location codificada. El orden se comprueba sobre el texto de la
 * respuesta: jsonPath no lo ve porque un objeto JSON no tiene orden para el parser.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContratoJsonTest {

    private static final RequestPostProcessor ADMIN = httpBasic("admin-test", "ficticia-admin-test");

    @Autowired
    private MockMvc mvc;

    private static final String LISTA_COMPLETA = """
            {
              "nombre": "H7 contrato completo",
              "descripcion": "Lista de canciones de Spotify",
              "canciones": [
                {"genero": "Rock", "anno": "1999", "album": "B1", "artista": "A1", "titulo": "T1"},
                {"titulo": "T2", "artista": "A2", "album": "B2", "anno": "2001", "genero": "Pop"}
              ]
            }
            """;

    /** Ejemplo del PDF (p. 1-2) con la errata de la coma corregida (DECISIONES.md §2.1); nombre distinto. */
    private static final String EJEMPLO_PDF = """
            {
              "nombre": "H7 ejemplo del PDF",
              "descripcion": "Lista de canciones de Spotify",
              "canciones": [
                { "titulo": "", "artista": "", "album": "", "anno": "", "genero": "" },
                { "titulo": "", "artista": "", "album": "", "anno": "", "genero": "" }
              ]
            }
            """;

    private static void assertOrden(String texto, String... claves) {
        int anterior = -1;
        for (String clave : claves) {
            int posicion = texto.indexOf("\"" + clave + "\"", anterior + 1);
            assertThat(posicion).as("propiedad \"%s\" despues de la anterior en %s", clave, texto).isGreaterThan(anterior);
            anterior = posicion;
        }
    }

    @Test
    void laRespuestaDelPostTrae_todosLosCamposDelContratoYNingunOtro() throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(LISTA_COMPLETA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("H7 contrato completo"))
                .andExpect(jsonPath("$.descripcion").value("Lista de canciones de Spotify"))
                .andExpect(jsonPath("$.canciones", hasSize(2)))
                .andExpect(jsonPath("$.canciones[0].titulo").value("T1"))
                .andExpect(jsonPath("$.canciones[0].artista").value("A1"))
                .andExpect(jsonPath("$.canciones[0].album").value("B1"))
                .andExpect(jsonPath("$.canciones[0].anno").value("1999"))
                .andExpect(jsonPath("$.canciones[0].genero").value("Rock"))
                .andExpect(jsonPath("$.canciones[1].titulo").value("T2"))
                .andExpect(jsonPath("$.canciones[1].artista").value("A2"))
                .andExpect(jsonPath("$.canciones[1].album").value("B2"))
                .andExpect(jsonPath("$.canciones[1].anno").value("2001"))
                .andExpect(jsonPath("$.canciones[1].genero").value("Pop"))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.canciones[0].id").doesNotExist());
    }

    @Test
    void laRespuestaDelPostYDelGetRespetanElOrdenDeLasPropiedadesDelPdf() throws Exception {
        MvcResult creada = mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(LISTA_COMPLETA.replace("H7 contrato completo", "H7 orden de propiedades")))
                .andExpect(status().isCreated()).andReturn();
        MvcResult leida = mvc.perform(get("/lists/{n}", "H7 orden de propiedades").with(ADMIN))
                .andExpect(status().isOk()).andReturn();

        for (MvcResult r : new MvcResult[] {creada, leida}) {
            String texto = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
            // Lista: nombre, descripcion, canciones; y dentro de la primera cancion, el orden del PDF
            // aunque la peticion los enviara al reves.
            assertOrden(texto, "nombre", "descripcion", "canciones", "titulo", "artista", "album", "anno", "genero");
            // Y la segunda cancion repite el mismo orden despues de la primera.
            assertOrden(texto.substring(texto.indexOf("\"genero\"") + 1),
                    "titulo", "artista", "album", "anno", "genero");
        }
    }

    @Test
    void elJsonLiteralDelPdfConCamposDeCancionVaciosDevuelve201() throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(EJEMPLO_PDF))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("H7 ejemplo del PDF"))
                .andExpect(jsonPath("$.canciones", hasSize(2)))
                .andExpect(jsonPath("$.canciones[0].titulo").value(""))
                .andExpect(jsonPath("$.canciones[0].artista").value(""))
                .andExpect(jsonPath("$.canciones[0].album").value(""))
                .andExpect(jsonPath("$.canciones[0].anno").value(""))
                .andExpect(jsonPath("$.canciones[0].genero").value(""));

        mvc.perform(get("/lists/{n}", "H7 ejemplo del PDF").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canciones[1].genero").value(""));
    }

    @Test
    void sinDescripcionNiCancionesSeDevuelveNullYArrayVacio() throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"H7 minima\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descripcion").value((Object) null))
                .andExpect(jsonPath("$.canciones", hasSize(0)));
    }

    static Stream<Arguments> nombresConCaracteresDeUrl() {
        return Stream.of(
                Arguments.of("H7 ñandú", "%C3%B1"),
                Arguments.of("H7 pregunta?", "%3F"),
                Arguments.of("H7 numeral#", "%23"),
                Arguments.of("H7 mas+mas", "%2B"),
                Arguments.of("H7 ñ ? # + juntos", "%C3%B1"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nombresConCaracteresDeUrl")
    void laLocationEstaCodificadaYSeguirlaDevuelveLaLista(String nombre, String fragmentoEsperado) throws Exception {
        MvcResult creada = mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombre + "\",\"descripcion\":\"d\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        String location = creada.getResponse().getHeader("Location");
        assertThat(location).startsWith("http://localhost/lists/").contains(fragmentoEsperado);
        // Los caracteres reservados de la URL no deben aparecer sin codificar en el segmento del nombre.
        String segmento = location.substring("http://localhost/lists/".length());
        assertThat(segmento).doesNotContain("?", "#", "+", " ", "ñ");

        mvc.perform(get(URI.create(location)).with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value(nombre));
    }
}
