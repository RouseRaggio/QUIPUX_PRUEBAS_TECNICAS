package com.prueba.playlist.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import tools.jackson.databind.json.JsonMapper;

/**
 * Seguridad de la API (DECISIONES.md §6 y ADR-06): HTTP Basic sin sesión, BCrypt, usuarios desde
 * {@link UsuariosProperties} y tres cadenas, cada una con su {@code securityMatcher} y su {@code @Order}.
 * Lo que no está permitido de forma explícita se rechaza con {@code denyAll()}.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(UsuariosProperties.class)
public class SecurityConfig {

    static final String ROL_ADMIN = "ADMIN";
    static final String ROL_USER = "USER";

    private final EntradaNoAutenticada entradaNoAutenticada;
    private final AccesoDenegado accesoDenegado;

    public SecurityConfig(JsonMapper jsonMapper) {
        RespuestaProblema respuesta = new RespuestaProblema(jsonMapper);
        this.entradaNoAutenticada = new EntradaNoAutenticada(respuesta);
        this.accesoDenegado = new AccesoDenegado(respuesta);
    }

    /** Static: se registra antes que cualquier otro bean, para fallar antes de crear el datasource (ver la clase). */
    @Bean
    static VariablesObligatorias variablesObligatorias() {
        return new VariablesObligatorias();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** La clave llega en texto plano por variable y se codifica con BCrypt al arrancar (limitación en §7). */
    @Bean
    UserDetailsService usuarios(UsuariosProperties propiedades, PasswordEncoder codificador) {
        return new InMemoryUserDetailsManager(
                User.withUsername(propiedades.admin().usuario())
                        .password(codificador.encode(propiedades.admin().clave()))
                        .roles(ROL_ADMIN)
                        .build(),
                User.withUsername(propiedades.lector().usuario())
                        .password(codificador.encode(propiedades.lector().clave()))
                        .roles(ROL_USER)
                        .build());
    }

    /**
     * Cadena 1: consola H2, solo en el perfil dev y solo si la consola está habilitada (sin la consola, el matcher
     * de PathRequest no encontraría su configuración y fallaría en cada petición). Exige ADMIN. Es la única cadena que
     * ignora CSRF (la consola envía formularios sin token) y la única que permite marcos del mismo origen.
     */
    @Bean
    @Order(1)
    @Profile("dev")
    @ConditionalOnBooleanProperty("spring.h2.console.enabled")
    SecurityFilterChain cadenaConsolaH2(HttpSecurity http) throws Exception {
        http.securityMatcher(PathRequest.toH2Console())
                .authorizeHttpRequests(a -> a.anyRequest().hasRole(ROL_ADMIN))
                .csrf(c -> c.ignoringRequestMatchers(PathRequest.toH2Console()))
                .headers(h -> h.frameOptions(f -> f.sameOrigin()));
        return comun(http);
    }

    /**
     * Cadena 2: la API. GET para USER y ADMIN; POST y DELETE solo ADMIN; cualquier otra combinación de método y ruta,
     * denyAll. CSRF desactivado solo aquí, por el argumento de ADR-06 (POST exige application/json, DELETE exige
     * pre-solicitud y no hay CORS configurado), no porque "no haya cookies".
     */
    @Bean
    @Order(2)
    SecurityFilterChain cadenaApi(HttpSecurity http) throws Exception {
        http.securityMatcher("/lists", "/lists/**")
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, "/lists", "/lists/*").hasAnyRole(ROL_USER, ROL_ADMIN)
                        .requestMatchers(HttpMethod.POST, "/lists").hasRole(ROL_ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/lists/*").hasRole(ROL_ADMIN)
                        .anyRequest().denyAll())
                .csrf(c -> c.disable());
        return comun(http);
    }

    /**
     * Cadena 3: todo lo demás. Solo el cascarón del front y /error son públicos (los datos exigen credenciales);
     * el resto, denyAll. CSRF sigue activo, pero el token se guarda en una cookie y no en la sesión (P7, G2): con el
     * repositorio por defecto, un POST sin token creaba un JSESSIONID aunque la política sea STATELESS. La cookie queda
     * HttpOnly (constructor por defecto, sin {@code withHttpOnlyFalse()}): ningún JavaScript necesita leer el token,
     * porque el front solo llama a /lists (cadena 2, sin CSRF).
     */
    @Bean
    @Order(3)
    SecurityFilterChain cadenaResto(HttpSecurity http) throws Exception {
        http.securityMatcher("/**")
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/", "/index.html", "/favicon.ico", "/assets/**", "/vendor/**", "/error",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                        .permitAll()
                        .anyRequest().denyAll())
                .csrf(c -> c.csrfTokenRepository(new CookieCsrfTokenRepository()));
        return comun(http);
    }

    /** Lo que comparten las tres cadenas: Basic, sin sesión y 401/403 en problem+json. */
    private SecurityFilterChain comun(HttpSecurity http) throws Exception {
        http.httpBasic(b -> b.authenticationEntryPoint(entradaNoAutenticada))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entradaNoAutenticada)
                        .accessDeniedHandler(accesoDenegado));
        return http.build();
    }
}
