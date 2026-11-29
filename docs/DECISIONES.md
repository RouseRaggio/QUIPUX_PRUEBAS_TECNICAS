# Decisiones técnicas y contrato

Fuente única de verdad para todos los agentes. Ningún subagente decide fuera de este documento: si algo no está aquí o
es ambiguo, se detiene y pregunta al orquestador. Cada decisión importante tiene un registro breve en la §12
(contexto, decisión, alternativa descartada).

Estado: **aprobado en G1 por Rouse Raggio el 28-nov-2026**, con las resoluciones de la §13.

---

## 1. Plataforma y versiones

| Componente | Versión | Verificación |
| --- | --- | --- |
| JDK | 21 (`<java.version>21</java.version>` en el `pom.xml`) | `java -version` → `21.0.9` en el equipo de desarrollo |
| Spring Boot | **4.1.3** (`spring-boot-starter-parent`) | `maven-metadata.xml` de Maven Central, publicado el 19-nov-2026 |
| Maven | 3.10.2 vía Maven Wrapper 3.3.4 (`mvnw`, `mvnw.cmd`, tipo `only-script`) | Generado por Spring Initializr |
| springdoc-openapi | **3.1.1** (`springdoc-openapi-starter-webmvc-ui`), su POM padre es Boot 4.1.0 | Solo para D1, después de G3 |
| JaCoCo | 0.8.16 (`jacoco-maven-plugin`) | `maven-metadata.xml`, 26-oct-2026 |
| Base de datos | H2 en memoria (versión gestionada por Boot) | — |

**Cambio respecto del plan:** el plan fijaba Spring Boot 3.5.x. Al verificarlo hoy (28-nov-2026) en Maven Central, la
línea 3.5 terminó en **3.5.16 (25-jun-2026)** sin publicaciones posteriores, y Spring Initializr ya solo ofrece 4.0, 4.1
y 4.2. Usar una línea sin parches de seguridad OSS contradice el criterio de seguridad que se evalúa. Ver ADR-01.

### 1.1 Lo que cambia con Spring Boot 4 (instrucción obligatoria para los subagentes)

Los ejemplos de internet y lo que "recuerda" un modelo suelen ser de Boot 3. En este proyecto:

- Starters modulares: `spring-boot-starter-webmvc` (no `-web`), y starters de test por tecnología:
  `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`, `spring-boot-starter-security-test`,
  `spring-boot-starter-validation-test`. La consola H2 es un módulo aparte: `spring-boot-h2console`.
- `@MockBean` ya no existe: usar `@MockitoBean` (`org.springframework.test.context.bean.override.mockito`).
- Jackson 3 es el predeterminado: paquetes `tools.jackson.*` para `JsonMapper`/`ObjectMapper`; las anotaciones siguen en
  `com.fasterxml.jackson.annotation`.
- Los paquetes de `@WebMvcTest`, `@DataJpaTest` y de `PathRequest` (consola H2) cambiaron respecto de Boot 3. Se usa el
  import que resuelve el compilador; **no se copian imports de ejemplos de Boot 3**. Si un import no compila, se busca
  la clase en el jar de la dependencia, no se adivina.
- Spring Security 7: solo DSL con lambdas (`http.authorizeHttpRequests(a -> ...)`).

## 2. Contrato REST (no se cambia)

### 2.1 Representación JSON

Copia campo por campo del PDF (`Prueba-Java-III.pdf`, p. 1–2). Todos los campos son cadenas JSON.

```json
{
  "nombre": "Lista 1",
  "descripcion": "Lista de canciones de Spotify",
  "canciones": [
    { "titulo": "", "artista": "", "album": "", "anno": "", "genero": "" }
  ]
}
```

| Campo | Tipo | Regla |
| --- | --- | --- |
| `nombre` | string | Obligatorio: no nulo, no vacío, no solo espacios; máx. 100; sin `/ \ % ;`, sin caracteres de control (`\p{Cntrl}`, U+2028, U+2029) y distinto de `.` y `..` (ver ADR-05). Sensible a mayúsculas. Se guarda tal cual (sin `trim`). Único. |
| `descripcion` | string | Opcional; máx. 500. Si no llega, se guarda y se devuelve `null`. |
| `canciones` | array | Opcional; si llega `null` u omitido se trata como `[]`; máx. 100 elementos; se conserva el orden. Un **elemento** `null` dentro del array → 400 con el campo `canciones[i]` (P5). |
| `canciones[].titulo` | string | Opcional; máx. 200 (P1 resuelta: el ejemplo literal del PDF, con todos los campos en `""`, debe devolver 201). |
| `canciones[].artista` | string | Opcional; máx. 200. |
| `canciones[].album` | string | Opcional; máx. 200. |
| `canciones[].anno` | string | Opcional; máx. 10. Es `String` porque el contrato lo define como cadena (`"anno": ""`). |
| `canciones[].genero` | string | Opcional; máx. 200. |

**Errata del PDF:** en la primera canción del ejemplo aparece `"artista": """album": ""` (falta una coma y un salto de
línea). Se interpreta como dos campos separados, `artista` y `album`, que es como aparecen en la segunda canción y en
la definición de *Canción*.

Campos desconocidos en la petición: se ignoran (comportamiento por defecto de Jackson en Boot). El `id` interno de la
base de datos **nunca** aparece en el JSON.

**Orden de los campos:** los `record` llevan `@JsonPropertyOrder` con el orden del PDF (`nombre`, `descripcion`,
`canciones`; `titulo`, `artista`, `album`, `anno`, `genero`) y `ContratoJsonTest` lo comprueba.
**Corrección de la etapa 5** (`fallos.md` #16): la revisión G1 afirmó que Jackson 3 ordena alfabéticamente por
defecto. Para los `record` de este proyecto no es así: al quitar la anotación, el orden sigue siendo el del
constructor, que coincide con el PDF. La anotación se mantiene porque fija el contrato de forma explícita y no
depende de un detalle de implementación.

### 2.2 Operaciones

| Método | URI | Éxito | Errores | Rol |
| --- | --- | --- | --- | --- |
| `POST` | `/lists` | `201 Created` + cabecera `Location` absoluta y codificada (p. ej. `http://localhost:8080/lists/Lista%201`) + cuerpo = la lista creada | `400` nombre inválido o cuerpo mal formado; `409` nombre duplicado; `415` si no es `application/json` (`consumes = APPLICATION_JSON_VALUE`) | ADMIN |
| `GET` | `/lists` | `200` + array de listas (vacío `[]` si no hay), ordenadas por `nombre` ascendente | — | USER o ADMIN |
| `GET` | `/lists/{listName}` | `200` + la lista | `404` si no existe | USER o ADMIN |
| `DELETE` | `/lists/{listName}` | `204 No Content`, sin cuerpo | `404` si no existe | ADMIN |

Comunes a todas: `401` sin credenciales o credenciales inválidas; `403` rol insuficiente; `500` ante error inesperado.
Los códigos del PDF son 201, 400, 404 y 204. Los extra se justifican así: 409 en ADR-04; 401 y 403 en ADR-06; 415 en
ADR-06 (es la consecuencia de `consumes` y parte de la defensa CSRF); 500 en ADR-07. No hay 405 alcanzable: con
`denyAll()`, un método no mapeado se rechaza con 401/403 antes de llegar a Spring MVC.

**Limitación conocida:** los rechazos previos a Spring MVC (`RequestRejectedException` del firewall, o Tomcat ante
`%2F`) salen como 400 sin `problem+json`. Se documenta; no se agrega un `RequestRejectedHandler` propio.

### 2.3 Formato de error (RFC 7807, `application/problem+json`)

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "La petición tiene campos inválidos",
  "instance": "/lists",
  "errores": { "nombre": "no debe estar vacío", "canciones[0].titulo": "no debe estar vacío" }
}
```

Spring omite `"type"` cuando vale `about:blank`; según RFC 9457 (sucesor de RFC 7807), la ausencia de `type` equivale
a `about:blank` (verificado en la etapa 3). `errores` (mapa campo → mensaje) solo aparece en 400 por validación. 404, 409, 401, 403 y 500 llevan `title`, `status`,
`detail` e `instance`. El 500 nunca incluye trazas, nombres de clase ni mensajes internos.

## 3. Arquitectura en capas

Paquete base: `com.prueba.playlist`.

| Paquete | Contenido | Puede depender de |
| --- | --- | --- |
| `web` | `ListaReproduccionController`, `ManejadorErrores` | `service`, `dto` |
| `service` | `ListaReproduccionService` (clase concreta, `@Transactional`), `ListaReproduccionMapper`, `ListaNoEncontradaException`, `ListaDuplicadaException` | `repository`, `domain`, `dto` |
| `repository` | `ListaReproduccionRepository` (`JpaRepository`) | `domain` |
| `domain` | Entidades `ListaReproduccion`, `Cancion` | — |
| `dto` | `ListaReproduccionDto`, `CancionDto` (`record` con anotaciones de validación) | — |
| `security` | `SecurityConfig`, `UsuariosProperties`, `EntradaNoAutenticada` (401), `AccesoDenegado` (403), `RespuestaProblema` (escribe el `problem+json`), `VariablesObligatorias` (corta el arranque si falta una variable, §7) | `dto` no; nada de negocio |
| `config` | `OpenApiConfig` (D1, después de G3) | — |

Reglas: el controlador nunca importa `domain` ni `repository`; el servicio devuelve DTOs; el mapeo entidad ↔ DTO vive en
`service`. Un solo par de `record` sirve para petición y respuesta porque el PDF define una sola representación del
recurso (ADR-03). Sin interfaz para el servicio: hay una sola implementación (ADR-03).

## 4. Modelo de datos

- `ListaReproduccion`: `id` (`Long`, generado), `nombre` (`unique`, `nullable=false`, `length=100`), `descripcion`
  (`length=500`), `canciones` (`@OneToMany(cascade = ALL, orphanRemoval = true)` unidireccional con
  `@JoinColumn(name = "lista_id", nullable = false)` y `@OrderColumn(name = "posicion")`).
- `Cancion`: `id` (`Long`, generado), `titulo`, `artista`, `album`, `anno`, `genero`. Sin referencia de vuelta a la
  lista (no se necesita).
- `ListaReproduccionRepository`: `findByNombre(String)`, `existsByNombre(String)`, `findAll(Sort)`; las lecturas usan
  `@EntityGraph(attributePaths = "canciones")` para evitar N+1 (coherente con la pregunta 12 de la teórica).
- `spring.jpa.hibernate.ddl-auto=create-drop`, `spring.jpa.open-in-view=false`.
- Duplicados: el servicio comprueba `existsByNombre` → `ListaDuplicadaException` (409). La restricción `UNIQUE`
  (nombrada `uk_lista_nombre` en `@Table(uniqueConstraints = ...)`) es la garantía real ante carreras: el servicio usa
  `saveAndFlush` y traduce a `ListaDuplicadaException` **solo** la `DataIntegrityViolationException` cuya causa nombra
  `uk_lista_nombre`; cualquier otra violación sigue como error inesperado (500).
- `@OrderColumn` con `@OneToMany` unidireccional: Hibernate inserta la canción con `lista_id` y luego escribe `posicion`
  con un UPDATE adicional. Por eso `posicion` no se declara NOT NULL ni forma parte de una restricción UNIQUE.

## 5. Manejo de errores

Un único `@RestControllerAdvice` (`ManejadorErrores`) que extiende `ResponseEntityExceptionHandler` (con eso basta; no
se activa `spring.mvc.problemdetails.enabled`, que solo registraría el manejador de Boot que este reemplaza):

| Excepción | Código |
| --- | --- |
| `MethodArgumentNotValidException` | 400 + mapa `errores` |
| `HttpMessageNotReadableException` (JSON mal formado) | 400 sin detalles del parser |
| `ListaNoEncontradaException` | 404 |
| `ListaDuplicadaException` (incluida la traducida desde la violación de `uk_lista_nombre`) | 409 |
| `HttpMediaTypeNotSupportedException` | 415 (lo da la clase base) |
| `Exception` (cualquier otra) | 500 genérico; se registra con `log.error` y la traza completa |

Prohibido: `catch` vacíos, `e.printStackTrace()`, registrar cuerpos de petición o cabeceras `Authorization`.

## 6. Seguridad

- HTTP Basic, `SessionCreationPolicy.STATELESS`, contraseñas con `BCryptPasswordEncoder`, usuarios en
  `InMemoryUserDetailsManager` construidos a partir de `UsuariosProperties`.
- Tres `SecurityFilterChain`, cada una con su `securityMatcher` y su `@Order` (ADR-06):

| Cadena | `securityMatcher` | Reglas | CSRF |
| --- | --- | --- | --- |
| 1. Consola H2 (solo perfil `dev`) | ruta de la consola | `hasRole("ADMIN")`; `frameOptions().sameOrigin()` | ignorado solo aquí |
| 2. API | `/lists`, `/lists/**` | `GET` → `hasAnyRole("USER", "ADMIN")`; `POST` y `DELETE` → `hasRole("ADMIN")`; resto → `denyAll()` | desactivado solo aquí (ADR-06) |
| 3. Resto (por defecto) | cualquier otra ruta | `/`, `/index.html`, `/favicon.ico`, `/assets/**`, `/vendor/**` y `/error` → `permitAll` (solo el cascarón del front; los datos exigen credenciales). Con D1: `/v3/api-docs/**` y `/swagger-ui/**` → `permitAll`. Todo lo demás → `denyAll()` | activo (por defecto) |

- Las dos líneas de D1 en la cadena 3 las agrega el agente `docs-ci` en `SecurityConfig` después de G3; es el único
  cambio que puede hacer en `security/**`.
- Transporte: en local se acepta HTTP. Basic envía las credenciales en Base64, así que en cualquier otro entorno HTTPS
  es obligatorio (se indica en `SEGURIDAD.md` y en el README).

- 401 y 403 en `application/problem+json` con `AuthenticationEntryPoint` y `AccessDeniedHandler` propios. Si la petición
  trae `X-Requested-With: XMLHttpRequest`, el 401 omite `WWW-Authenticate` para que el navegador no muestre su ventana
  nativa (el front gestiona el login); en el resto de casos se envía `WWW-Authenticate: Basic realm="playlist-api"`.
- CSRF desactivado **solo en la cadena 2 (API)**, con el argumento de ADR-06 (no porque "no haya cookies": Basic es una
  credencial que el navegador puede recordar y reenviar).
- Consola H2: fuera de `dev` el módulo está presente pero `spring.h2.console.enabled=false`, la cadena 1 no existe y la
  ruta cae en el `denyAll()` de la cadena 3. En `dev`: `spring.h2.console.settings.web-allow-others=false` explícito.
- El front guarda las credenciales solo en memoria (variable de JavaScript), nunca en `localStorage` ni cookies, y no
  usa `v-html` (cualquier XSS tendría acceso a esas credenciales).

## 7. Secretos y perfiles

| Perfil | Archivo | Contenido |
| --- | --- | --- |
| (base) | `application.properties` | Sin secretos. Usa `${VARIABLE}` **sin valor por defecto** para usuarios de la API y credenciales del datasource → si faltan, la app no arranca. |
| `dev` | `application-dev.properties` | Valores de demostración marcados `# SOLO LOCAL — no usar fuera de este equipo`; consola H2 habilitada. |
| `test` | `src/test/resources/application-test.properties` | Valores ficticios para las pruebas. |

Variables de entorno:

| Variable | Propiedad |
| --- | --- |
| `APP_SEGURIDAD_ADMIN_USUARIO` / `APP_SEGURIDAD_ADMIN_CLAVE` | `app.seguridad.admin.usuario` / `.clave` |
| `APP_SEGURIDAD_LECTOR_USUARIO` / `APP_SEGURIDAD_LECTOR_CLAVE` | `app.seguridad.lector.usuario` / `.clave` |
| `DB_URL`, `DB_USUARIO`, `DB_CLAVE` | `spring.datasource.url` / `.username` / `.password` (`DB_URL` es para H2 en memoria: con `ddl-auto=create-drop`, apuntarla a una base real la borraría; se advierte en un comentario junto a la propiedad) |

`UsuariosProperties` es un `@ConfigurationProperties("app.seguridad")` con `@Validated` y `@NotBlank` en cada campo: un
valor vacío también impide el arranque. **Corrección de la etapa 4:** "sin valor por defecto → no arranca" no basta,
porque Boot enlaza un `${VAR}` sin resolver como texto literal en `@ConfigurationProperties`. Por eso hay un
`BeanFactoryPostProcessor` (`VariablesObligatorias`) que corta el arranque antes de crear beans y nombra las variables
que faltan o que contienen un placeholder sin resolver, nunca sus valores (`fallos.md` #12). Un `@Pattern` que
duplicaba ese control se quitó en G2 (P6): no se alcanzaba en ejecución. La clave llega en texto plano por variable y se codifica con BCrypt al arrancar
(limitación documentada: en producción se usaría un proveedor de identidad o un hash precalculado).

## 8. Pruebas

| Clase | Tipo | Responsable |
| --- | --- | --- |
| `ListaReproduccionControllerTest` | `@WebMvcTest` + `@MockitoBean` del servicio — **tanda generada por IA (Ej. 2)** | S4 |
| `ListaReproduccionServiceTest` | Mockito puro — **tanda generada por IA (Ej. 2)** | S4 |
| `ListasApiIntegrationTest` | `@SpringBootTest` + `MockMvc` con credenciales reales: 401 (con y sin `X-Requested-With`), 409, errores `problem+json` (400, JSON mal formado, 415) | S5 |
| `AutorizacionYCicloDeVidaTest` | H2 (403 del lector, lector lee) y H3 (DELETE 204 → GET 404 → DELETE 404) | Rouse (versión propia del 28-nov; reemplaza una versión de la IA, `d227ae5`) |
| `ValidacionListaTest` | Parametrizado: `null`, `""`, `"  "`, `/ \ % ;`, control, `.`, `..`, longitudes | S5 |
| `ContratoJsonTest` | `jsonPath` sobre todos los campos y su orden; el JSON literal del PDF (campos de canción en `""`) → 201; `Location` con espacio, `ñ`, `?`, `#` y `+` | S5 |
| `ListaReproduccionRepositoryTest` | `@DataJpaTest`: cascada, `orphanRemoval`, orden, `UNIQUE` | S5 |

S2 deja además una clase de aceptación de T2, `ApiContratoVerificacionTest` (`web/`), como evidencia de su etapa. Para
que no infle el análisis del Ej. 2, la cobertura "antes" se mide ejecutando **solo** la tanda generada
(`.\mvnw.cmd verify "-Dtest=ListaReproduccionControllerTest,ListaReproduccionServiceTest"`), y así se declara en el
AI-LOG.

Las clases de esta tabla son el destino previsto; qué huecos se implementan, y en qué orden, lo decide el análisis de
cobertura (`huecos.md`) aprobado por Rouse. El Ej. 2 dice "implementa **tú mismo** al menos 2": Rouse escribe al menos
2 tests (puede apoyarse en IA y lo anota en el AI-LOG); S5 implementa el resto.

Cómo conviven los tests con la seguridad:
- Todo test que levanta contexto (`@SpringBootTest`, `@WebMvcTest`, `@DataJpaTest`) lleva `@ActiveProfiles("test")`.
  No se usa `spring.profiles.active` en un `application.properties` de `src/test/resources`, porque ese archivo
  taparía al `application.properties` principal en el classpath.
- `@WebMvcTest` no carga una clase `@Configuration` de seguridad por sí solo: los slices llevan
  `@Import(SecurityConfig.class)` y autentican con `.with(httpBasic(usuario, clave))` usando las credenciales de
  `application-test.properties`. Así la tanda de S4 ejercita la seguridad real y no la de por defecto.
- Antes de T3 (sin `SecurityConfig`), S2 verifica con `spring-security-test`: `.with(user("admin").roles("ADMIN"))` y
  `.with(csrf())`. Esas líneas se reemplazan en T3.

Reglas:
- La tanda generada (S4) **no se edita** después de guardarse: si tiene un error, se documenta en el AI-LOG y se corrige
  en un commit aparte y visible. Su alcance se acotó a propósito a lo que pide el PDF (POST y GET/{listName}, caso feliz
  y error principal) para que el análisis de cobertura parta de una base realista; el AI-LOG lo declara así.
- Cada test nuevo de S5 se rompe a propósito (se altera lo que prueba), se comprueba que falla y se restaura.
- JaCoCo: `prepare-agent` + `report` en la fase `verify`. Sin umbral obligatorio (un umbral invita a escribir tests para
  el número); los porcentajes se reportan tal cual.
- Mockito como agente de Java (JDK 21 avisa del auto-adjuntado): `maven-dependency-plugin:properties` + en surefire
  `<argLine>@{argLine} -javaagent:${org.mockito:mockito-core:jar}</argLine>`. El `@{argLine}` es obligatorio: sin él se
  pierde el agente de JaCoCo y la cobertura sale 0 % sin ningún error. Tras el cambio se comprueba que `jacoco.csv` no
  está en cero.

## 9. Front (R15, D4)

Vue 3 en una sola página, archivo de producción vendorizado en `static/vendor/` (sin CDN ni build de Node), servido en
`/` por la misma app. Funciones: login, listado, creación con canciones dinámicas, búsqueda por nombre, borrado con
confirmación, panel con método, código HTTP y `Location` de la última petición. Responsive (375–1440 px), accesible
(etiquetas, foco visible, teclado) y con mensajes de validación por campo a partir de `errores`. Envía
`X-Requested-With: XMLHttpRequest`.

## 10. Documentación, CI y Windows

- D1: `springdoc-openapi` 3.1.1 con esquema `basicAuth`; `/v3/api-docs` y `/swagger-ui/**` con `permitAll` (el contrato
  no es secreto; ejecutar operaciones sigue pidiendo credenciales). Se agrega después de G3.
- D2: `.github/workflows/ci.yml`, matriz `ubuntu-latest` y `windows-latest`, Temurin 21, caché de Maven, `./mvnw verify`,
  reporte JaCoCo como artefacto.
- Windows: comandos del README en PowerShell, `verificar.ps1` junto a `verificar.sh`, `.gitattributes` (`mvnw` y `*.sh`
  con LF; `*.cmd` y `*.ps1` con CRLF) desde el primer commit.

## 11. Dependencias permitidas

Cualquier otra exige un registro nuevo en la §12 **antes** de agregarse.

| Dependencia | Alcance | Por qué |
| --- | --- | --- |
| `spring-boot-starter-webmvc` | compile | API REST y servir el front estático |
| `spring-boot-starter-data-jpa` | compile | Persistencia con JPA (lo exige el PDF) |
| `spring-boot-starter-validation` | compile | `@NotBlank`, `@Size`, `@Pattern` → 400 por campo |
| `spring-boot-starter-security` | compile | Autenticación y autorización (lo exige el PDF) |
| `spring-boot-h2console` | compile | Consola H2 solo en `dev` (demostración del Ej. 3 con la consola aislada) |
| `com.h2database:h2` | runtime | Base de datos runtime sugerida por el PDF |
| `spring-boot-starter-webmvc-test` | test | `@WebMvcTest`, `MockMvc`; trae JUnit Jupiter **6** (6.0.3 en Boot 4.1.3, no JUnit 5), Mockito y AssertJ |
| `spring-boot-starter-data-jpa-test` | test | `@DataJpaTest` |
| `spring-boot-starter-security-test` | test | Utilidades de seguridad para `MockMvc` (`httpBasic(...)`, `csrf()`) |
| `springdoc-openapi-starter-webmvc-ui` 3.1.1 | compile | D1 (después de G3) |
| `spring-boot-maven-plugin` | plugin | Empaquetado y `spring-boot:run` |
| `jacoco-maven-plugin` 0.8.16 | plugin | Cobertura real para el Ej. 2 |
| `maven-dependency-plugin` (goal `properties`) | plugin | Ruta del jar de Mockito para usarlo como agente (§8) |
| `maven-surefire-plugin` (versión de Boot, solo `argLine`) | plugin | `@{argLine} -javaagent:...mockito...` para no perder el agente de JaCoCo (§8) |

`spring-boot-starter-validation-test`, que Initializr agrega por defecto, se quitó: ningún test usa ese slice.

**Prohibidas:** Lombok y MapStruct (pocos campos; el código explícito se explica mejor), librerías de JWT/OAuth (fuera
de alcance), Testcontainers (H2 basta), cualquier CDN en el front.

## 12. Registro de decisiones

**ADR-01 · Spring Boot 4.1.3 en vez de 3.5.x**
- Contexto: el plan fijaba 3.5.x; la línea 3.5 dejó de publicarse el 25-jun-2026 (3.5.16) y Initializr ya no la ofrece.
- Decisión: 4.1.3 (cuarta corrección de la línea 4.1) con springdoc 3.1.1, cuya base es Boot 4.1.
- Descartadas: 3.5.16 (sin parches OSS de seguridad); 4.2.0 (publicada hace 9 días, igual que springdoc 3.2.1: menos
  madurez para una entrega con plazo).
- Coste: los subagentes deben seguir la §1.1 (Boot 4 cambia starters, test slices y Jackson).

**ADR-02 · Maven Wrapper generado por Spring Initializr**
- Contexto: no hay Maven instalado y el revisor no tiene por qué instalarlo.
- Decisión: `mvnw`/`mvnw.cmd` (wrapper 3.3.4, `only-script`) y el esqueleto del `pom.xml` se generaron con
  `start.spring.io` (Boot 4.1.3, Java 21, `web, data-jpa, validation, security, h2`) y se limpiaron.
- Descartada: escribir el wrapper a mano (propenso a errores) o exigir Maven instalado.

**ADR-03 · Un `record` por recurso, servicio sin interfaz**
- Contexto: el PDF define una única representación JSON para petición y respuesta.
- Decisión: `ListaReproduccionDto` y `CancionDto` sirven en ambos sentidos; un servicio concreto.
- Descartadas: DTOs separados `Request`/`Response` y la interfaz `ListaReproduccionService` + `Impl`: duplican código
  sin un segundo caso de uso que lo justifique.

**ADR-04 · 409 Conflict para nombres duplicados**
- Contexto: el nombre es la clave de la URI (`/lists/{listName}`); dos listas con el mismo nombre harían ambiguo el GET y
  el DELETE. El PDF no define el caso.
- Decisión: `nombre` único; duplicado → 409.
- Descartadas: 400 (la petición es válida, choca con el estado) y sobrescribir (perdería datos en silencio).

**ADR-05 · Nombres que la URL no puede transportar**
- Contexto: el nombre viaja en la ruta (`/lists/{listName}`). El `StrictHttpFirewall` de Spring Security rechaza `/`,
  `\`, `%` y `;` codificados, además de `%2E`, `%0D`, `%0A`, `%00`, U+2028 y U+2029; y los clientes normalizan `.` y
  `..`. Una lista con esos nombres podría crearse pero nunca consultarse ni borrarse.
- Decisión: rechazarlos al crear (400 con el campo `nombre`): `/ \ % ;`, caracteres de control, U+2028/U+2029, y los
  nombres exactos `.` y `..`.
- Descartadas: relajar el firewall (abre la puerta a ataques de normalización de rutas); una lista blanca de caracteres
  (rechazaría nombres legítimos con tildes, `ñ` o emojis).

**ADR-06 · Basic sin sesión, USER lee y ADMIN escribe, CSRF solo desactivado en la cadena de la API**
- Contexto: el PDF pide autenticación y autorización sin más detalle; la prueba se hace con Postman y con el front.
- Decisión: Basic + `STATELESS` + BCrypt; tres cadenas con `securityMatcher` (§6) y `denyAll()` por defecto. CSRF se
  desactiva solo en la cadena de `/lists/**`.
- Por qué es seguro desactivarlo ahí: Basic **sí** es una credencial ambiental (si alguien abre `/lists` en el
  navegador, ve la ventana nativa y el navegador recuerda y reenvía las credenciales). La protección no viene de "no
  hay cookies", sino de que ninguna petición que cambie estado puede salir de otro sitio sin una pre-solicitud CORS:
  `POST` exige `application/json` (si no, 415) y un formulario HTML no puede enviar ese tipo; `DELETE` no es un método
  "simple" y siempre requiere pre-solicitud; y no se configura CORS, así que el navegador bloquea las pre-solicitudes
  de otros orígenes. El test de 415 forma parte de la verificación. **Matiz de la etapa 5** (`fallos.md` #17): el 415
  no depende de `consumes`. Sin él, Spring igual responde 415, porque ningún conversor lee `text/plain` ni un
  formulario a un `ListaReproduccionDto`. `consumes` se mantiene porque documenta el contrato, pero la defensa real es
  el `@RequestBody` tipado en JSON.
- Descartadas: JWT/OAuth2 (sobre-ingeniería para el alcance); sesión con formulario (obliga a gestionar CSRF y cookies
  en Postman y en el front); exigir además una cabecera personalizada en métodos no seguros (defensa adicional válida,
  pero redundante con lo anterior).

**ADR-07 · Errores RFC 7807 en un solo `@RestControllerAdvice`**
- Contexto: el rol exige excepciones centralizadas y respuestas claras.
- Decisión: `ProblemDetail` de Spring, con un mapa `errores` por campo en los 400; 500 genérico registrado.
- Descartada: un formato de error propio (otra convención que documentar y mantener).

**ADR-08 · Secretos por variables de entorno, sin valores por defecto fuera de `dev`/`test`**
- Contexto: es el núcleo del Ej. 3 (credenciales de H2 y de la API).
- Decisión: §7. La app no arranca si faltan.
- Descartada: credenciales en `application.properties` (el patrón típico que el Ej. 3 pide criticar).

**ADR-09 · Front Vue 3 vendorizado en la misma app**
- Contexto: el PDF pide "un proyecto Web (Angular, Vue, Jsf, etc.)" con formularios; el revisor debe poder ejecutarlo
  sin Node.
- Decisión: el front es un módulo independiente (solo HTML, CSS y JavaScript; habla con la API únicamente por HTTP,
  como lo haría desde otro servidor), servido por la API como recurso estático. Vue 3 (build de producción) copiado
  en `static/vendor/`, mismo origen que la API. Es una interpretación del PDF y se declara así en el README.
- Descartadas: Angular/Vite (exigen Node y un build aparte), CDN (dependencia de red y riesgo de cadena de suministro).

## 13. Preguntas de G1 y resoluciones

**Resoluciones de Rouse (28-nov-2026):**
- P1: todos los campos de canción opcionales (como quedó tras la revisión).
- P2: **aprobado**. Spring Boot 4.1.3, springdoc-openapi 3.1.1 y Java 21, con versiones fijadas; la compatibilidad se
  demuestra compilando y ejecutando las pruebas.
- P3: **aprobado con restricción**. Los PDFs originales **no** se versionan: quedan solo en local, en
  `docs/enunciado/`, que está en `.gitignore`. La matriz conserva las referencias.
- P4: **aprobado**. Paquete `com.prueba.playlist`.
- Correo de la convocatoria: se conserva como fuente documental de la matriz, pero no se agrega al repositorio.
- Condiciones adicionales:
  - Se mantiene R23 y se preservan los commits existentes.
  - No se hace `push` hasta revisar los archivos sensibles y los documentos de evaluación.
  - Se mantiene la separación de responsabilidades de los subagentes.
  - Los diferenciadores esperan a G3.
  - Los ≥ 2 tests del Ej. 2 los implementa Rouse, con el apoyo de IA documentado.
  - Cada etapa cierra con evidencia real de compilación, ejecución y pruebas.

Preguntas tal como se plantearon:

| ID | Pregunta | Propuesta |
| --- | --- | --- |
| P1 | ¿`canciones[].titulo` es obligatorio? El PDF solo exige un nombre de lista válido, y su ejemplo trae todos los campos vacíos (`""`). | **No** (cambiado tras la revisión G1, hallazgo alto #1): todos los campos de canción opcionales, solo con límites de longitud; el JSON literal del PDF debe dar 201 y se prueba. La propuesta inicial ("sí") hacía que el ejemplo del propio PDF devolviera 400. |
| P2 | ¿Spring Boot 4.1.3 en lugar de 3.5.x? | **Sí** (ADR-01). |
| P3 | ¿Los PDFs del enunciado se versionan en el repositorio público? | Se copiaron a `docs/enunciado/` porque el plan lo pide. Si el repositorio será público, confirmar que la empresa no lo prohíbe; si hay duda, se quitan antes del primer `push`. |
| P4 | Paquete base `com.prueba.playlist`. | Neutro; se puede cambiar ahora sin coste. |
| P6 (G2) | `VariablesObligatorias` y el `@Pattern` de `UsuariosProperties` se solapan; el `@Pattern` no se alcanza en ejecución. | **Resuelta por Rouse: quitar el `@Pattern`.** Queda un solo mecanismo (`VariablesObligatorias`). Su mensaje distingue "falta o está vacía" de "placeholder sin resolver (`${`)". |
| P7 (G2) | Un `POST` sin token CSRF a la cadena 3 crea `JSESSIONID`, porque el token se guarda en sesión. | **Resuelta por Rouse: `CookieCsrfTokenRepository` en la cadena 3.** CSRF sigue activo y el servidor no guarda estado. |
| P8 (G2) | `"nombre": 123` se acepta como `"123"` (coerción de escalares de Jackson). | **Resuelta por Rouse: se acepta y se documenta.** Es el comportamiento estándar de Jackson; el valor se guarda como cadena y el contrato de salida no cambia. Se menciona en `SEGURIDAD.md`. |
| P5 (etapa 3) | ¿Qué hacer con un elemento `null` dentro de `canciones` (`"canciones": [null]`)? Hoy terminaría en un 500 genérico. | **400** con `@NotNull` en el elemento (`List<@NotNull @Valid CancionDto>`): es un error del cliente y debe decirse con claridad. Alternativa descartada: ignorar los `null` en silencio. **Resuelta por Rouse (28-nov-2026): 400 con `@NotNull`.** |
