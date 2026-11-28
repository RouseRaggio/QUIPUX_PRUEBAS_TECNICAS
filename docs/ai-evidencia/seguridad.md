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

> Las limitaciones sobre `JSESSIONID` y sobre el `@Pattern` de este §6 quedan resueltas en "Cambios G2 (P6, P7)".

## Cambios G2 (P6, P7)

### Prompt (literal)

```text
Cambio acotado de T3 tras la revisión G2. Repositorio C:\Users\User\Downloads\QUIPUX (Windows, PowerShell; .\mvnw.cmd desde playlist-api; JVM real "C:\Program Files\Java\jdk-21\bin\java.exe"). Lee docs/DECISIONES.md §6, §7 y §13 (P6, P7) y docs/informes/etapa-04.md (sección "Revisión G2").

Rouse resolvió:
- P6: quitar el @Pattern (y su constante/mensaje) de playlist-api/src/main/java/com/prueba/playlist/security/UsuariosProperties.java; queda @NotBlank y VariablesObligatorias como único mecanismo. Actualiza el Javadoc de UsuariosProperties y de VariablesObligatorias para que no mencionen un @Pattern que ya no existe. En VariablesObligatorias, el mensaje debe distinguir dos casos: variables que faltan o están vacías, y valores que contienen "${" (placeholder sin resolver), nombrando solo variables, nunca valores.
- P7: en la cadena 3 de SecurityConfig, usar un CookieCsrfTokenRepository (sin estado en servidor) en lugar del repositorio por defecto basado en sesión. CSRF sigue activo. No toques las cadenas 1 y 2. Decide y justifica en tu informe si usas withHttpOnlyFalse() o no (no hay JavaScript que lea el token: el front solo llama a /lists, cadena 2).

Verifica y pega salidas reales:
1. .\mvnw.cmd -B clean verify → 13 tests en verde.
2. Arranque sin variables → exit 1 con el mensaje de faltantes.
3. Arranque con todas las variables y APP_SEGURIDAD_ADMIN_CLAVE="abc${X}def" → exit 1 con el mensaje de placeholder, y comprueba que "abc${X}def" NO aparece en la salida.
4. Arranque con perfil dev: POST / sin token CSRF con admin → 403 y SIN Set-Cookie: JSESSIONID (pega las cabeceras); GET /lists con admin → 200 sin Set-Cookie; GET /lists sin credenciales → 401.
5. Detén cada proceso por el PID que escucha en 8080 y confirma el puerto libre.
No hagas commits; no toques otros archivos salvo añadir una sección "Cambios G2 (P6, P7)" al final de docs/ai-evidencia/seguridad.md con este prompt literal, lo hecho y las salidas. Devuelve informe con archivos, comandos, salidas y limitaciones.
```

### Lo hecho

- **P6, `UsuariosProperties`**: se quitaron el `@Pattern`, las constantes `SIN_PLACEHOLDER` y `MENSAJE_PLACEHOLDER` y el
  import. Quedan `@NotNull @Valid` en `admin`/`lector` y `@NotBlank` en `usuario`/`clave`. El Javadoc remite a
  `VariablesObligatorias` como único control de arranque.
- **P6, `VariablesObligatorias`**: el Javadoc ya no menciona el `@Pattern`. Ahora clasifica cada propiedad en dos
  listas y el mensaje tiene una frase por caso:
  - *falta o está vacía*: valor sin texto, **o** valor igual a la referencia sin resolver a su propia variable
    (`${DB_URL}` para `spring.datasource.url`);
  - *placeholder sin resolver*: cualquier otro valor que contenga `${`.
  El mensaje solo nombra variables y propiedades, nunca valores.
- **Corrección durante la verificación**: la primera versión solo comprobaba `contains("${")` para el segundo caso. Al
  ejecutarla sin variables, **las 7 caían en "placeholder sin resolver"** y ninguna en "faltan", porque sin la variable
  Boot enlaza el literal `${DB_URL}` de `application.properties`. Se añadió la comparación exacta con
  `"${" + variable + "}"` y se volvió a ejecutar (salidas de abajo).
- **P7, `SecurityConfig` (solo la cadena 3)**: `.csrf(c -> c.csrfTokenRepository(new CookieCsrfTokenRepository()))`.
  CSRF sigue activo. Las cadenas 1 y 2 no se tocaron.
- **`withHttpOnlyFalse()`: no se usa.** El constructor por defecto deja la cookie `HttpOnly`. `withHttpOnlyFalse()`
  solo sirve para que un JavaScript lea el token y lo reenvíe como cabecera, y aquí no hay ningún JavaScript que lo
  necesite: el front solo llama a `/lists` (cadena 2, sin CSRF) y en la cadena 3 todo lo que no es `GET` del cascarón
  cae en `denyAll()`. Con `HttpOnly`, un XSS no puede leer la cookie, y la protección no cambia: la petición tiene que
  traer el token en la cabecera o en un parámetro, y una cookie que el atacante no puede leer no le sirve.

### Alternativas descartadas

- **Conservar el `@Pattern` como segunda barrera**: no se alcanza en ejecución (`VariablesObligatorias` corta antes) y
  mostraba el valor rechazado en el mensaje de Boot. Decisión de Rouse (P6).
- **Comprobar con `System.getenv(variable)` si la variable falta**: daría falsos "falta" en `dev` (donde los valores
  vienen de `application-dev.properties`) o con `--propiedad=` en la línea de comandos. Se compara el valor enlazado.
- **`environment.containsProperty(variable)` para decidir "falta"**: si alguien define la propiedad con otro
  placeholder (`--app.seguridad.admin.clave=${OTRA}`), diría que falta `APP_SEGURIDAD_ADMIN_CLAVE`, lo que confunde.
  Con la comparación exacta ese caso se informa como placeholder sin resolver.
- **`CookieCsrfTokenRepository.withHttpOnlyFalse()`**: expone el token a JavaScript sin necesidad (ver arriba).
- **`csrf.disable()` en la cadena 3** o un repositorio que no guarde nada: prohibido por §6; CSRF debe seguir activo.
- **Cambiar la política de sesión de la cadena 3**: `HttpSessionCsrfTokenRepository` llama a `request.getSession()` por
  su cuenta, así que la política no lo frena (deducido del código de Spring Security, no ejecutado). Además, tocaría
  `comun()`, que comparten las tres cadenas.

### Salidas reales

**1. `.\mvnw.cmd -B clean verify`** (con `JAVA_HOME=C:\Program Files\Java\jdk-21`, exit 0):

```text
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 6.697 s -- in com.prueba.playlist.PlaylistApiApplicationTests
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.615 s -- in com.prueba.playlist.web.ApiContratoVerificacionTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: C:\Users\User\Downloads\QUIPUX\playlist-api\target\playlist-api-0.0.1-SNAPSHOT.jar
[INFO] BUILD SUCCESS
[INFO] Total time:  15.696 s
```

(La única línea por stderr es el aviso de HotSpot `Sharing is only supported for boot loader classes because bootstrap
classpath has been appended`, que PowerShell 5.1 envuelve como `NativeCommandError`. No es un fallo del build.)

**2. Arranque sin variables** (`java -jar`, sin perfil, las 7 variables eliminadas del entorno):

```text
exit=1
java.lang.IllegalStateException: Faltan variables de entorno obligatorias o están vacías: DB_URL (spring.datasource.url), DB_USUARIO (spring.datasource.username), DB_CLAVE (spring.datasource.password), APP_SEGURIDAD_ADMIN_USUARIO (app.seguridad.admin.usuario), APP_SEGURIDAD_ADMIN_CLAVE (app.seguridad.admin.clave), APP_SEGURIDAD_LECTOR_USUARIO (app.seguridad.lector.usuario), APP_SEGURIDAD_LECTOR_CLAVE (app.seguridad.lector.clave). Defínalas (DECISIONES.md §7) o, solo en local, arranque con --spring.profiles.active=dev.
```

La primera versión (antes de la corrección) daba, con el mismo arranque:
`Estas variables contienen un placeholder sin resolver ("${"): DB_URL (spring.datasource.url), ...` (las 7).

**3. Las 7 variables definidas y `APP_SEGURIDAD_ADMIN_CLAVE='abc${X}def'`**:

```text
valor en el entorno (comprobacion): [abc${X}def]
exit=1
java.lang.IllegalStateException: Estas variables contienen un placeholder sin resolver ("${"): APP_SEGURIDAD_ADMIN_CLAVE (app.seguridad.admin.clave). Defínalas (DECISIONES.md §7) o, solo en local, arranque con --spring.profiles.active=dev.
apariciones de 'abc${X}def' en la salida: 0
apariciones de 'abc' en la salida: 0
```

(Búsqueda literal con `Select-String -SimpleMatch` en stdout y stderr completos del proceso.)

**4. Perfil `dev`** (`java -jar ... --spring.profiles.active=dev`, PID 10420):

```text
POST / sin token CSRF, con admin
HTTP/1.1 403
Set-Cookie: XSRF-TOKEN=79f44f3c-6fd7-4b34-a4db-503a07adeac9; Path=/; HttpOnly
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/problem+json;charset=UTF-8
Content-Length: 99

{"detail":"No tiene permisos para esta operación","instance":"/","status":403,"title":"Forbidden"}

GET /lists con admin
HTTP/1.1 200
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Content-Length: 2

[]

GET /lists sin credenciales
HTTP/1.1 401
WWW-Authenticate: Basic realm="playlist-api"
...
Content-Type: application/problem+json;charset=UTF-8

{"detail":"Se requieren credenciales válidas","instance":"/lists","status":401,"title":"Unauthorized"}
```

Ya no aparece `Set-Cookie: JSESSIONID`. La única cookie es `XSRF-TOKEN` (`HttpOnly`), que el `CsrfFilter` genera al no
encontrar el token: no deja estado en el servidor.

**5. Parada**:

```text
PID lanzado=10420; PID que escucha en 8080=10420
proceso terminado=True
conexiones en escucha en 8080 tras parar: 0
```

Los arranques 2 y 3 terminan solos con exit 1, sin llegar a abrir el puerto.

Tras corregir un `{@code ${}` mal cerrado en el Javadoc de `VariablesObligatorias` (solo comentario), se repitió todo
sobre las fuentes finales con el mismo resultado: `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`
(`Total time: 15.691 s`). Caso 2: exit 1 con "Faltan...". Caso 3: exit 1 con "placeholder sin resolver" y 0
apariciones del valor. `dev` (PID 29016): `POST /` → 403 con solo `Set-Cookie: XSRF-TOKEN=...; Path=/; HttpOnly`,
`GET /lists` admin → 200 sin `Set-Cookie`, anónimo → 401. Se detuvo por el PID de 8080 y quedaron 0 conexiones en
escucha.

### Limitaciones

- El 403 del `POST /` sale del `CsrfFilter` (la cookie `XSRF-TOKEN` recién generada lo indica). Aun con un token
  válido, el `denyAll()` de la cadena 3 lo rechazaría. No se probó un `POST` con token válido porque en la cadena 3 no
  existe ninguna ruta no segura permitida.
- La cookie `XSRF-TOKEN` no lleva `SameSite` ni `Secure` sobre HTTP. `Secure` se añade solo cuando la petición es
  HTTPS (`request.isSecure()`); `SameSite` se podría fijar con `setCookieCustomizer`, pero no se hizo para no ampliar el
  cambio.
- Una clave real que contenga `${` se rechaza como "placeholder sin resolver". El mensaje no la revela, pero hay que
  elegir otra clave.
- Sigue sin haber un test automático de "no arranca sin variables" ni del caso placeholder (ya anotado como candidato a
  `huecos.md` en la revisión G2); la evidencia es manual.
