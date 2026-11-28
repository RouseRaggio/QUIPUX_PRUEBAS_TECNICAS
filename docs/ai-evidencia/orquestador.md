# Orquestador — prompt y evidencia

- Asistente: Claude Code (aplicación de escritorio, pestaña Code) con Claude Opus 5.5 como sesión principal.
- Prompt de rol: el bloque de `CLAUDE.md`, copiado del plan de ejecución.
- Entrada de la sesión de las etapas 1 y 2 (28-nov-2026): el plan de ejecución en Markdown y los 4 PDFs del enunciado,
  adjuntos sin instrucción adicional.

## Etapas 1 y 2 — qué hizo el orquestador

1. Leyó los 4 PDFs y el plan; comprobó el entorno (`java -version` → 21.0.9, git 2.52, Node 24, sin Maven).
2. Consultó versiones reales (Spring Initializr y `maven-metadata.xml`) antes de fijar el stack. Encontró que la
   versión del plan (Boot 3.5.x) ya no se publica → propuso Boot 4.1.3 (fallos.md #1).
3. Generó el esqueleto con Spring Initializr (Boot 4.1.3, Java 21, `web, data-jpa, validation, security, h2`) y lo
   limpió: quitó `HELP.md`, `templates/` y los metadatos vacíos del `pom.xml`; agregó JaCoCo 0.8.16.
4. Escribió `TRAZABILIDAD.md` (R1–R23, D1–D5), `DECISIONES.md`, `PLAN-TAREAS.md`, los 8 agentes de `.claude/agents/` y
   `CLAUDE.md`.
5. Transcribió `original/Equipo.java` desde el PDF y lo ejecutó para fijar la salida de referencia.
6. Ejecutó `mvnw dependency:go-offline`, precargó springdoc 3.1.1 y ejecutó `mvnw verify` sobre el esqueleto.

## Propuestas descartadas por el orquestador

- Mantener Boot 3.5.16 (como decía el plan): descartado, sin parches OSS desde junio de 2026.
- Boot 4.2.0 (la más nueva): descartada, publicada hace 9 días junto con springdoc 3.2.1.
- Escribir el Maven Wrapper a mano: descartado en favor del generado por Initializr.
- Separar DTOs de petición y respuesta, e interfaz + `Impl` para el servicio: descartado (ADR-03).
