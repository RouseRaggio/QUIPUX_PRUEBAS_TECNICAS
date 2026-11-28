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

Pendiente del informe del revisor.
