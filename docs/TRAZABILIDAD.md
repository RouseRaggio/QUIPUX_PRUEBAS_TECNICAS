# Matriz de trazabilidad

Requisito → implementación → verificación → estado. Una fila solo pasa a **Verificado** cuando su verificación se
ejecutó y la salida quedó pegada en el informe de la etapa correspondiente (`docs/informes/etapa-NN.md`). Al cierre
(G4) cada fila queda en **Verificado** o **No verificado** (con su motivo); ninguna en Pendiente.

**Fuentes**

| Código | Documento |
| --- | --- |
| PJ | `docs/enunciado/Prueba-Java-III.pdf` (prueba práctica: API `/lists` + front) |
| MIA | `docs/enunciado/Modulo-IA-Staff-III.pdf` (Ejercicios 1, 2 y 3 + entregables) |
| LOG | `docs/enunciado/PLANTILLA-AI-LOG.pdf` (estructura obligatoria del AI-LOG) |
| TEO | `docs/enunciado/Teorica-Staff-III.pdf` (16 preguntas, sin ejecutar código) |
| Correo | Correo de la convocatoria. Fuente documental que **no se versiona** (resolución de G1): sus 6 entregables se tomaron del plan de ejecución y coinciden con los 5 entregables de MIA + el repositorio de PJ. |
| Rol | Especificación de rol del plan (Java 21, capas, excepciones centralizadas, README) |

Los PDFs están en `docs/enunciado/` **solo en la copia local**: la carpeta está en `.gitignore` por la resolución P3 de G1
(los documentos de la evaluación no se publican).

## Requisitos obligatorios

| ID | Requisito | Fuente | Implementación prevista | Verificación prevista | Estado |
| --- | --- | --- | --- | --- | --- |
| R1 | Refactor POO de `Equipo`: clases `Equipo`, `Jugador`, separación de responsabilidades; compila y conserva el comportamiento observable | MIA Ej. 1 (1 y 3) | `ejercicio1-refactor-equipo/src/equipo/*` | `verificar.ps1` y `verificar.sh` compilan original y refactor y comparan salidas: idénticas | **Verificado** (`docs/informes/etapa-07.md`: ambos "Salida idéntica"; ambos fallan con exit 1 al romper la salida) |
| R2 | AI-LOG Ej. 1: prompt usado, respuesta/código relevante de la IA, ≥ 1 sugerencia rechazada con motivo, ≥ 1 aceptada con motivo, explicación con mis palabras | MIA Ej. 1 (2), LOG | `AI-LOG.md` § Ej. 1 + `docs/ai-evidencia/s1.md` | El AI-LOG trae el prompt literal de Rouse **y** el prompt delegado al subagente, con la cadena Rouse → orquestador → subagente explicada; cada sugerencia citada existe en `s1.md` (revisión G3) | **Verificado** (AI-LOG § Ej. 1: prompt de Rouse y prompt delegado, respuesta de la IA, aceptado y rechazado con motivo, explicación con palabras de Rouse) |
| R3 | API con Maven, JPA y Java 21: `POST /lists`, `GET /lists`, `GET /lists/{listName}`, `DELETE /lists/{listName}` | PJ 1, Rol | `ListaReproduccionController` → `Service` → `Repository` | Test de ciclo completo + colección Postman | **Verificado** (etapas 3–6: 4 operaciones con tests de integración + newman 31/31) |
| R4 | `POST` correcto → `201 Created` con la URI (`Location`) y el contenido de la lista | PJ 1 | `ListaReproduccionController#crear` | `ControllerTest` (status, `Location`, cuerpo) + newman | **Verificado** (`ApiContratoVerificacionTest`, `ContratoJsonTest` con `Location` codificada, newman) |
| R5 | Nombre inválido (p. ej. `null`) → `400 Bad Request` | PJ 1 | `@NotBlank` en el DTO + `ManejadorErrores` | `ValidacionListaTest` parametrizado (null, "", "  ", caracteres prohibidos) | **Verificado** (`ValidacionListaTest` 20 casos; ruptura del `@Pattern` → 8 fallos) |
| R6 | Lista inexistente → `404 Not Found` en `GET /lists/{listName}` y en `DELETE` | PJ 1 | `ListaNoEncontradaException` → 404 | `ControllerTest` (GET) + `ListasApiIntegrationTest` (GET 404 y DELETE 404 explícitos) | **Verificado** (GET 404 y DELETE 404 en `ApiContratoVerificacionTest` + newman 06 y 10) |
| R7 | `DELETE` correcto → `204 No Content` | PJ 1 | `ListaReproduccionController#eliminar` | `ListasApiIntegrationTest` (204 y cuerpo vacío) + newman | **Verificado** (204 sin cuerpo en `ApiContratoVerificacionTest` + newman 09) |
| R8 | Representación JSON exacta: `nombre`, `descripcion`, `canciones[]` con `titulo`, `artista`, `album`, `anno`, `genero` | PJ 1 | DTOs `record` con `@JsonPropertyOrder` (ver contrato en `DECISIONES.md` §2) | `ContratoJsonTest`: `jsonPath` sobre todos los campos y su orden; el JSON literal del PDF → 201 | **Verificado** (`ContratoJsonTest`: campos, orden y JSON literal del PDF; ruptura del orden → falla) |
| R9 | Autenticación y autorización | PJ 1 | `SecurityConfig`: Basic sin sesión, roles USER (lee) y ADMIN (escribe) | Integración real 401/403 (sin `@WithMockUser`) + newman | **Verificado** (401: tests H1; 403: test H2 `lectorNoPuedeCrearLista`/`lectorNoPuedeBorrarLista` con ruptura detectada; curl y newman) |
| R10 | Persistencia en base de datos runtime (H2) | PJ 1 | Entidades JPA + `application.properties` | `@DataJpaTest` (cascada, UNIQUE) | **Verificado** (`ListaReproduccionRepositoryTest` 7 tests: cascada, orden, orphanRemoval, UNIQUE; 4 rupturas detectadas) |
| R11 | Arquitectura en capas: controladores, servicios, repositorios, entidades, DTOs | Rol | Paquetes `web`, `service`, `repository`, `domain`, `dto` | Revisión G2 (el controlador no importa entidades ni repositorios) + diagrama | **Verificado** (revisión G2: ningún import de `domain`/`repository` en `web`) |
| R12 | Manejo centralizado de excepciones y respuestas HTTP claras | Rol | `ManejadorErrores` (`@RestControllerAdvice`, `ProblemDetail` RFC 7807) | Tests de 400, 404, 409 y 500 comprueban `application/problem+json` | **Verificado** (400, JSON mal formado, 404, 409, 415 y 500 en `problem+json` con test; rupturas H8 detectadas) |
| R13 | Pruebas unitarias | PJ 1 | `src/test/**` | `mvnw verify` con la salida pegada | **Verificado** (`clean verify` 74/74, etapa 5) |
| R14 | Cliente REST configurado entregado (Postman o similar) | PJ 1 | `playlist-api/postman/playlist-api.postman_collection.json` | `npx newman run` en verde contra perfil `dev` | **Verificado** (etapa 6: newman 6.2.3, 10 requests, 31/31 aserciones, ejecutado por el orquestador) |
| R15 | Proyecto web con formularios que interactúan con la API | PJ 2 | `src/main/resources/static/` (Vue 3 vendorizado) | Guion E2E: crear, listar, buscar, borrar + capturas | **Verificado** (etapa 6: Vue 3.5.46; capturas 375/1280 revisadas; E2E del agente 37/37) |
| R16 | Repositorio GitLab/GitHub con los commits visibles | PJ (nota) | Repositorio en GitHub | `git log --oneline` en el informe final + URL | **Verificado** (push `2a13bd4..4643eea` sin force a github.com/RouseRaggio/QUIPUX_PRUEBAS_TECNICAS; historial con Conventional Commits) |
| R17 | Tests generados con IA de al menos `POST /lists` y `GET /lists/{listName}` (controlador o servicio), agregados al proyecto | MIA Ej. 2 (1) | `ListaReproduccionControllerTest`, `ListaReproduccionServiceTest` | `mvnw verify` + prompt y tanda original en `docs/ai-evidencia/s4.md` | **Verificado** (tanda IA 8/8, commit `e2ba2ab`, prompt en `s4.md`) |
| R18 | Análisis de cobertura de los tests generados y escenarios importantes faltantes | MIA Ej. 2 (2) | AI-LOG § Ej. 2 + `docs/ai-evidencia/huecos.md` | Reportes JaCoCo reales antes y después | **Verificado** (AI-LOG § Ej. 2: análisis de Rouse; JaCoCo 56,0 %/23,3 % (tanda IA) → 90,91 %/66,67 % al cerrar el Ej. 2; 75,19 %/33,33 % en HEAD por ``OpenApiConfig``, declarado) |
| R19 | ≥ 2 tests faltantes implementados **por la candidata** ("implementa tú mismo", con apoyo de IA permitido), en el proyecto y pasando | MIA Ej. 2 (3), Correo | ≥ 2 tests escritos por Rouse (T5a) + los de S5 en `ListasApiIntegrationTest`, `ValidacionListaTest`, `ListaReproduccionRepositoryTest` | `mvnw verify` + romper a propósito y ver fallar; el AI-LOG dice qué tests escribió Rouse y cómo | **Verificado** (etapa 5: H2 y H3 en `AutorizacionYCicloDeVidaTest`, versión de Rouse **con asistencia de ChatGPT**, declarada en el AI-LOG; el PDF permite apoyarse en IA. Reemplaza la versión de `d227ae5`, escrita entera por la IA. 3 rupturas detectadas: 403 vs 201, 403 vs 204 y 404 vs 200) |
| R20 | Ej. 3: pregunta hecha con el prompt literal del PDF, respuesta pegada en el AI-LOG, evaluación crítica de riesgos, decisiones tomadas y cómo se corrige | MIA Ej. 3, LOG | `docs/ai-evidencia/ej3-respuesta.md` + AI-LOG § Ej. 3 + `SEGURIDAD.md` + config de seguridad | AI-LOG con prompt literal, respuesta íntegra, tabla de riesgos y corrección (archivo:línea); búsqueda de secretos vacía fuera de `dev`/`test`; la app no arranca sin variables; consola H2 cerrada fuera de `dev` | **Verificado** (AI-LOG § Ej. 3 con prompt literal, respuesta íntegra y valoración de Rouse; `SEGURIDAD.md` aprobado por Rouse el 28-nov tras dos rondas de ajustes; CSRF, show-sql, Host y %2F verificados de forma experimental en `etapa-10.md` §6; código verificado en la etapa 4) |
| R21 | `AI-LOG.md` completo y honesto según la plantilla (encabezado, 3 ejercicios, reflexión final, autoría) | MIA Entregable 4, LOG | `AI-LOG.md` | Revisión G4: ninguna sección vacía ni borrador; porcentajes = JaCoCo; los prompts son los que Rouse usó, tal cual, más los delegados por el orquestador, identificados como tales | **Verificado** (AI-LOG completo según la plantilla, sin marcas de borrador; cifras corregidas tras la revisión G4, ``etapa-10.md``) |
| R22 | README con instalación, arquitectura, pruebas y sección **"Autoría IA"** | MIA Entregable 5, Correo, Rol | `README.md` | Clon limpio en Windows siguiendo solo el README | **Verificado** (etapa 10: clon limpio desde GitHub siguiendo solo el README: verify 74/74, spring-boot:run dev, newman 31/31, verificar.ps1) |
| R23 | Prueba teórica: 16 preguntas respondidas razonando, sin ejecutar código | TEO | `TEORICA.md` (escrita a mano por Rouse) | 16/16 respondidas; si se pide revisión a una IA, queda anotado en el AI-LOG | **No verificado por el orquestador**: Rouse decidió hacer y entregar la teórica por su cuenta (28-nov-2026). Si `TEORICA.md` se agrega al repositorio, se verifica 16/16 |

## Diferenciadores (solo después de G3)

| ID | Diferenciador | Implementación prevista | Verificación prevista | Estado |
| --- | --- | --- | --- | --- |
| D1 | OpenAPI 3 + Swagger UI con esquema Basic | `springdoc-openapi` + `OpenApiConfig` | `/v3/api-docs` → 200; Swagger UI autentica y ejecuta | **Verificado** (etapa 9: /v3/api-docs 200 con basicAuth, /lists y ejemplo del PDF; Swagger UI 200; /lists sigue en 401) |
| D2 | CI en GitHub Actions (Ubuntu y Windows) + JaCoCo como artefacto | `.github/workflows/ci.yml` | Ejecución en verde en ambos sistemas (enlace en el README) | **Verificado** (CI run 46206477207: ubuntu-latest y windows-latest en verde, 74/74 tests y "Salida idéntica" en ambos) |
| D3 | Diagramas de capas y entidad-relación | Mermaid en `README.md` y `docs/arquitectura.md` | Se dibujan en GitHub | **Verificado** (GitHub dibuja los 3 diagramas de `docs/arquitectura.md`: 3 iframes de Mermaid sin errores; captura en `docs/ai-evidencia/capturas/arquitectura-github.jpg`) |
| D4 | Front moderno, responsive y accesible | `static/styles.css` | Revisión a 375 px y 1280 px; navegación con teclado | **Verificado** (rediseño posterior a G4, merge `47e5260`: E2E 37/0, contraste AA en 52 pares en modo claro y oscuro, sin scroll horizontal de 375 a 2560 px, capturas `front-despues-*.png`; `etapa-06.md`) |
| D5 | Historial de commits profesional | Conventional Commits, un cambio lógico por commit | `git log` revisado en G4 | **Verificado** (dictamen del revisor G4: Conventional Commits, sin force push ni secretos; ``git log`` en ``etapa-10.md``) |

## Cobertura de la matriz por fuente

| Fuente | Puntos del documento | Filas |
| --- | --- | --- |
| PJ 1 (API) | 4 operaciones, 201/400/404/204, JSON, autenticación/autorización, H2, cliente REST, pruebas unitarias | R3–R10, R13, R14 |
| PJ 2 (web) | Formularios que interactúan con la API | R15 |
| PJ nota | Repositorio con commits | R16 |
| MIA Ej. 1 | Refactor, prompt, rechazada, aceptada, compila y mismo comportamiento | R1, R2 |
| MIA Ej. 2 | Tests IA (POST, GET/{listName}), análisis de cobertura, ≥ 2 tests propios pasando | R17, R18, R19 |
| MIA Ej. 3 | Respuesta pegada, riesgos, corrección | R20 |
| MIA Entregables 1–5 | Refactor, tests, análisis de seguridad, AI-LOG, "Autoría IA" | R1, R17–R19, R20, R21, R22 |
| LOG | Encabezado, secciones por ejercicio, reflexión final, autoría | R2, R18, R20, R21 |
| TEO | Preguntas 1–16 | R23 |
| Rol | Java 21, capas, excepciones centralizadas, README | R3, R11, R12, R22 |

Cada bloque de los documentos tiene fila. Tras la revisión G1 se precisaron sub-requisitos que antes no tenían una
verificación explícita: "implementa tú mismo" del Ej. 2 (R19), el prompt literal y la respuesta pegada del Ej. 3 (R20),
la "respuesta/código relevante de la IA" del Ej. 1 (R2) y el DELETE 404 en JUnit (R6). R23 se agregó respecto del plan
original, que no tenía fila para la teórica. La fuente "Correo" sigue sin estar en el repositorio.
