package com.prueba.playlist.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Usuarios de la API (DECISIONES.md §7). Llegan por variables de entorno ({@code APP_SEGURIDAD_*}); el perfil base no
 * tiene valores por defecto.
 *
 * <p>El control de arranque lo hace {@link VariablesObligatorias}, antes de crear ningún bean: detecta tanto las
 * variables que faltan o están vacías como los placeholders sin resolver ({@code ${...}}), que Spring Boot enlaza como
 * texto literal y que {@code @NotBlank} no ve. {@code @NotBlank} queda aquí como contrato del propio registro, por si
 * alguna vez se construye sin pasar por ese control (P6, G2).
 */
@Validated
@ConfigurationProperties("app.seguridad")
public record UsuariosProperties(@NotNull @Valid Usuario admin, @NotNull @Valid Usuario lector) {

    public record Usuario(@NotBlank String usuario, @NotBlank String clave) {

        /** La clave nunca aparece en registros ni en mensajes de error. */
        @Override
        public String toString() {
            return "Usuario[usuario=" + usuario + ", clave=****]";
        }
    }
}
