# Evidencia del agente seguridad (T3, etapa 4)

Fecha: 28-nov-2026. Entorno: Windows 11, PowerShell 5.1, JDK 21.0.9 (`C:\Program Files\Java\jdk-21\bin\java.exe`),
Maven Wrapper `.\mvnw.cmd` desde `playlist-api`. Sin commits (lo pidió el orquestador).

## 1. Prompt recibido (literal)

Instrucciones del agente:

```text
Eres el agente seguridad. Trabajas solo en los archivos de la tarea T3 de docs/PLAN-TAREAS.md y sigues
docs/DECISIONES.md §1.1, §6 y §7. Lees docs/ai-evidencia/ej3-respuesta.md para aplicar sus correcciones.

Reglas:
- No cambies el contrato REST (rutas, campos, códigos de éxito).
- Nada de `permitAll` fuera de lo listado en DECISIONES.md §6; `denyAll()` por defecto.
- Tres cadenas con `securityMatcher` y `@Order` (DECISIONES.md §6). Nada de `csrf().disable()` ni
  `frameOptions().disable()` globales: CSRF solo se desactiva en la cadena de `/lists/**` y frameOptions solo se relaja
  (sameOrigin) en la cadena de la consola H2 del perfil dev.
- Adapta los tests de T2 a la seguridad real y agrega `@ActiveProfiles("test")` a todo test que levante contexto
  (PLAN-TAREAS.md, notas para T3).
- Ningún secreto en el perfil base: solo `${VARIABLE}` sin valor por defecto. Valores de demo solo en
  application-dev.properties, marcados `# SOLO LOCAL`.
- No afirmes que algo funciona sin ejecutarlo; pega la salida real de curl y del arranque fallido.
- No silencies excepciones.

Al terminar: guarda tu prompt y tu propuesta (con alternativas descartadas) en docs/ai-evidencia/seguridad.md y
devuelve un informe con archivos tocados, comandos ejecutados, salida real y limitaciones.
```

Mensaje del orquestador:

```text
Tarea T3 (etapa 4). Repositorio C:\Users\User\Downloads\QUIPUX (Windows 11, PowerShell; JDK 21; usa .\mvnw.cmd desde playlist-api). Lee completos docs/DECISIONES.md (§1.1, §2, §6, §7, §8, ADR-06, ADR-08), docs/PLAN-TAREAS.md (fila T3 y "Notas para T3") y docs/ai-evidencia/ej3-respuesta.md antes de escribir nada. La API (T2) está terminada y commiteada: 13 tests en verde.

Prompt de la tarea:
Aplica docs/DECISIONES.md §6 y §7 y las correcciones del análisis de docs/ai-evidencia/ej3-respuesta.md: Basic sin sesión; USER lee y ADMIN crea y borra; denyAll por defecto; BCrypt; usuarios desde variables de entorno validados con @Validated (la app no arranca sin ellos); credenciales del datasource por variables; perfil dev con valores de demo marcados SOLO LOCAL; consola H2 solo en dev con su propia SecurityFilterChain. 401 y 403 en problem+json; sin WWW-Authenticate si llega X-Requested-With. No cambies el contrato. Verifica 401, 403 y 201 con curl, y que la app falla al arrancar sin variables (pega el mensaje de error).

Riesgos de la respuesta de la IA del Ej. 3 que tu configuración NO debe repetir (el análisis completo lo escribe Rouse después):
- `${DB_USER:sa}` / `${DB_PASSWORD:}` con valores por defecto → arranque silencioso con contraseña vacía. Aquí: placeholders SIN valor por defecto en el perfil base.
- `spring.h2.console.enabled=true` en el archivo base → aquí solo en application-dev.properties.
- `ddl-auto=update` y `show-sql=true` → aquí create-drop (ya está) y sin show-sql.
- Cadena de la consola con `permitAll()` → aquí `hasRole("ADMIN")` (cadena 1, solo perfil dev, CSRF ignorado y frameOptions sameOrigin SOLO en esa cadena).

Precisiones del orquestador:
1. Archivos permitidos: src/main/java/com/prueba/playlist/security/** (SecurityConfig, UsuariosProperties, manejadores 401/403), src/main/resources/application.properties, src/main/resources/application-dev.properties (nuevo), src/test/resources/application-test.properties (nuevo), y en los tests existentes SOLO las líneas de autenticación/perfil: ApiContratoVerificacionTest (pasar de user()+csrf() a @ActiveProfiles("test") + httpBasic(...) con las credenciales de application-test.properties; la cadena de la API no usa CSRF) y PlaylistApiApplicationTests (@ActiveProfiles("test")). Más docs/ai-evidencia/seguridad.md. Nada más.
2. Tres SecurityFilterChain con securityMatcher y @Order según §6. Ningún permitAll fuera de la lista de §6 (las rutas de Swagger NO: son de D1, después de G3). La cadena 3 deja CSRF activo.
3. Contraseñas demo del perfil dev: valores claramente de demostración, en application-dev.properties con el comentario "# SOLO LOCAL — no usar fuera de este equipo". En test, valores ficticios distintos.
4. Mantén los 13 tests en verde con .\mvnw.cmd -B clean verify. Si algún test de contrato cambia de resultado por la seguridad, repórtalo; no cambies aserciones del contrato.
5. Verificación de ejecución (pega salidas reales; donde aparezca una contraseña en un comando, escribe <clave> en tu informe):
   a) Arranque SIN perfil y SIN variables: debe fallar; pega el mensaje que lo explica.
   b) Arranque con perfil dev (java -jar target\playlist-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev, usando "C:\Program Files\Java\jdk-21\bin\java.exe" directamente: el java.exe del PATH es un lanzador de Oracle que deja la JVM hija viva al matarlo).
   c) curl.exe -i: GET /lists sin credenciales → 401 problem+json con WWW-Authenticate; lo mismo con -H "X-Requested-With: XMLHttpRequest" → 401 sin WWW-Authenticate; lector POST → 403 problem+json; admin POST → 201 + Location; lector GET → 200; admin DELETE → 204; GET /h2-console con lector → 403 y con admin → 200 (en dev).
   d) Arranque con variables de entorno y sin perfil dev: GET /h2-console con admin → 401/403/404 (no accesible).
   e) Al terminar cada arranque, detén el proceso por el PID que escucha en 8080 y confirma que el puerto quedó libre.
6. Búsqueda de secretos: busca (Select-String/rg) contraseñas, "password", "clave", "secret" en src/main fuera de application-dev.properties y en el historial no hace falta; pega el resultado.
7. Sigue §1.1 de Boot 4: si un import (p. ej. PathRequest para la consola H2) no compila, búscalo en los jars de ~/.m2; no adivines.
8. No hagas commits. No agregues dependencias.

Al terminar escribe docs/ai-evidencia/seguridad.md (prompt literal + propuesta + alternativas descartadas) y devuelve el informe: archivos tocados, comandos exactos, salidas reales (build, arranque fallido, curl), resultado de la búsqueda de secretos y limitaciones.
```

## 2. Propuesta aplicada

Paquete `com.prueba.playlist.security`:

| Clase | Qué hace |
| --- | --- |
| `SecurityConfig` | `@EnableWebSecurity` + `@EnableConfigurationProperties(UsuariosProperties.class)`. BCrypt, `InMemoryUserDetailsManager` (admin → `ADMIN`, lector → `USER`) y tres `SecurityFilterChain`. |
| `UsuariosProperties` | `record` `@ConfigurationProperties("app.seguridad")` + `@Validated`; cada campo `@NotBlank` y `@Pattern` que rechaza un `${...}` sin resolver. `toString()` enmascara la clave. |
| `VariablesObligatorias` | `BeanFactoryPostProcessor` (registrado con un `@Bean static`): antes de crear ningún bean comprueba las 7 propiedades de §7 y, si alguna falta o está vacía, corta el arranque con un mensaje que nombra las variables (nunca valores). |
| `EntradaNoAutenticada` | `AuthenticationEntryPoint`: 401 `problem+json`; `WWW-Authenticate: Basic realm="playlist-api"` salvo si llega `X-Requested-With: XMLHttpRequest`. |
| `AccesoDenegado` | `AccessDeniedHandler`: 403 `problem+json`. |
| `RespuestaProblema` | Escribe el `ProblemDetail` (title, status, detail, instance) con el `JsonMapper` de Boot 4, que ya trae el mixin de `ProblemDetail`. |

Cadenas (DECISIONES.md §6):

| `@Order` | `securityMatcher` | Reglas | CSRF | Cabeceras |
| --- | --- | --- | --- | --- |
| 1 (`@Profile("dev")` + `@ConditionalOnBooleanProperty("spring.h2.console.enabled")`) | `PathRequest.toH2Console()` | `anyRequest().hasRole("ADMIN")` | `ignoringRequestMatchers(PathRequest.toH2Console())` | `frameOptions.sameOrigin()` |
| 2 | `/lists`, `/lists/**` | `GET /lists`, `GET /lists/*` → `USER`/`ADMIN`; `POST /lists` → `ADMIN`; `DELETE /lists/*` → `ADMIN`; resto → `denyAll()` | `disable()` (solo aquí, ADR-06) | por defecto (`DENY`) |
| 3 | `/**` | `/`, `/index.html`, `/favicon.ico`, `/assets/**`, `/vendor/**`, `/error` → `permitAll`; resto → `denyAll()` | activo (por defecto) | por defecto |

Las tres: `httpBasic` con el entry point propio, `SessionCreationPolicy.STATELESS` y `exceptionHandling` con los
manejadores propios.

Propiedades:
- `application.properties`: `spring.datasource.url=${DB_URL}`, `.username=${DB_USUARIO}`, `.password=${DB_CLAVE}`,
  `app.seguridad.*=${APP_SEGURIDAD_*}`, todos sin valor por defecto; advertencia de que `DB_URL` es para H2 en
  memoria (create-drop); `spring.h2.console.enabled=false`; sin `show-sql`.
- `application-dev.properties` (nuevo): valores de demostración, cada uno con `# SOLO LOCAL — no usar fuera de este
  equipo`; consola H2 habilitada en `/h2-console` con `web-allow-others=false`.
- `src/test/resources/application-test.properties` (nuevo): valores ficticios distintos; URL
  `jdbc:h2:mem:playlist-test-${random.uuid}` para que cada contexto de pruebas tenga su base (el create-drop de un
  contexto no borra las tablas de otro que siga en la caché).

Tests: en `ApiContratoVerificacionTest` solo se cambiaron las líneas de autenticación/perfil
(`user("admin").roles("ADMIN")` + `csrf()` → `httpBasic("admin-test", <clave de test>)` y `@ActiveProfiles("test")`, más
el Javadoc que lo explicaba); `PlaylistApiApplicationTests` lleva `@ActiveProfiles("test")`. Ninguna aserción cambió.
No hizo falta `@Import(SecurityConfig.class)`: con `@SpringBootTest` el escaneo de componentes ya la carga (el
`@Import` es para los slices `@WebMvcTest` de T4).

Imports de Boot 4 verificados en `~/.m2` (§1.1), no copiados de ejemplos:
- `org.springframework.boot.security.autoconfigure.web.servlet.PathRequest` (jar `spring-boot-security-4.1.3`).
- `org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty` (`spring-boot-autoconfigure-4.1.3`).
- `tools.jackson.databind.json.JsonMapper`: bean `jacksonJsonMapper` de `JacksonAutoConfiguration`, con
  `ProblemDetailJsonMapperBuilderCustomizer` (`spring-boot-jackson-4.1.3`).

## 3. Hallazgo durante la verificación: `@NotBlank` no basta

Primera ejecución sin variables (antes de `VariablesObligatorias`): el arranque falló, pero por un motivo que no lo
explica:

```text
Caused by: java.lang.IllegalArgumentException: 'url' must start with "jdbc"
	at org.springframework.boot.jdbc.DatabaseDriver.fromJdbcUrl(DatabaseDriver.java:304) ~[spring-boot-jdbc-4.1.3.jar!/:4.1.3]
```

Causa: al enlazar `@ConfigurationProperties`, Boot deja un `${VARIABLE}` sin resolver como texto literal. Para
comprobar el efecto en los usuarios, se quitó el `@Pattern` un momento (solo `@NotBlank`), se recompiló y se arrancó
con las variables `DB_*` y sin las `APP_SEGURIDAD_*`. La app **arrancó** y aceptó como credenciales de ADMIN el texto
literal del archivo de configuración:

```text
... Started PlaylistApiApplication in 4.142 seconds (process running for 4.6)
(curl con Authorization: Basic base64('${APP_SEGURIDAD_ADMIN_USUARIO}:${APP_SEGURIDAD_ADMIN_CLAVE}') a /lists)
HTTP/1.1 200
...
[]
```

Se restauró el `@Pattern` (comprobado: 2 apariciones en el archivo) y se agregó `VariablesObligatorias` para que el
fallo del datasource también se explique. Es un punto útil para el análisis del Ej. 3: un `${VAR}` sin valor por
defecto no garantiza por sí solo que "la app no arranca".

## 4. Alternativas descartadas

- **Valores por defecto en los placeholders** (`${DB_USUARIO:sa}`, `${DB_CLAVE:}`), como la respuesta del Ej. 3:
  arranque silencioso con credenciales conocidas o vacías. ADR-08.
- **Solo `@NotBlank` en `UsuariosProperties`**: probado (§3), deja pasar el placeholder literal.
- **`@Value("${...}")` para los usuarios** (sí falla con un placeholder sin resolver): pierde la validación agrupada y
  contradice §7 (`@ConfigurationProperties` + `@Validated`).
- **Validar el datasource con otro `@ConfigurationProperties`**: el orden de creación de beans no garantiza que se valide
  antes que Hikari; un `BeanFactoryPostProcessor` corre antes de crear cualquier bean y da un único mensaje con todas
  las variables que faltan.
- **`EnvironmentPostProcessor`**: exige registrarlo en `META-INF/spring.factories`, fuera de los archivos permitidos.
- **Una sola cadena con `requestMatchers`** y `csrf().disable()` / `frameOptions().disable()` globales: prohibido por
  §6 y por las reglas del agente.
- **Cadena de la consola con `permitAll()`** (respuesta del Ej. 3): la consola da acceso total a la base; aquí exige
  `ADMIN` y solo existe en `dev`.
- **`csrf.disable()` en la cadena de la consola**: se usa `ignoringRequestMatchers` limitado a la ruta de la consola.
- **Matcher literal `/h2-console/**`** en lugar de `PathRequest.toH2Console()`: duplicaría la ruta; `PathRequest`
  lee `spring.h2.console.path`. A cambio, el matcher necesita la configuración de la consola, de ahí el
  `@ConditionalOnBooleanProperty` (sin él, `dev` con la consola apagada rompería todas las peticiones).
- **Reglas de la cadena 2 con `/lists/**` para todos los métodos**: `POST /lists/x` o `DELETE /lists` llegarían a
  Spring MVC (405). Con `POST /lists` y `DELETE /lists/*` exactos, todo lo no mapeado cae en `denyAll()` (coherente con
  §2.2: "No hay 405 alcanzable").
- **Cadena 3 sin `httpBasic`**: un usuario autenticado en una ruta no permitida recibiría 401 en vez de 403.
- **Serializar el 401/403 a mano (cadena JSON) o con un `Map`**: se usa `ProblemDetail` con el `JsonMapper` de Boot,
  el mismo formato que `ManejadorErrores`.
- **Dejar que Spring Security decida el `WWW-Authenticate`** (`HttpBasicConfigurer` ya distingue `X-Requested-With`):
  al poner un entry point propio esa lógica se pierde, así que se implementa explícitamente en `EntradaNoAutenticada`.
- **Base de test con nombre fijo** (`jdbc:h2:mem:playlist-test`): varios contextos en caché compartirían la base y el
  create-drop de uno borraría las tablas de otro. Se descartó también `spring.datasource.url=` vacío (Boot usaría la
  base embebida, pero es un efecto poco evidente).

## 5. Verificación ejecutada (resumen; las salidas completas están en el informe al orquestador)

- `.\mvnw.cmd -B clean verify` → `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`.
- Sin perfil y sin variables → `IllegalStateException: Faltan variables de entorno obligatorias o están vacías:
  DB_URL (spring.datasource.url), DB_USUARIO (...), DB_CLAVE (...), APP_SEGURIDAD_ADMIN_USUARIO (...), ...`; código
  de salida 1.
- Con variables pero `--spring.datasource.password=` vacía → mismo error, solo `DB_CLAVE`.
- Con `DB_*` y sin `APP_SEGURIDAD_*` (antes de `VariablesObligatorias`) → `Binding to target ...UsuariosProperties
  failed` con las 4 propiedades y `Reason: variable de entorno no definida (placeholder sin resolver)`.
- Perfil `dev`: 401 + `WWW-Authenticate`; 401 sin él con `X-Requested-With`; lector POST 403; admin POST 201 +
  `Location: http://localhost:8080/lists/Lista%201`; lector GET 200; admin DELETE 204; admin PUT 403; `/h2-console`
  lector 403, admin 302 → `/h2-console/` 200 con `X-Frame-Options: SAMEORIGIN`; `POST /h2-console/login.do` sin token
  200 (CSRF ignorado solo ahí); `POST /` sin token 403 `MissingCsrfTokenException` (CSRF activo en la cadena 3).
- Variables de entorno sin `dev`: `/h2-console` admin 403, anónimo 401; las credenciales de `dev` dan 401.
- Cada arranque se detuvo por el PID que escuchaba en 8080; el puerto quedó libre.

## 6. Limitaciones

- `GET /h2-console` (sin barra) responde 302 hacia `/h2-console/` (lo hace el servlet de H2); el 200 es en
  `/h2-console/`.
- El rechazo CSRF en la cadena 3 crea una sesión (`Set-Cookie: JSESSIONID`) pese a `STATELESS`: el repositorio de
  tokens CSRF por defecto guarda el token en la sesión HTTP. Solo ocurre con métodos no seguros en rutas de la cadena 3;
  los GET no crean sesión. Se deja el valor por defecto que pide §6; si se quiere evitar, la opción sería otro
  `CsrfTokenRepository` en la cadena 3 (decisión del orquestador).
- Las claves llegan en texto plano por variable y se codifican con BCrypt al arrancar (limitación ya declarada en §7).
- El `@Pattern` de `UsuariosProperties` muestra el valor rechazado en el mensaje de Boot; solo puede ocurrir si el
  valor contiene `${`, es decir, un placeholder sin resolver (o una clave real con `${`, caso que el mensaje sí
  revelaría).
- HTTP en local; fuera de local, HTTPS obligatorio (§6).
