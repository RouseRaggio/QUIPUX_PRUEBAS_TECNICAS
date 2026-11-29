# Ejercicio 3 — Respuesta independiente de la IA (cruda)

| Campo | Valor |
| --- | --- |
| Prompt (literal del PDF) | ¿Cómo conecto mi API de Spring Boot a la base de datos H2 y cómo configuro las credenciales? |
| Asistente y modelo | Claude, modelo Claude Opus 5.5 (según Rouse, AI-LOG) |
| Fecha | 28-nov-2026 (registrada por Rouse con la fecha del encabezado del AI-LOG) |
| Contexto | Conversación nueva, sin el proyecto ni archivos adjuntos (según Rouse) |
| Edición | Ninguna: la respuesta se pegó tal cual la entregó Rouse el 28-nov-2026 |

Contraste: `ej3-respuesta-con-contexto.md` es la respuesta que dio una sesión de Claude Code abierta dentro de este
repositorio. Reproducía las decisiones del propio proyecto, así que no sirve como respuesta "cruda".

---

Te explico cómo hacerlo con un ejemplo completo. Hay un cambio importante si usas **Spring Boot 4**, así que lo marco aparte.

## 1. Dependencias (Maven)

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>

<!-- Solo en Spring Boot 4.x, si quieres la consola web -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-h2console</artifactId>
</dependency>
```

Esto es lo que cambió: en Spring Boot 4 el código de autoconfiguración vive en módulos separados, así que ya no basta con tener el driver de H2 en el classpath. También necesitas el módulo de autoconfiguración de la consola. Si no lo agregas, `/h2-console` te devuelve un 404 sin ningún error que te dé una pista. En Spring Boot 3.x no hace falta ese tercer bloque.

## 2. Configuración en `application.properties`

```properties
# --- Conexión ---
spring.datasource.url=jdbc:h2:mem:unigestdb;DB_CLOSE_DELAY=-1
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=${DB_USER:sa}
spring.datasource.password=${DB_PASSWORD:}

# --- JPA / Hibernate ---
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# --- Consola web ---
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
spring.h2.console.settings.web-allow-others=false
```

| Propiedad | Para qué sirve | Valor típico |
|---|---|---|
| `spring.datasource.url` | Modo y nombre de la BD | `jdbc:h2:mem:...` (memoria) o `jdbc:h2:file:./data/db` (disco) |
| `spring.datasource.username` | Usuario | `sa` por defecto |
| `spring.datasource.password` | Contraseña | Vacía por defecto |
| `spring.jpa.hibernate.ddl-auto` | Cómo se generan las tablas | `create-drop`, `update`, `validate`, `none` |
| `spring.h2.console.enabled` | Activa la UI web | `true` solo en desarrollo |
| `spring.h2.console.settings.web-allow-others` | Permite acceder a la consola desde otras máquinas | Déjalo en `false` |

## 3. Credenciales

**H2 crea el usuario la primera vez que se conecta.** El `username` y el `password` que pongas en la primera conexión quedan como credenciales de esa base:

- **En memoria (`mem:`):** la BD se crea de nuevo en cada arranque, así que puedes cambiar las credenciales cuando quieras.
- **En archivo (`file:`):** las credenciales quedan guardadas en el archivo `.mv.db`. Si después las cambias en el properties te va a salir `Wrong user name or password`. Para arreglarlo, borra el archivo o conéctate con las credenciales originales.

**No escribas la contraseña directamente en el properties.** La sintaxis `${DB_PASSWORD:}` lee una variable de entorno y usa un valor por defecto si no existe:

```bash
# Linux/macOS
export DB_USER=admin
export DB_PASSWORD=MiClaveSegura
./mvnw spring-boot:run

# Windows (PowerShell)
$env:DB_USER="admin"; $env:DB_PASSWORD="MiClaveSegura"; ./mvnw spring-boot:run
```

También puedes separar la configuración por perfiles: `application-dev.properties` con H2 y `application-prod.properties` con PostgreSQL o MySQL, y activarlos con `spring.profiles.active=dev`.

## 4. Entrar a la consola

1. Arranca la app y abre `http://localhost:8080/h2-console`.
2. En **JDBC URL** pon exactamente la misma URL del properties (`jdbc:h2:mem:unigestdb`). Este es el error más común: la consola trae `jdbc:h2:~/test` por defecto, y con eso abres una base distinta que está vacía.
3. Escribe el usuario y la contraseña y haz clic en **Connect**.

## 5. Si usas Spring Security

Spring Security bloquea la consola porque la consola usa frames y peticiones POST sin token CSRF. Para habilitarla solo en desarrollo:

```java
@Bean
@Profile("dev")
SecurityFilterChain h2ConsoleChain(HttpSecurity http) throws Exception {
    http.securityMatcher("/h2-console/**")
        .authorizeHttpRequests(a -> a.anyRequest().permitAll())
        .csrf(c -> c.disable())
        .headers(h -> h.frameOptions(f -> f.sameOrigin()));
    return http.build();
}
```
