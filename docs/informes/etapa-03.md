# Etapa 03 — Backend (API `/lists`)

## Qué se implementó

API REST `/lists` en capas, según `docs/DECISIONES.md` §2–§5, sin seguridad propia (llega en T3):

- `domain`: `ListaReproduccion` (restricción `uk_lista_nombre`, `@OneToMany` unidireccional con `@JoinColumn(nullable=false)`
  y `@OrderColumn`) y `Cancion`.
- `repository`: `ListaReproduccionRepository` con `@EntityGraph(attributePaths = "canciones")` en `findByNombre` y
  `findAll(Sort)`.
- `dto`: `ListaReproduccionDto` y `CancionDto` (`record`, `@JsonPropertyOrder` en el orden del PDF; `nombre` con
  `@NotBlank`, `@Size(max=100)` y `@Pattern` de ADR-05; campos de canción opcionales con `@Size`).
- `service`: `ListaReproduccionService` (`@Transactional`; `existsByNombre` + `saveAndFlush`; solo la violación de
  `uk_lista_nombre` se traduce a 409), `ListaReproduccionMapper`, `ListaNoEncontradaException`,
  `ListaDuplicadaException`.
- `web`: `ListaReproduccionController` (POST `consumes` JSON → 201 + `Location` codificada; GET; GET por nombre; DELETE
  → 204) y `ManejadorErrores` (`ResponseEntityExceptionHandler` + RFC 7807: 400 con `errores`, 400 por JSON mal
  formado, 404, 409, 415 de la clase base, 500 genérico registrado con `log.error`).
- `pom.xml`: Mockito como agente de Java (`maven-dependency-plugin:properties` + surefire
  `@{argLine} -javaagent:...mockito-core...jar`). Ninguna dependencia nueva.
- `ApiContratoVerificacionTest`: 11 casos de aceptación del contrato.

**Cómo se hizo.** El primer intento de `api-core` (Sonnet 5.5) se cortó por un falso positivo de los filtros del modelo
(`fallos.md` #9). Rouse ordenó relanzarlo y se relanzó con **Opus 5.5**. El agente revisó los 11 archivos parciales
contra DECISIONES.md: dejó 9 igual y corrigió 2.
- `ListaReproduccionDto`: el mensaje del `@Pattern` tenía un `\` literal, que Hibernate Validator trata como carácter
  de escape.
- `ListaReproduccionService`: `toLowerCase()` pasó a `toLowerCase(Locale.ROOT)`.

Detalle en `docs/ai-evidencia/api-core.md`.

## Archivos creados o modificados

```
playlist-api/pom.xml                                               (Mockito como agente)
playlist-api/src/main/resources/application.properties             (ddl-auto=create-drop, open-in-view=false)
playlist-api/src/main/java/com/prueba/playlist/domain/{ListaReproduccion,Cancion}.java
playlist-api/src/main/java/com/prueba/playlist/repository/ListaReproduccionRepository.java
playlist-api/src/main/java/com/prueba/playlist/dto/{ListaReproduccionDto,CancionDto}.java
playlist-api/src/main/java/com/prueba/playlist/service/{ListaReproduccionService,ListaReproduccionMapper,
                                                         ListaNoEncontradaException,ListaDuplicadaException}.java
playlist-api/src/main/java/com/prueba/playlist/web/{ListaReproduccionController,ManejadorErrores}.java
playlist-api/src/test/java/com/prueba/playlist/web/ApiContratoVerificacionTest.java
docs/ai-evidencia/api-core.md
```

## Pruebas ejecutadas

Verificación independiente del orquestador, después del informe del agente (desde `playlist-api`):

```powershell
.\mvnw.cmd -B clean verify
# jacoco.csv por clase
Import-Csv target\site\jacoco\jacoco.csv
# ejecución real: java -jar target\playlist-api-0.0.1-SNAPSHOT.jar y peticiones con curl.exe
curl.exe -s -i http://localhost:8080/lists
curl.exe -s -i -u "user:<clave generada por Spring, omitida>" http://localhost:8080/lists
curl.exe -s -u "user:<omitida>" http://localhost:8080/lists/No%20existe
```

Además: revisión de código de los 11 archivos de `main` y del test; comprobación de que todos los fuentes son UTF-8
válido sin BOM (`project.build.sourceEncoding` lo fija el parent de Boot).

## Resultados reales

`mvnw clean verify`:
```
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 6.508 s -- in com.prueba.playlist.PlaylistApiApplicationTests
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.707 s -- in com.prueba.playlist.web.ApiContratoVerificacionTest
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: C:\Users\User\Downloads\QUIPUX\playlist-api\target\playlist-api-0.0.1-SNAPSHOT.jar
[INFO] BUILD SUCCESS
[INFO] Total time:  14.961 s
```
El aviso `Mockito is currently self-attaching` ya no aparece (0 coincidencias en el log).

Cobertura JaCoCo con los 12 tests (paquete, clase, líneas no cubiertas, líneas cubiertas, ramas no cubiertas, ramas
cubiertas). Es cobertura de la aceptación de T2, **no** la "antes" del Ej. 2, que se mide solo con la tanda de T4:
```
domain,ListaReproduccion,1,11,0,0
domain,Cancion,1,14,0,0
com.prueba.playlist,PlaylistApiApplication,2,1,0,0
dto,CancionDto,0,1,0,0
dto,ListaReproduccionDto,0,1,0,0
service,ListaNoEncontradaException,0,2,0,0
service,ListaDuplicadaException,0,2,0,0
service,ListaReproduccionMapper,0,10,1,1
service,ListaReproduccionService,13,16,10,2
web,ListaReproduccionController,0,11,0,0
web,ManejadorErrores,5,14,0,0
```

Ejecución real del jar (seguridad por defecto de Boot todavía activa):
```
TomcatWebServer          : Tomcat started on port 8080 (http) with context path '/'
Started PlaylistApiApplication in 4.255 seconds (process running for 4.736)
== GET /lists sin credenciales
HTTP/1.1 401
== GET /lists con usuario generado (clave omitida)
HTTP/1.1 200
X-Content-Type-Options: nosniff
Content-Type: application/json
[]
== GET /lists/No%20existe
{"detail":"No existe la lista 'No existe'","instance":"/lists/No%20existe","status":404,"title":"Not Found"}
```
POST y DELETE con `curl` quedan para T3: con la seguridad por defecto de Boot, CSRF está activo y no hay credenciales
reales. El contrato de escritura queda cubierto por `ApiContratoVerificacionTest`.

## Hallazgos de la verificación del orquestador

1. **La respuesta de error no incluye `type`.** Spring omite `"type": "about:blank"`, y RFC 9457 (sucesor de RFC 7807)
   define que si falta `type`, vale `about:blank`. Es semánticamente equivalente. Se ajustó el ejemplo de
   DECISIONES.md §2.3 y no se cambió el código.
2. **Proceso huérfano al detener la app.** El `java.exe` del PATH es el lanzador de Oracle (`javapath`): arranca la JVM
   real como proceso hijo. `Stop-Process` sobre el lanzador dejó la JVM viva y escuchando en 8080. Se detuvo por PID y
   se confirmó el puerto libre (`fallos.md` #10). Para T3: detener por el PID que escucha en 8080, o arrancar con
   `C:\Program Files\Java\jdk-21\bin\java.exe`.
3. **Pregunta de contrato abierta (P5).** DECISIONES.md no define qué pasa con un elemento `null` dentro de `canciones`
   (`"canciones": [null]`). Según el código, `@Valid` lo deja pasar, el mapper lanza `NullPointerException` y la
   respuesta es un 500 genérico. No se ejecutó. Decide Rouse.

## Cambio P5 — elemento `null` en `canciones` → 400

Rouse resolvió P5: 400 con Bean Validation y sin volver obligatorios los campos de la canción. `api-core` (Opus) lo
hizo primero con el test y después con el código:
1. Agregó `cancionNullDevuelve400` (test de integración `@SpringBootTest`) y lo ejecutó contra el código anterior:
   falló como se esperaba.
2. Cambió `ListaReproduccionDto` a `List<@NotNull(message = "no debe ser nulo") @Valid CancionDto> canciones`.
   `ManejadorErrores` no necesitó cambios: el error llega como campo `canciones[0]`.

Salida en rojo (ejecutada por el agente, antes del cambio):
```
java.lang.NullPointerException: Cannot invoke "com.prueba.playlist.dto.CancionDto.titulo()" because "c" is null
	at com.prueba.playlist.service.ListaReproduccionMapper.lambda$aEntidad$0(ListaReproduccionMapper.java:17)
           Status = 500
[ERROR]   ApiContratoVerificacionTest.cancionNullDevuelve400:109 Status expected:<400> but was:<500>
[ERROR] Tests run: 13, Failures: 1, Errors: 0, Skipped: 0
[ERROR] BUILD FAILURE
```

Verificación independiente del orquestador (`.\mvnw.cmd -B clean verify`, 28-nov-2026 17:35):
```
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 8.272 s -- in com.prueba.playlist.PlaylistApiApplicationTests
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.055 s -- in com.prueba.playlist.web.ApiContratoVerificacionTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  18.113 s
```
Diff de producción: una sola línea del `record` más su import. Los campos de `CancionDto` siguen opcionales.

## Limitaciones conocidas

- P5 solo se prueba con `[null]` en la posición 0; un `null` mezclado con canciones válidas debería dar
  `canciones[i]`, pero no se ejecutó.

- La ruta de carrera (violación de `uk_lista_nombre` durante `saveAndFlush`) y el 500 inesperado no están cubiertos
  por tests: son candidatos para `huecos.md` (Ej. 2).
- `ListaReproduccionService` tiene 10 de 12 ramas sin cubrir: casi todas son del recorrido de la cadena de causas en
  `nombraRestriccionUnica`.
- Los tests se autentican contra la seguridad por defecto de Boot (`user()` + `csrf()`): T3 los adapta a
  `SecurityConfig`, `@ActiveProfiles("test")` y `httpBasic`.
- El orden de los campos del JSON (`@JsonPropertyOrder`) todavía no tiene una aserción específica: está previsto en
  `ContratoJsonTest` (T5).

## Requisitos pendientes

Estados actualizados en `TRAZABILIDAD.md`. Ningún requisito de la API pasa a **Verificado** todavía, porque sus
verificaciones previstas incluyen seguridad real, Postman o tests de T4/T5. Quedan como **Parcial**, con la evidencia
de esta etapa: R3, R4, R5, R6, R7, R8, R10, R11, R12, R13.
