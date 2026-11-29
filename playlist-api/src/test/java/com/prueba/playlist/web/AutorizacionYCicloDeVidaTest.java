package com.prueba.playlist.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Ej. 2, huecos H2 (autorización por roles) y H3 (ciclo de vida del DELETE). Rouse eligió estos escenarios por su
 * riesgo (docs/ai-evidencia/huecos.md); el código lo escribió el orquestador (IA) a pedido de Rouse y así constará en el
 * AI-LOG. Seguridad real: HTTP Basic con las credenciales ficticias de application-test.properties.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AutorizacionYCicloDeVidaTest {

    private static final RequestPostProcessor ADMIN = httpBasic("admin-test", "ficticia-admin-test");
    private static final RequestPostProcessor LECTOR = httpBasic("lector-test", "ficticia-lector-test");

    @Autowired
    private MockMvc mvc;

    private void crearComoAdmin(String nombre) throws Exception {
        mvc.perform(post("/lists").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"%s\", \"descripcion\": \"d\", \"canciones\": []}".formatted(nombre)))
                .andExpect(status().isCreated());
    }

    // ---------- H2: autorización por roles ----------

    @Test
    void lectorNoPuedeCrearLista() throws Exception {
        mvc.perform(post("/lists").with(LECTOR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"H2 creada por lector\", \"canciones\": []}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        // El 403 no debe tener efectos: la lista no existe.
        mvc.perform(get("/lists/{nombre}", "H2 creada por lector").with(ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void lectorNoPuedeBorrarLista() throws Exception {
        crearComoAdmin("H2 protegida");

        mvc.perform(delete("/lists/{nombre}", "H2 protegida").with(LECTOR))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        // Sigue existiendo.
        mvc.perform(get("/lists/{nombre}", "H2 protegida").with(LECTOR))
                .andExpect(status().isOk());
    }

    @Test
    void lectorPuedeLeer() throws Exception {
        crearComoAdmin("H2 legible");

        mvc.perform(get("/lists").with(LECTOR))
                .andExpect(status().isOk());
        mvc.perform(get("/lists/{nombre}", "H2 legible").with(LECTOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("H2 legible"));
    }

    // ---------- H3: ciclo de vida del DELETE ----------

    @Test
    void borrarDevuelve204YLuegoLaListaYaNoExiste() throws Exception {
        crearComoAdmin("H3 ciclo");

        mvc.perform(delete("/lists/{nombre}", "H3 ciclo").with(ADMIN))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mvc.perform(get("/lists/{nombre}", "H3 ciclo").with(ADMIN))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/lists/{nombre}", "H3 ciclo").with(ADMIN))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
