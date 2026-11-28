# Etapa 04 — Seguridad

## Qué se implementó

Agente `seguridad` (Opus 5.5; mismo motivo que en la etapa 3) según DECISIONES.md §6–§7, usando como restricción los
riesgos de la respuesta independiente del Ej. 3 (`docs/ai-evidencia/ej3-respuesta.md`):

- `SecurityConfig`: HTTP Basic, `STATELESS`, BCrypt, `InMemoryUserDetailsManager` (admin → ADMIN, lector → USER) y
  tres cadenas con `securityMatcher` y `@Order`:
  1. Consola H2 (`@Profile("dev")` + consola habilitada): `hasRole("ADMIN")`; CSRF ignorado y `frameOptions(sameOrigin)`
     solo aquí.
  2. API (`/lists`, `/lists/**`): GET para USER y ADMIN; POST y DELETE solo ADMIN; resto `denyAll`; CSRF desactivado
     solo aquí (ADR-06).
  3. Resto: `permitAll` solo para el cascarón del front y `/error`; resto `denyAll`; CSRF activo.
- `EntradaNoAutenticada` (401) y `AccesoDenegado` (403) en `problem+json`. El 401 omite `WWW-Authenticate` cuando llega
  `X-Requested-With: XMLHttpRequest`. Ninguno de los dos registra la cabecera `Authorization`.
- `UsuariosProperties` (`@Validated`, `@NotBlank` + `@Pattern` que rechaza `${`; `toString` enmascara la clave).
- `VariablesObligatorias`: `BeanFactoryPostProcessor` que corta el arranque antes de crear beans y nombra las variables
  que faltan (nunca sus valores).
- Perfiles: base sin secretos (`${VAR}` sin valor por defecto), `dev` con valores de demostración marcados
  `# SOLO LOCAL`, y `test` con valores ficticios y una base H2 distinta por contexto (`${random.uuid}`).
- Tests de T2 adaptados a la seguridad real: `@ActiveProfiles("test")` + `httpBasic(...)`. Sus aserciones de contrato
  no cambiaron.

**Hallazgo del agente que corrige una suposición de DECISIONES.md §7** (`fallos.md` #12). "Sin valor por defecto → la
app no arranca" no era cierto para `@ConfigurationProperties`: Boot enlaza un `${VAR}` sin resolver como texto literal.
El agente lo demostró ejecutándolo:
- Sin `APP_SEGURIDAD_*`, la app arrancó y aceptó como ADMIN el literal `${APP_SEGURIDAD_ADMIN_USUARIO}`
  (`GET /lists` → 200).
- Sin `DB_URL`, falló con un mensaje engañoso: `'url' must start with "jdbc"`.

`VariablesObligatorias` y el `@Pattern` cierran ese hueco. Es material directo para el análisis del Ej. 3: quitar el
valor por defecto no basta.

## Archivos creados o modificados

```
playlist-api/src/main/java/com/prueba/playlist/security/{SecurityConfig,UsuariosProperties,EntradaNoAutenticada,
                                                          AccesoDenegado,RespuestaProblema,VariablesObligatorias}.java
playlist-api/src/main/resources/application.properties        (reescrito: ${VAR} sin valores por defecto)
playlist-api/src/main/resources/application-dev.properties    (nuevo)
playlist-api/src/test/resources/application-test.properties   (nuevo)
playlist-api/src/test/java/com/prueba/playlist/PlaylistApiApplicationTests.java       (@ActiveProfiles("test"))
playlist-api/src/test/java/com/prueba/playlist/web/ApiContratoVerificacionTest.java   (solo autenticación y perfil)
docs/ai-evidencia/seguridad.md
```

## Pruebas ejecutadas

Verificación independiente del orquestador (desde `playlist-api`; JVM real `C:\Program Files\Java\jdk-21\bin\java.exe`
para evitar el proceso huérfano del lanzador, `fallos.md` #10):

```powershell
.\mvnw.cmd -B clean verify
& $jdk -jar target\playlist-api-0.0.1-SNAPSHOT.jar                                 # sin perfil ni variables
& $jdk -jar target\playlist-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev    # + curl.exe -i (abajo)
# búsqueda de secretos: valores de demo fuera de application-dev.properties y asignaciones literales en src/main
```

## Resultados reales

`clean verify`:
```
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.562 s -- in com.prueba.playlist.PlaylistApiApplicationTests
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.423 s -- in com.prueba.playlist.web.ApiContratoVerificacionTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```
Sin la línea `Using generated security password`.

Arranque sin perfil ni variables (0 variables `DB_*`/`APP_SEGURIDAD_*` en el entorno) → `exit=1`:
```
java.lang.IllegalStateException: Faltan variables de entorno obligatorias o están vacías: DB_URL (spring.datasource.url), DB_USUARIO (spring.datasource.username), DB_CLAVE (spring.datasource.password), APP_SEGURIDAD_ADMIN_USUARIO (app.seguridad.admin.usuario), APP_SEGURIDAD_ADMIN_CLAVE (app.seguridad.admin.clave), APP_SEGURIDAD_LECTOR_USUARIO (app.seguridad.lector.usuario), APP_SEGURIDAD_LECTOR_CLAVE (app.seguridad.lector.clave). Defínalas (DECISIONES.md §7) o, solo en local, arranque con --spring.profiles.active=dev.
```

Arranque con perfil `dev` y `curl.exe -s -i` (las credenciales de demo son las de `application-dev.properties`):
```
The following 1 profile is active: "dev"
Started PlaylistApiApplication in 4.682 seconds (process running for 5.127)
== GET /lists sin credenciales
HTTP/1.1 401
WWW-Authenticate: Basic realm="playlist-api"
Content-Type: application/problem+json;charset=UTF-8
{"detail":"Se requieren credenciales válidas","instance":"/lists","status":401,"title":"Unauthorized"}
== GET /lists sin credenciales + X-Requested-With
HTTP/1.1 401
Content-Type: application/problem+json;charset=UTF-8
{"detail":"Se requieren credenciales válidas","instance":"/lists","status":401,"title":"Unauthorized"}
== lector POST /lists
HTTP/1.1 403
Content-Type: application/problem+json;charset=UTF-8
{"detail":"No tiene permisos para esta operación","instance":"/lists","status":403,"title":"Forbidden"}
== admin POST /lists
HTTP/1.1 201
Location: http://localhost:8080/lists/Lista%201
Content-Type: application/json
{"nombre":"Lista 1","descripcion":"Lista de canciones de Spotify","canciones":[{"titulo":"","artista":"","album":"","anno":"","genero":""}]}
== lector GET /lists/Lista%201
HTTP/1.1 200
Content-Type: application/json
{"nombre":"Lista 1","descripcion":"Lista de canciones de Spotify","canciones":[{"titulo":"","artista":"","album":"","anno":"","genero":""}]}
== admin DELETE /lists/Lista%201
HTTP/1.1 204
== lector GET /h2-console/
HTTP/1.1 403
Content-Type: application/problem+json;charset=UTF-8
{"detail":"No tiene permisos para esta operación","instance":"/h2-console/","status":403,"title":"Forbidden"}
== admin GET /h2-console/
HTTP/1.1 200
Content-Type: text/html
puerto 8080 escuchando: False; java vivos: 0
```
El POST usa el JSON del PDF (campos de canción vacíos) → 201, y la respuesta real conserva el orden de campos del PDF.

Búsqueda de secretos:
```
== valores de demo fuera de application-dev.properties (debe estar vacío)
== asignaciones literales de password/clave en src/main (excluye dev)
UsuariosProperties.java:31: return "Usuario[usuario=" + usuario + ", clave=****]";
```
La única coincidencia es el `toString` que enmascara la clave.

Verificaciones adicionales del agente, no repetidas por el orquestador (salida en `docs/ai-evidencia/seguridad.md`):
- Con variables de entorno y sin perfil `dev`, `/h2-console` → 403/401.
- `PUT /lists/...` → 403.
- CSRF activo en la cadena 3 (`POST /` sin token → 403).
- Las respuestas autenticadas de `/lists` no traen `Set-Cookie`.

## Limitaciones conocidas

1. **Sesión en la cadena 3.** Un `POST` sin token CSRF a una ruta de esa cadena crea una sesión (`Set-Cookie:
   JSESSIONID`), porque el repositorio CSRF por defecto guarda el token en sesión. No afecta a `/lists`. Se lleva al
   revisor de G2.
2. **`/h2-console` sin barra final** responde 302 a `/h2-console/`. Es la redirección del propio servlet de H2.
3. **Claves de los usuarios** en texto plano por variable, codificadas con BCrypt al arrancar. HTTP solo en local
   (DECISIONES §6–§7).
4. ~~Mensaje del `@Pattern`: si un valor contiene `${`, el mensaje de error de Boot lo muestra.~~ **Corregido por la
   revisión G2:** `VariablesObligatorias` corta el arranque antes de que el `@Pattern` llegue a ejecutarse, y su mensaje
   solo nombra variables. El revisor lo probó con una clave `S3cr3t${Real}Valor` y el valor no apareció en la salida.
   El `@Pattern` queda como código que no se alcanza en ejecución (decisión pendiente en G2). Además, una clave legítima
   que contenga `${` se rechaza con el mensaje "falta o está vacía", que es engañoso.
5. **Slices de T4.** `@WebMvcTest` + `@Import(SecurityConfig.class)` necesitan `@ActiveProfiles("test")`, porque
   `VariablesObligatorias` también exige las propiedades del datasource.

## Revisión G2

Revisor: agente `revisor` (Opus, contexto limpio, sin herramientas de escritura), sobre HEAD `75a23b4`. Ejecutó él
mismo el build, los arranques y los `curl`. **Sin hallazgos altos; los 6 ítems de G2 se cumplen.**

| Ítem G2 | Veredicto | Evidencia del revisor |
| --- | --- | --- |
| 1. `clean verify` en verde | Cumple | `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, `Total time: 18.249 s` |
| 2. Contrato con evidencia real | Cumple (401/403 sin test) | `POST` admin → `201` + `Location: http://localhost:8080/lists/Lista%201`; `{"nombre":null}` → `400` con `"errores":{"nombre":"no debe estar vacío"}`; `GET /lists/No%20existe` → `404`; `DELETE` → `204`; sin credenciales → `401` + `WWW-Authenticate: Basic realm="playlist-api"`; credenciales inválidas → `401`; `POST` del lector → `403` |
| 3. Capas | Cumple | Ningún import de `domain` ni de `repository` en `web/` (grep vacío) |
| 4. Sin `catch` vacíos; 500 genérico registrado | Cumple (sin test) | Un único `catch` (`ListaReproduccionService.java:35`), que relanza; `handleInesperada` usa `log.error(..., ex)` |
| 5. Sin secretos; no arranca sin variables | Cumple | `git grep` en `src/main` sin dev: solo nombres de propiedad, `${VAR}` y el `toString` enmascarado; historial de `*.properties` limpio; arranque sin variables → `exit=1` |
| 6. Consola H2 y relajaciones | Cumple | Sin `dev`: `/h2-console/` → 403 con el ADMIN real, 401 anónimo y 401 con credenciales de dev. `csrf.disable()` solo en la cadena 2, `sameOrigin` solo en la cadena 1. `PUT /lists/x` → 403; `/actuator` → 401 |

Verificaciones adicionales del revisor:
- JSON mal formado → 400 sin detalles del parser.
- `application/x-www-form-urlencoded` → 415, que es la base del argumento CSRF de ADR-06.
- Pre-solicitud `OPTIONS` desde otro origen → 401 sin cabeceras CORS.
- La respuesta autenticada de `/lists` no trae `Set-Cookie`.
- `POST /` sin token → 403 + `Set-Cookie: JSESSIONID`: confirma la limitación 1.

Hallazgos y destino:

| Severidad | Hallazgo | Destino |
| --- | --- | --- |
| Media | Sin tests de 401/403 ni de USER leyendo; `EntradaNoAutenticada`, `AccesoDenegado` y `RespuestaProblema` sin cubrir | Candidato a `huecos.md` (Ej. 2, T5) |
| Media | Faltaban salidas pegadas de las verificaciones extra del agente | Resuelto con la tabla de arriba |
| Media | El test del 415 no comprueba `problem+json` (curl sí: `Content-Type 'text/plain' is not supported.`) | Candidato a `huecos.md`; la nota de R12 se matiza |
| Media | `VariablesObligatorias` es difícil de explicar y se solapa con el `@Pattern`, que no se alcanza en ejecución | Decisión de Rouse (G2) |
| Baja | Un `POST` sin token a la cadena 3 crea `JSESSIONID` | Decisión de Rouse (G2) |
| Baja | `"nombre": 123` se acepta como `"123"` (coerción de Jackson) | Decisión de Rouse (G2) |
| Baja | No hay test de "no arranca sin variables" ni de la consola cerrada fuera de dev | Candidato a `huecos.md` |
| Baja | `GET /lists/` → `"No static resource lists."`; `GET /error` → `{"status":999}`; `Location` refleja la cabecera `Host` | Se documentan en `SEGURIDAD.md` (etapa 8) |
| Baja | DECISIONES §3 y §11 incompletos; tabla de fuentes de TRAZABILIDAD rota; limitación 4 desactualizada | Corregido en este commit |

## Cambios tras G2 (P6, P7)

Rouse decidió quitar el `@Pattern` (P6), usar `CookieCsrfTokenRepository` en la cadena 3 (P7) y documentar la coerción
de Jackson (P8, sin cambio de código). El agente `seguridad` (Opus) aplicó P6 y P7 y corrigió un error de su primera
versión: sin variables, las 7 propiedades salían como "placeholder sin resolver", porque Boot enlaza el literal
`${DB_URL}` del archivo. Ahora `${VARIABLE}` exacto cuenta como "falta". La cookie `XSRF-TOKEN` queda `HttpOnly`: no
hay JavaScript que necesite leerla. Detalle en `docs/ai-evidencia/seguridad.md`, sección "Cambios G2 (P6, P7)".

Verificación independiente del orquestador:
```
== clean verify exit=0
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
== placeholder en la clave   (7 variables definidas; APP_SEGURIDAD_ADMIN_CLAVE contiene "${")
exit=1
java.lang.IllegalStateException: Estas variables contienen un placeholder sin resolver ("${"): APP_SEGURIDAD_ADMIN_CLAVE (app.seguridad.admin.clave). Defínalas (DECISIONES.md §7) o, solo en local, arranque con --spring.profiles.active=dev.
apariciones del valor: 0
== perfil dev
-- POST / sin token (admin)
HTTP/1.1 403
Set-Cookie: XSRF-TOKEN=<token>; Path=/; HttpOnly
-- GET /lists (admin)
HTTP/1.1 200
puerto 8080 escuchando: False
```
La limitación 1 (sesión en la cadena 3) queda **resuelta**: ya no aparece `JSESSIONID`. Queda abierta una limitación
menor: la cookie `XSRF-TOKEN` no lleva `SameSite`, y sobre HTTP tampoco `Secure`.

**G2 aprobada por Rouse el 28-nov-2026**, con P6–P8 resueltas. Los tests de 401/403/500/415-problem pasan como
candidatos al análisis de huecos del Ej. 2.

## Requisitos pendientes

- R9 → **Parcial**. Autenticación y autorización verificadas con `curl` real; faltan los tests de integración
  401/403 (T5) y newman (T6).
- R20 → **Parcial**. Código y verificación de "no arranca sin variables" y "sin secretos" hechos; falta el análisis
  escrito (`SEGURIDAD.md` y AI-LOG § Ej. 3), y en `ej3-respuesta.md` faltan el asistente y la fecha.
