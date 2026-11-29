package com.prueba.playlist.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentación OpenAPI (D1, DECISIONES.md §10). Solo describe el contrato existente: no cambia rutas, códigos ni
 * comportamiento. El documento y Swagger UI son públicos (cadena 3 de SecurityConfig); ejecutar una operación desde
 * "Try it out" sigue exigiendo Basic, porque /lists lo valida la cadena 2.
 */
@Configuration
public class OpenApiConfig {

    static final String ESQUEMA_BASIC = "basicAuth";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de listas de reproducción")
                        .version("0.0.1")
                        .description("CRUD parcial de listas de reproducción (/lists). Autenticación HTTP Basic: "
                                + "GET para USER o ADMIN; POST y DELETE solo ADMIN. Los errores usan "
                                + "application/problem+json."))
                .components(new Components().addSecuritySchemes(ESQUEMA_BASIC,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")
                                .description("HTTP Basic. Credenciales de demostración del perfil dev en application-dev.properties.")));
    }

    /** Aplica basicAuth a las operaciones de /lists, documenta sus códigos y agrega el ejemplo del contrato. */
    @Bean
    OpenApiCustomizer contratoListas() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((ruta, item) -> {
                if (!ruta.startsWith("/lists")) {
                    return;
                }
                documentar(item.getGet(), ruta, "200", "401", "403", "404");
                documentar(item.getPost(), ruta, "201", "400", "401", "403", "409", "415");
                documentar(item.getDelete(), ruta, "204", "401", "403", "404");
            });
        };
    }

    private static void documentar(Operation operacion, String ruta, String... codigos) {
        if (operacion == null) {
            return;
        }
        operacion.addSecurityItem(new SecurityRequirement().addList(ESQUEMA_BASIC));
        if (operacion.getResponses() == null) {
            operacion.setResponses(new ApiResponses());
        }
        boolean coleccion = "/lists".equals(ruta);
        for (String codigo : codigos) {
            // Solo los códigos que aplican a la operación; el 404 no existe en GET /lists (devuelve []).
            if (coleccion && "404".equals(codigo)) {
                continue;
            }
            operacion.getResponses().computeIfAbsent(codigo, c -> new ApiResponse().description(descripcion(c)));
        }
        if (operacion.getRequestBody() != null && operacion.getRequestBody().getContent() != null) {
            MediaType json = operacion.getRequestBody().getContent().get("application/json");
            if (json != null) {
                json.addExamples("pdf", new Example().summary("Ejemplo del contrato (PDF)").value(ejemploLista()));
            }
        }
    }

    private static String descripcion(String codigo) {
        return switch (codigo) {
            case "200" -> "OK";
            case "201" -> "Creada; la cabecera Location apunta a /lists/{nombre} (codificada)";
            case "204" -> "Eliminada, sin cuerpo";
            case "400" -> "Nombre inválido o cuerpo mal formado (problem+json, con el mapa errores si es validación)";
            case "401" -> "Sin credenciales o credenciales inválidas (problem+json)";
            case "403" -> "Rol insuficiente (problem+json)";
            case "404" -> "La lista no existe (problem+json)";
            case "409" -> "Ya existe una lista con ese nombre (problem+json)";
            case "415" -> "El Content-Type no es application/json (problem+json)";
            default -> codigo;
        };
    }

    /** JSON del PDF (DECISIONES.md §2.1), con el orden de campos del contrato. */
    private static Map<String, Object> ejemploLista() {
        Map<String, Object> cancion = new LinkedHashMap<>();
        cancion.put("titulo", "");
        cancion.put("artista", "");
        cancion.put("album", "");
        cancion.put("anno", "");
        cancion.put("genero", "");
        Map<String, Object> lista = new LinkedHashMap<>();
        lista.put("nombre", "Lista 1");
        lista.put("descripcion", "Lista de canciones de Spotify");
        lista.put("canciones", List.of(cancion));
        return lista;
    }
}
