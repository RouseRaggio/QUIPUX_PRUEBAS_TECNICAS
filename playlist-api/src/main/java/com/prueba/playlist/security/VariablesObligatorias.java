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
 * Único control de arranque de las propiedades obligatorias de DECISIONES.md §7 (P6, G2). Corta el arranque antes de
 * crear ningún bean y distingue dos casos:
 * <ul>
 *   <li>la variable falta o está vacía. Al enlazar propiedades, Spring Boot deja como texto literal un
 *       {@code ${VARIABLE}} que no puede resolver; ese texto no está vacío, así que {@code @NotBlank} de
 *       {@link UsuariosProperties} no lo detecta. Si el valor es exactamente la referencia a su propia variable
 *       ({@code ${DB_URL}} para {@code spring.datasource.url}), la variable falta;</li>
 *   <li>el valor contiene <code>${</code> por otro motivo (placeholder sin resolver dentro del valor recibido, por
 *       ejemplo una variable que a su vez referencia otra que no existe).</li>
 * </ul>
 *
 * <p>Sin esta comprobación, sin {@code DB_URL} el arranque fallaba con un mensaje que no lo explica
 * ({@code 'url' must start with "jdbc"}), y nada impedía arrancar con una {@code DB_CLAVE} vacía (el riesgo señalado en
 * el Ej. 3). El mensaje nombra variables y propiedades, nunca valores.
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
        List<String> sinResolver = new ArrayList<>();
        OBLIGATORIAS.forEach((propiedad, variable) -> {
            String valor = binder.bind(propiedad, String.class).orElse(null);
            String nombre = variable + " (" + propiedad + ")";
            // Sin la variable, Boot enlaza el literal "${VARIABLE}" de application.properties: eso es "falta".
            if (!StringUtils.hasText(valor) || valor.equals("${" + variable + "}")) {
                faltan.add(nombre);
            } else if (valor.contains("${")) {
                sinResolver.add(nombre);
            }
        });
        if (faltan.isEmpty() && sinResolver.isEmpty()) {
            return;
        }
        List<String> partes = new ArrayList<>();
        if (!faltan.isEmpty()) {
            partes.add("Faltan variables de entorno obligatorias o están vacías: " + String.join(", ", faltan) + ".");
        }
        if (!sinResolver.isEmpty()) {
            partes.add("Estas variables contienen un placeholder sin resolver (\"${\"): "
                    + String.join(", ", sinResolver) + ".");
        }
        partes.add("Defínalas (DECISIONES.md §7) o, solo en local, arranque con --spring.profiles.active=dev.");
        throw new IllegalStateException(String.join(" ", partes));
    }
}
