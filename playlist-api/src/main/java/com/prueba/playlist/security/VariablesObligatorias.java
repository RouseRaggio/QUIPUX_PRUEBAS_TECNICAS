package com.prueba.playlist.security;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/**
 * Corta el arranque, antes de crear ningún bean, si falta o está vacía alguna de las propiedades de DECISIONES.md §7,
 * y nombra las variables de entorno que faltan.
 *
 * <p>Por qué hace falta además de {@code @Validated} en {@link UsuariosProperties}: al enlazar propiedades, Spring Boot
 * deja como texto literal un {@code ${VARIABLE}} sin resolver. Sin esta comprobación, sin {@code DB_URL} el arranque
 * fallaba con un mensaje que no lo explica ({@code 'url' must start with "jdbc"}), y nada impedía arrancar con una
 * {@code DB_CLAVE} vacía (el riesgo señalado en el Ej. 3). El mensaje nombra variables, nunca valores.
 */
final class VariablesObligatorias implements BeanFactoryPostProcessor, EnvironmentAware {

    /** Propiedad → variable de entorno que la alimenta en el perfil base (DECISIONES.md §7). */
    private static final Map<String, String> OBLIGATORIAS = new LinkedHashMap<>();

    static {
        OBLIGATORIAS.put("spring.datasource.url", "DB_URL");
        OBLIGATORIAS.put("spring.datasource.username", "DB_USUARIO");
        OBLIGATORIAS.put("spring.datasource.password", "DB_CLAVE");
        OBLIGATORIAS.put("app.seguridad.admin.usuario", "APP_SEGURIDAD_ADMIN_USUARIO");
        OBLIGATORIAS.put("app.seguridad.admin.clave", "APP_SEGURIDAD_ADMIN_CLAVE");
        OBLIGATORIAS.put("app.seguridad.lector.usuario", "APP_SEGURIDAD_LECTOR_USUARIO");
        OBLIGATORIAS.put("app.seguridad.lector.clave", "APP_SEGURIDAD_LECTOR_CLAVE");
    }

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        Binder binder = Binder.get(environment);
        List<String> faltan = new ArrayList<>();
        OBLIGATORIAS.forEach((propiedad, variable) -> {
            String valor = binder.bind(propiedad, String.class).orElse(null);
            if (!StringUtils.hasText(valor) || valor.contains("${")) {
                faltan.add(variable + " (" + propiedad + ")");
            }
        });
        if (!faltan.isEmpty()) {
            throw new IllegalStateException("Faltan variables de entorno obligatorias o están vacías: "
                    + String.join(", ", faltan)
                    + ". Defínalas (DECISIONES.md §7) o, solo en local, arranque con --spring.profiles.active=dev.");
        }
    }
}
