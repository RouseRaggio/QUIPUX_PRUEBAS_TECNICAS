package com.prueba.playlist.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * S5 (T5b), huecos H1, H5 (duplicado ordinario) y H8 de docs/ai-evidencia/huecos.md. Contexto completo y seguridad
 * real: credenciales de application-test.properties con httpBasic(...), sin @WithMockUser. Los tests de autorizacion
 * por rol (H2) y del ciclo DELETE (H3) los escribe Rouse en AutorizacionYCicloDeVidaTest.
 * Cada test usa un nombre de lista propio: todos comparten el contexto y la base H2 en memoria.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ListasApiIntegrationTest {

    private static final String DESAFIO = "Basic realm=\"playlist-api\"";
    private static final RequestPostProcessor ADMIN = httpBasic("admin-test", "ficticia-admin-test");

    @Autowired
    private MockMvc mvc;

    private static String listaSimple(String nombre) {
        return "{\"nombre\":\"" + nombre + "\",\"descripcion\":\"d\",\"canciones\":[]}";
    }

    // ---- H1: 401 -------------------------------------------------------------------------------------------------

    @Test
    void sinCredencialesDevuelve401ProblemJsonConDesafioBasic() throws Exception {
        mvc.perform(get("/lists"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string("WWW-Authenticate", DESAFIO))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.instance").value("/lists"));
    }

    @Test
    void postSinCredencialesDevuelve401YNoCreaNada() throws Exception {
        mvc.perform(post("/lists").contentType(MediaType.APPLICATION_JSON)
                        .content(listaSimple("H1 sin credenciales")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", DESAFIO));

        mvc.perform(get("/lists/{n}", "H1 sin credenciales").with(ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void credencialesInvalidasDevuelven401ProblemJsonConDesafioBasic() throws Exception {
        mvc.perform(get("/lists").with(httpBasic("admin-test", "clave-equivocada")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string("WWW-Authenticate", DESAFIO))
                .andExpect(jsonPath("$.status").value(401));

        mvc.perform(get("/lists").with(httpBasic("no-existe", "ficticia-admin-test")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", DESAFIO));
    }

    @Test
    void conXRequestedWithDevuelve401SinDesafioParaQueElNavegadorNoAbraSuVentana() throws Exception {
        mvc.perform(get("/lists").header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.status").value(401));
    }

    // ---- H5 (ordinario): duplicado de punta a punta ---------------------------------------------------------------

    @Test
    void postDuplicadoDevuelve409ProblemJsonYNoSobrescribe() throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"H5 duplicada\",\"descripcion\":\"original\"}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"H5 duplicada\",\"descripcion\":\"intruso\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("Ya existe una lista con el nombre 'H5 duplicada'"))
                .andExpect(jsonPath("$.instance").value("/lists"));

        mvc.perform(get("/lists/{n}", "H5 duplicada").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descripcion").value("original"));
    }

    @Test
    void elNombreEsSensibleAMayusculas() throws Exception {
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(listaSimple("H5 Mayusculas")))
                .andExpect(status().isCreated());
        mvc.perform(post("/lists").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(listaSimple("h5 mayusculas")))
                .andExpect(status().isCreated());
    }

    // ---- H8: errores en problem+json -----------------------------------------------------------------------------

    @Test
    void nombreNuloDevuelve400ConErroresNombre() throws Exception {
        mvc.perform(post("/lists").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":null,\"descripcion\":\"sin nombre\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("La petición tiene campos inválidos"))
                .andExpect(jsonPath("$.instance").value("/lists"))
                .andExpect(jsonPath("$.errores.nombre").value("no debe estar vacío"));
    }

    @Test
    void jsonMalFormadoDevuelve400SinDetallesDelParser() throws Exception {
        MvcResult resultado = mvc.perform(post("/lists").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"roto\", \"canciones\": [ {"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("El cuerpo de la petición no es un JSON válido"))
                .andReturn();

        String cuerpo = resultado.getResponse().getContentAsString();
        assertThat(cuerpo)
                .doesNotContain("Unexpected", "end-of-input", "JsonParse", "tools.jackson", "com.fasterxml",
                        "line:", "column", "Exception", "roto");
    }

    @Test
    void contentTypeTextPlainDevuelve415ProblemJson() throws Exception {
        mvc.perform(post("/lists").with(ADMIN)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(listaSimple("H8 texto plano")))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(415));

        mvc.perform(get("/lists/{n}", "H8 texto plano").with(ADMIN))
                .andExpect(status().isNotFound());
    }
}
