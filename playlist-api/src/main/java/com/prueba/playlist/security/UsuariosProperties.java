package com.prueba.playlist.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Usuarios de la API (DECISIONES.md §7). Llegan por variables de entorno ({@code APP_SEGURIDAD_*}); el perfil base no
 * tiene valores por defecto, así que si falta alguno, o llega vacío, la aplicación no arranca.
 *
 * <p>El {@code @Pattern} cubre un caso que {@code @NotBlank} no ve: al enlazar {@code @ConfigurationProperties}, Spring
 * Boot deja sin resolver (como texto literal) un {@code ${VARIABLE}} cuya variable no existe, y ese texto no está vacío.
 */
@Validated
@ConfigurationProperties("app.seguridad")
public record UsuariosProperties(@NotNull @Valid Usuario admin, @NotNull @Valid Usuario lector) {

    private static final String SIN_PLACEHOLDER = "^(?!.*\\$\\{).*$";
    private static final String MENSAJE_PLACEHOLDER = "variable de entorno no definida (placeholder sin resolver)";

    public record Usuario(
            @NotBlank @Pattern(regexp = SIN_PLACEHOLDER, message = MENSAJE_PLACEHOLDER) String usuario,
            @NotBlank @Pattern(regexp = SIN_PLACEHOLDER, message = MENSAJE_PLACEHOLDER) String clave) {

        /** La clave nunca aparece en registros ni en mensajes de error. */
        @Override
        public String toString() {
            return "Usuario[usuario=" + usuario + ", clave=****]";
        }
    }
}
