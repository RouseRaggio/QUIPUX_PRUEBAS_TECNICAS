package com.prueba.playlist.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.json.JsonMapper;

/**
 * S5 (T5b), H6: validacion del nombre (DECISIONES.md §2.1 y ADR-05) y del elemento nulo de canciones (P5), de punta
 * a punta con la seguridad real. El JSON se construye con Jackson para que los caracteres de control y las barras
 * lleguen tal cual y no dependan de un escape manual.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ValidacionListaTest {

    private static final RequestPostProcessor ADMIN = httpBasic("admin-test", "ficticia-admin-test");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper json;

    static Stream<Arguments> nombresInvalidos() {
        return Stream.of(
                Arguments.of("vacio", ""),
                Arguments.of("solo espacios", "  "),
                Arguments.of("barra /", "a/b"),
                Arguments.of("barra invertida", "a\\b"),
                Arguments.of("porcentaje", "100%"),
                Arguments.of("punto y coma", "a;b"),
                Arguments.of("control BEL", "a\u0007b"),
                Arguments.of("control tabulador", "a\tb"),
                Arguments.of("control salto de linea", "a\nb"),
                Arguments.of("separador de linea U+2028", "a b"),
                Arguments.of("separador de parrafo U+2029", "a b"),
                Arguments.of("punto", "."),
                Arguments.of("dos puntos", ".."),
                Arguments.of("101 caracteres", "a".repeat(101)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nombresInvalidos")
    void nombreInvalidoDevuelve400ConErroresNombre(String descripcion, String nombre) throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nombre", nombre))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores.nombre").isNotEmpty());
    }

    static Stream<Arguments> nombresValidos() {
        return Stream.of(
                Arguments.of("100 caracteres exactos", "b".repeat(100)),
                Arguments.of("enie, tildes y espacios", "Canción de cuna ñandú  año"),
                Arguments.of("punto dentro del nombre", "v1.2 final"),
                Arguments.of("tres puntos", "..."));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nombresValidos")
    void nombreValidoLimiteDevuelve201(String descripcion, String nombre) throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nombre", nombre))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value(nombre));
    }

    @Test
    void cancionNulaDentroDeCancionesDevuelve400ConElIndice() throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"H6 cancion nula\",\"canciones\":[null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores['canciones[0]']").value("no debe ser nulo"));
    }

    @Test
    void cancionNulaEnLaSegundaPosicionSeInformaConSuPropioIndice() throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"H6 cancion nula 2\",\"canciones\":[{\"titulo\":\"ok\"},null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores['canciones[1]']").value("no debe ser nulo"))
                .andExpect(jsonPath("$.errores['canciones[0]']").doesNotExist());
    }
}
