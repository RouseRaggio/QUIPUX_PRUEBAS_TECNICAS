# Prueba técnica — Desarrollador IA (Staff III)

[![CI](https://github.com/RouseRaggio/QUIPUX_PRUEBAS_TECNICAS/actions/workflows/ci.yml/badge.svg)](https://github.com/RouseRaggio/QUIPUX_PRUEBAS_TECNICAS/actions/workflows/ci.yml)

Candidata: **Rouse Raggio**. Entregables:

| Entregable | Dónde |
| --- | --- |
| Ej. 1: refactor POO de `Equipo` | [`ejercicio1-refactor-equipo/`](ejercicio1-refactor-equipo) |
| API REST `/lists` (Java 21, Spring Boot 4.1.3, JPA, H2, seguridad) con sus tests | [`playlist-api/`](playlist-api) |
| Front web (Vue 3) con formularios que consumen la API | `playlist-api/src/main/resources/static/`, servido en `/` |
| Cliente REST configurado (Postman) | [`playlist-api/postman/`](playlist-api/postman) |
| Ej. 2: tests generados por IA + análisis de cobertura + tests propios | [`AI-LOG.md`](AI-LOG.md) § Ej. 2 y [`docs/informes/etapa-05.md`](docs/informes/etapa-05.md) |
| Ej. 3: análisis de seguridad | [`SEGURIDAD.md`](SEGURIDAD.md) |
| Bitácora de IA | [`AI-LOG.md`](AI-LOG.md) |
| Trazabilidad requisito → implementación → verificación | [`docs/TRAZABILIDAD.md`](docs/TRAZABILIDAD.md) |
| Decisiones técnicas (ADR) | [`docs/DECISIONES.md`](docs/DECISIONES.md) |

## Requisitos

- **JDK 21** (por ejemplo Temurin 21). Comprobar con `java -version`.
- No hace falta instalar Maven: se usa el Maven Wrapper (`mvnw.cmd` en Windows, `./mvnw` en Linux o macOS).
- Opcional: Node.js, solo para ejecutar la colección de Postman con `newman`.

## Instalación y ejecución en Windows (PowerShell)

```powershell
git clone https://github.com/RouseRaggio/QUIPUX_PRUEBAS_TECNICAS.git
cd QUIPUX_PRUEBAS_TECNICAS\playlist-api
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

`verify` compila, ejecuta los 74 tests y genera el reporte de cobertura. Con la app en marcha:

| Qué | URL | Credenciales (perfil `dev`, **solo local**) |
| --- | --- | --- |
| Front | http://localhost:8080/ | `admin` / `admin-demo-solo-local` (crea y borra), `lector` / `lector-demo-solo-local` (solo lee) |
| Swagger UI | http://localhost:8080/swagger-ui/index.html | Botón "Authorize" con las mismas credenciales |
| OpenAPI | http://localhost:8080/v3/api-docs | Público |
| Consola H2 | http://localhost:8080/h2-console/ | Solo `admin`. JDBC URL `jdbc:h2:mem:playlistdb`, usuario `demo_db`, clave `demo-db-solo-local` |

> **El perfil `dev` es solo para el equipo local.** Trae credenciales de demostración y la consola H2. Sin perfil, la
> app **no arranca** si faltan las variables de entorno: es intencional
> ([`SEGURIDAD.md`](SEGURIDAD.md), DECISIONES §7).

Ejecución sin perfil `dev`, con credenciales propias:
```powershell
$env:DB_URL="jdbc:h2:mem:playlistdb"; $env:DB_USUARIO="app"; $env:DB_CLAVE="<clave>"
$env:APP_SEGURIDAD_ADMIN_USUARIO="admin"; $env:APP_SEGURIDAD_ADMIN_CLAVE="<clave>"
$env:APP_SEGURIDAD_LECTOR_USUARIO="lector"; $env:APP_SEGURIDAD_LECTOR_CLAVE="<clave>"
.\mvnw.cmd spring-boot:run
```

## API `/lists`

| Método | URI | Éxito | Errores | Rol |
| --- | --- | --- | --- | --- |
| `POST` | `/lists` | `201` + `Location` + la lista | `400` nombre inválido, `409` duplicado, `415` si no es JSON | ADMIN |
| `GET` | `/lists` | `200` + array | — | USER o ADMIN |
| `GET` | `/lists/{listName}` | `200` + la lista | `404` | USER o ADMIN |
| `DELETE` | `/lists/{listName}` | `204` | `404` | ADMIN |

Comunes: `401` sin credenciales y `403` si el rol no alcanza. Todos los errores salen en `application/problem+json`
(RFC 9457). El 400 trae un mapa `errores` por campo. Representación JSON, exacta del PDF:

```json
{ "nombre": "Lista 1", "descripcion": "Lista de canciones de Spotify",
  "canciones": [ { "titulo": "", "artista": "", "album": "", "anno": "", "genero": "" } ] }
```

## Arquitectura

```mermaid
flowchart LR
  C([Cliente / front Vue]) --> S[security<br/>3 cadenas, Basic, BCrypt]
  S --> W[web<br/>Controller + ManejadorErrores]
  W --> SV[service<br/>@Transactional + mapper]
  SV --> R[repository<br/>JPA + @EntityGraph]
  R --> D[(domain<br/>ListaReproduccion 1—N Cancion<br/>H2 en memoria)]
  W -. dto .- SV
```

- **Capas:** el controlador nunca ve entidades; el servicio devuelve DTOs (`record`).
- **Errores:** centralizados en un `@RestControllerAdvice` (RFC 9457).
- **Seguridad:** HTTP Basic sin sesión, USER lee y ADMIN escribe, `denyAll()` por defecto, consola H2 solo en `dev`.
- **Diagramas completos** (capas, entidad-relación y secuencia de `POST /lists` con seguridad):
  [`docs/arquitectura.md`](docs/arquitectura.md).
- **Decisiones y alternativas descartadas:** [`docs/DECISIONES.md`](docs/DECISIONES.md).

## Pruebas

```powershell
cd playlist-api
.\mvnw.cmd verify                                   # 74 tests + reporte JaCoCo
start target\site\jacoco\index.html                 # cobertura actual: 75,19 % líneas, 33,33 % ramas (ver AI-LOG § Ej. 2)
```

| Clase | Qué prueba | Autoría |
| --- | --- | --- |
| `ListaReproduccionControllerTest`, `ListaReproduccionServiceTest` | Tanda del Ej. 2: POST y GET por nombre | Generada por IA (sin editar) |
| `AutorizacionYCicloDeVidaTest` | **Tests adicionales del Ej. 2**: H2 (403 por rol) y H3 (DELETE 204 → 404 → 404) | Rouse, con asistencia de ChatGPT |
| `ListasApiIntegrationTest`, `ManejadorErroresTest`, `ValidacionListaTest`, `ContratoJsonTest`, `ListaReproduccionRepositoryTest`, `ListaReproduccionServiceCarreraTest` | Huecos H1 y H4–H8 priorizados por Rouse: 401, errores, validaciones, contrato JSON, persistencia y carrera de duplicados | IA, con ruptura controlada |
| `ApiContratoVerificacionTest` | Aceptación del contrato de la API | IA |

Cada grupo de tests nuevo se validó **rompiendo a propósito** el código que prueba y comprobando que falla
([`docs/informes/etapa-05.md`](docs/informes/etapa-05.md)).

Postman / newman (con la app en perfil `dev`):
```powershell
npx --yes newman@6.2.3 run postman\playlist-api.postman_collection.json
```

Ej. 1 (compara la salida del original y del refactor):
```powershell
cd ejercicio1-refactor-equipo
.\verificar.ps1        # Windows: "Salida idéntica"
bash verificar.sh      # Linux, macOS o Git Bash
```

## Autoría IA

El proyecto se desarrolló con **Claude Code**. Un orquestador (**Claude Opus 5.5**) planificó, repartió tareas
acotadas, integró y verificó. Subagentes (**Claude Sonnet 5.5** y **Opus 5.5**) implementaron, y un revisor de IA
independiente auditó cada puerta de calidad. Rouse usó además **ChatGPT** para completar sus tests H2 y H3, y un chat independiente para el Ej. 3. El detalle y la reflexión están en [`AI-LOG.md`](AI-LOG.md).

| Parte | Asistida por IA | Hecho por Rouse |
| --- | --- | --- |
| Decisiones (versiones, contrato, seguridad, P1–P8), aprobación de cada puerta | La IA propuso opciones | Decidió y aprobó |
| Ej. 1 | Las 9 alternativas y el código | Eligió qué aceptar y qué rechazar, con su motivo |
| API, seguridad, front, Postman, CI, Swagger | Código | Revisión y aprobación |
| Ej. 2 | La tanda generada, el análisis de cobertura y los tests de H1 y H4–H8 | Priorizó los huecos; escribió H2 y H3 con asistencia de ChatGPT |
| Ej. 3 | La respuesta analizada y la redacción de `SEGURIDAD.md` | Hizo la pregunta en un chat independiente; revisó el análisis, pidió ajustes y su verificación experimental, y lo aprobó |
| Documentación (`docs/`, `SEGURIDAD.md`, este README) | Redacción | Revisión |
| Secciones "con mis palabras" del AI-LOG | — | Escritas a mano |
| Prueba teórica | — | Entregada por separado por Rouse |

Los errores que cometió la IA, y cómo se detectaron, están en
[`docs/ai-evidencia/fallos.md`](docs/ai-evidencia/fallos.md). Los prompts y las respuestas, en
[`docs/ai-evidencia/`](docs/ai-evidencia).

## Estructura del repositorio

```
├── README.md, AI-LOG.md, SEGURIDAD.md, CLAUDE.md
├── .github/workflows/ci.yml          # Ubuntu + Windows
├── docs/
│   ├── DECISIONES.md, TRAZABILIDAD.md, PLAN-TAREAS.md, arquitectura.md
│   ├── informes/etapa-NN.md          # evidencia de cada etapa (comandos y salidas reales)
│   └── ai-evidencia/                 # prompts, respuestas, cobertura, fallos de la IA
├── ejercicio1-refactor-equipo/       # original/, src/equipo/, verificar.ps1, verificar.sh
└── playlist-api/                     # pom.xml, mvnw, src/, postman/
```
