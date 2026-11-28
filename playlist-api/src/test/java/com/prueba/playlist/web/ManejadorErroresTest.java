package com.prueba.playlist.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.prueba.playlist.security.SecurityConfig;
import com.prueba.playlist.service.ListaReproduccionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * S5 (T5b), H8: una excepcion inesperada se traduce en un 500 generico (DECISIONES.md §2.3 y §5). Slice aparte
 * porque un @SpringBootTest no puede forzar un fallo interno sin tocar el codigo de produccion.
 */
@WebMvcTest(ListaReproduccionController.class)
@ActiveProfiles("test")
@Import(SecurityConfig.class)
class ManejadorErroresTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ListaReproduccionService servicio;

    @Test
    void excepcionInesperadaDevuelve500GenericoSinTrazasNiNombresDeClase() throws Exception {
        when(servicio.obtener(anyString())).thenThrow(new IllegalStateException(
                "fallo interno: jdbc:h2:mem:secreto usuario=prueba_db en com.prueba.playlist.service.Interno"));

        MvcResult resultado = mvc.perform(get("/lists/{n}", "cualquiera")
                        .with(httpBasic("lector-test", "ficticia-lector-test")))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("Error interno del servidor"))
                .andExpect(jsonPath("$.instance").value("/lists/cualquiera"))
                .andExpect(jsonPath("$.errores").doesNotExist())
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andReturn();

        assertThat(resultado.getResponse().getContentAsString())
                .doesNotContain("IllegalStateException", "jdbc", "secreto", "prueba_db", "com.prueba",
                        "java.lang", "\tat ", "stackTrace", "Exception");
    }
}
