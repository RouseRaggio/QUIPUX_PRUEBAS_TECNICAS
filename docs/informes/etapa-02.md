# Etapa 02 — Arquitectura

## Qué se implementó

- `docs/DECISIONES.md`: plataforma y versiones verificadas, cambios de Spring Boot 4 para los subagentes (§1.1),
  contrato REST campo por campo, formato de error RFC 7807, capas y paquetes, modelo de datos, seguridad, secretos y
  perfiles, pruebas, front, CI, dependencias permitidas con su justificación, 9 ADR y 4 preguntas abiertas para G1.
- `docs/PLAN-TAREAS.md`: tareas T1–T7 con los archivos que cada agente puede tocar, dependencias (diagrama) y prompts.
- `.claude/agents/`: 7 subagentes Sonnet (`refactor-poo`, `api-core`, `seguridad`, `tests-ia`, `tests-cobertura`,
  `front-postman`, `docs-ci`) y el `revisor` Opus de solo lectura.
- `CLAUDE.md`: prompt de rol del orquestador.
- Esqueleto de `playlist-api` generado con Spring Initializr (Boot 4.1.3, Java 21) y limpiado; JaCoCo 0.8.16 agregado.
- `.gitattributes` (LF para `mvnw` y `*.sh`, CRLF para `*.cmd` y `*.ps1`) y `.gitignore` desde el primer commit.
- `ejercicio1-refactor-equipo/original/Equipo.java` transcrito del PDF y ejecutado.

**Decisión que se aparta del plan:** Spring Boot 4.1.3 en lugar de 3.5.x (ADR-01, `fallos.md` #1).

## Archivos creados o modificados

```
.gitattributes, .gitignore, CLAUDE.md
.claude/agents/{api-core,refactor-poo,seguridad,tests-ia,tests-cobertura,front-postman,docs-ci,revisor}.md
docs/DECISIONES.md, docs/PLAN-TAREAS.md
docs/ai-evidencia/{orquestador,fallos}.md
docs/informes/etapa-01.md, docs/informes/etapa-02.md
ejercicio1-refactor-equipo/original/Equipo.java
playlist-api/{pom.xml, mvnw, mvnw.cmd, .mvn/wrapper/maven-wrapper.properties}
playlist-api/src/main/java/com/prueba/playlist/PlaylistApiApplication.java      (generado por Initializr)
playlist-api/src/main/resources/application.properties                         (generado por Initializr)
playlist-api/src/test/java/com/prueba/playlist/PlaylistApiApplicationTests.java (generado por Initializr)
```

## Pruebas ejecutadas

```powershell
java -version
cd ejercicio1-refactor-equipo\original; java Equipo.java
cd playlist-api; .\mvnw.cmd -B dependency:go-offline
.\mvnw.cmd -B dependency:get "-Dartifact=org.springdoc:springdoc-openapi-starter-webmvc-ui:3.1.1"
.\mvnw.cmd -B verify
```

## Resultados reales

`java -version`:
```
java version "21.0.9" 2025-10-21 LTS
Java(TM) SE Runtime Environment (build 21.0.9+7-LTS-338)
Java HotSpot(TM) 64-Bit Server VM (build 21.0.9+7-LTS-338, mixed mode, sharing)
```

`java Equipo.java` (salida de referencia del Ej. 1):
```
Equipo A - Titulos: 5 - Total jugadores: 5
Titular: Juan (Delantero)
Titular: Pedro (Portero)
Titular: Luis (Defensa)
Suplente: Mario (Mediocampo)
Suplente: Ana (Delantero)
```

`mvnw dependency:go-offline` (final de la salida):
```
[INFO] Resolved dependency: jackson-core-3.1.8.jar
...
[INFO] BUILD SUCCESS
[INFO] Total time:  45.377 s
[INFO] Finished at: 2026-11-28T16:33:13-05:00
```

`mvnw dependency:get` de springdoc 3.1.1: `BUILD SUCCESS`.

`mvnw verify` sobre el esqueleto (líneas relevantes; la contraseña generada por Spring se omite):
```
[INFO] --- jacoco:0.8.16:prepare-agent (prepare-agent) @ playlist-api ---
Mockito is currently self-attaching to enable the inline-mock-maker. This will no longer work in future
releases of the JDK. Please add Mockito as an agent to your build as described in Mockito's documentation:
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.609 s -- in com.prueba.playlist.PlaylistApiApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: ...\playlist-api\target\playlist-api-0.0.1-SNAPSHOT.jar
[INFO] --- jacoco:0.8.16:report (report) @ playlist-api ---
[INFO] BUILD SUCCESS
[INFO] Total time:  15.645 s
```
`target/site/jacoco/index.html` existe después del `verify`.

## Limitaciones conocidas

- Aviso de Mockito al auto-adjuntarse en JDK 21: se corrige en T2 configurando Mockito como agente en surefire.
- Avisos esperados del esqueleto que desaparecen en T2/T3: `spring.jpa.open-in-view is enabled by default` y la
  contraseña generada por `UserDetailsServiceAutoConfiguration`.
- `go-offline` no garantiza resolver todo lo que piden los plugins en tiempo de ejecución; el `verify` posterior sí lo
  ejercitó (compilación, test, JaCoCo y empaquetado).
- Etapa 0 (de Rouse) pendiente: repositorio en GitHub y la pregunta del Ej. 3 hecha en una sesión nueva, con la
  respuesta íntegra en `docs/ai-evidencia/ej3-respuesta.md`. S3 depende de ese archivo.

## Requisitos pendientes

R1–R23 y D1–D5 (todos). La etapa 2 no verifica requisitos: deja el contrato y el entorno listos.

## Revisión G1

Revisor: Opus con contexto limpio. Se lanzó como agente general (el agente `revisor` de `.claude/agents/` se carga en
la próxima sesión), con herramientas de escritura pero instruido para solo leer; `git status` después de su revisión
solo muestra los cambios del orquestador. Leyó los 4 PDFs,
`docs/`, `CLAUDE.md`, los agentes, el `pom.xml`, `Equipo.java`, `.gitattributes` y `.gitignore`, e inspeccionó `~/.m2`.
Reportó 27 hallazgos: 1 alto, 11 medios y 15 bajos.

| # | Severidad | Hallazgo (resumen) | Resolución |
| --- | --- | --- | --- |
| 1 | Alta | P1 (`titulo` obligatorio) hace que el JSON literal del PDF devuelva 400 | P1 → "No": campos de canción opcionales; test con el JSON del PDF → 201 (DECISIONES §2.1, §8, §13) |
| 2 | Media | Verificación de T2 contradictoria (seguridad y CSRF activos) | T2 verifica con `spring-security-test` (`user()` + `csrf()`); `curl` solo para los GET (PLAN-TAREAS) |
| 3 | Media | Perfil `test` sin activar → los tests de contexto y el CI fallarían tras T3 | `@ActiveProfiles("test")` en todo test de contexto (DECISIONES §8; notas de T3) |
| 4 | Media | `@WebMvcTest` no carga `SecurityConfig` → la tanda de T4 fallaría | `@Import(SecurityConfig.class)` + `httpBasic(...)` (DECISIONES §8; prompt de T4) |
| 5 | Media | Mockito como agente puede anular JaCoCo (0 % sin error) | `@{argLine}` obligatorio y comprobación de `jacoco.csv` (DECISIONES §8) |
| 6 | Media | El argumento de CSRF ("no hay cookies") era incorrecto | ADR-06 reescrito: JSON obligatorio → 415, DELETE con pre-solicitud, sin CORS; test de 415 |
| 7 | Media | La cadena de la API sin `securityMatcher` = CSRF desactivado de forma global | Tres cadenas con `securityMatcher` (DECISIONES §6) |
| 8 | Media | ADR-05 incompleto (`%2E`, control, U+2028/9, `.`/`..`) | ADR-05 y regla de `nombre` ampliados; casos en `ValidacionListaTest` |
| 9 | Media | "Implementa tú mismo": el plan delegaba todo a S5 | Nueva tarea T5a: Rouse escribe ≥ 2 tests (R19) |
| 10 | Media | R20 no verificaba el prompt literal ni la respuesta pegada en el AI-LOG | R20 ampliado; `ej3-respuesta.md` sigue pendiente (etapa 0, de Rouse) |
| 11 | Media | `etapa-02.md` no existía y `orquestador.md` citaba un `verify` sin salida | **Ya resuelto**: el revisor leyó el repo mientras este informe se escribía. Las salidas están arriba |
| 12 | Media | El "prompt usado" del AI-LOG debe ser el de Rouse, no solo los delegados | R2 y R21: prompt literal de Rouse + prompts delegados, identificados |
| 13 | Baja | El alcance acotado de la tanda de T4 puede parecer montado | Se declara en DECISIONES §8 y en el AI-LOG |
| 14 | Baja | DELETE 404 sin test JUnit | Agregado a `ListasApiIntegrationTest` (R6, R7) |
| 15 | Baja | Referencias cruzadas de los códigos extra; 415 sin justificar; 405 inalcanzable | Corregido en DECISIONES §2.2 y §5 |
| 16 | Baja | Archivos compartidos entre tareas | Reformulado: en secuencia, nunca en paralelo |
| 17 | Baja | Las rutas de D1 no tenían dueño en seguridad | Añadidas a §6 (cadena 3) y asignadas a `docs-ci` |
| 18 | Baja | "JUnit 5" es incorrecto: Boot 4.1.3 trae JUnit Jupiter 6.0.3 | Corregido (DECISIONES §11; `fallos.md` #5) |
| 19 | Baja | Jackson 3 ordena alfabéticamente por defecto | `@JsonPropertyOrder` + verificación en `ContratoJsonTest` |
| 20 | Baja | `spring-boot-starter-validation-test` sin uso | Quitada del `pom.xml`; `verify` repetido en verde (abajo) |
| 21 | Baja | Toda `DataIntegrityViolationException` → 409 | Solo la de `uk_lista_nombre`; el resto → 500 (DECISIONES §4) |
| 22 | Baja | Rechazos del firewall y de Tomcat sin `problem+json` | Documentado como limitación (DECISIONES §2.2) |
| 23 | Baja | No se menciona TLS | Línea en §6; irá en `SEGURIDAD.md` y en el README |
| 24 | Baja | `descripcion` null/""; propiedad de ProblemDetail redundante; `create-drop` con `DB_URL` | `null`; propiedad quitada; advertencia junto a `DB_URL` |
| 25 | Baja | El correo de la convocatoria no está en el repo | **Abierto**: decisión de Rouse (agregarlo sin datos personales, o quitarlo como fuente) |
| 26 | Baja | Front dentro de `static/`: es una interpretación | ADR-09 lo declara; regla nueva: sin `v-html` |
| 27 | Baja | El repo no tenía commits | **Ya resuelto**: 5 commits locales (ver `git log`); los PDFs siguen sin commit hasta resolver P3 |

`mvnw verify` tras quitar `spring-boot-starter-validation-test`:
```
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  11.781 s
```

Sin hallazgos altos abiertos. Pendiente de Rouse para cerrar G1: aprobar las decisiones (P2 Boot 4.1.3, P3 PDFs en el
repo público, P4 paquete) y el hallazgo #25.
