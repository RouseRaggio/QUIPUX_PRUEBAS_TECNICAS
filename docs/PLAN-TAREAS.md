# Plan de tareas

Reparto de trabajo por agente. Cada tarea declara **qué archivos puede tocar**. Algunos archivos pasan por más de una
tarea (`pom.xml`: T2 y T7; `application*.properties`: T2 y T3; `src/test/resources`: T3 y T5), pero siempre en
secuencia, nunca en paralelo: las dependencias de abajo lo garantizan. Las reglas de contrato y de versiones están en `docs/DECISIONES.md` (en particular la §1.1, cambios de
Spring Boot 4) y se aplican a todas las tareas.

## Dependencias

```mermaid
flowchart LR
  G1{{G1 aprobada}} --> S1[S1 refactor-poo]
  G1 --> S2[S2 api-core]
  S2 --> S3[S3 seguridad]
  S3 --> G2{{G2}}
  G2 --> S4[S4 tests-ia]
  S4 --> H[Rouse ordena huecos.md]
  H --> R[Rouse escribe ≥ 2 tests]
  H --> S5[S5 tests-cobertura]
  R --> G3
  G2 --> S6[S6 front-postman]
  S5 --> G3{{G3}}
  S6 --> G3
  S1 --> G3
  G3 --> S7[S7 docs-ci]
  G3 --> E8[Etapa 8: SEGURIDAD.md + AI-LOG]
  S7 --> G4{{G4}}
  E8 --> G4
```

- S1 y S2 corren en paralelo (carpetas distintas).
- S3 empieza cuando S2 entrega el controlador y `mvnw verify` está en verde.
- S3 necesita `docs/ai-evidencia/ej3-respuesta.md` (pregunta del Ej. 3 hecha por Rouse en la etapa 0).
- S4 y S6 necesitan G2. S5 necesita `huecos.md` ordenado por riesgo y aprobado por Rouse.
- S7 solo después de G3. Si una etapa se pasa más de 30 minutos, se recortan diferenciadores, nunca lo obligatorio.

## Tareas

| Tarea | Agente | Archivos que puede tocar | Requisitos | Salida verificable |
| --- | --- | --- | --- | --- |
| T1 Refactor POO | `refactor-poo` | `ejercicio1-refactor-equipo/src/**`, `verificar.sh`, `verificar.ps1`, `docs/ai-evidencia/s1.md` | R1, R2 (evidencia) | `verificar.ps1` y `verificar.sh` dicen "idéntica" |
| T2 API base | `api-core` | `playlist-api/src/main/java/**/{domain,repository,dto,service,web}/**`, `application.properties` (sin seguridad), `pom.xml` (solo surefire/Mockito), tests propios de verificación en `src/test/java/**/web/` y `**/service/` con nombres distintos a los de T4 | R3–R8, R10–R12 | `mvnw verify` con `spring-security-test` (`user(...)` + `csrf()`); `curl` solo para los GET con el usuario que genera Spring; POST/DELETE con `curl` se verifican en T3 |
| T3 Seguridad | `seguridad` | `playlist-api/src/main/java/**/security/**`, `application*.properties`, `src/test/resources/application-test.properties` | R9, R20 (código) | `curl` 401/403/201; la app no arranca sin variables; búsqueda de secretos vacía |
| T4 Tanda IA | `tests-ia` | `ListaReproduccionControllerTest`, `ListaReproduccionServiceTest`, `docs/ai-evidencia/s4.md` | R17 | `mvnw verify` + tanda guardada sin editar |
| T5a Tests propios | **Rouse** (puede apoyarse en IA) | ≥ 2 tests de `huecos.md`, en `ListasApiIntegrationTest` u otra clase acordada | R19 | Pasan, y fallan si se rompe lo que prueban; el AI-LOG dice cuáles y cómo se escribieron |
| T5b Cobertura | `tests-cobertura` | `src/test/java/**` salvo los dos archivos de T4 y los de T5a; `docs/ai-evidencia/cobertura-*.md` | R18, R19 | JaCoCo antes/después + prueba de romper y ver fallar |
| T6 Front + Postman | `front-postman` | `src/main/resources/static/**`, `playlist-api/postman/**`, `docs/ai-evidencia/s6.md` | R14, R15, D4 | `newman` en verde; E2E en el navegador a 375 y 1280 px |
| T7 Docs + CI | `docs-ci` | `config/OpenApiConfig.java`, `pom.xml` (springdoc), `SecurityConfig` (solo las 2 rutas de D1 en la cadena 3, DECISIONES.md §6), `.github/**`, `docs/arquitectura.md` | D1, D2, D3 | Swagger UI operativo; CI verde en Ubuntu y Windows |

Notas para T2: el esqueleto ya incluye `spring-boot-starter-security`, así que toda ruta exige autenticación y CSRF está
activo hasta T3. S2 **no** desactiva la seguridad ni CSRF para probar: sus tests usan `spring-security-test`
(`.with(user("admin").roles("ADMIN"))` y `.with(csrf())`), y con `curl` solo comprueba los GET con el usuario que Spring
genera al arrancar. Además, configura Mockito como agente de Java en `maven-surefire-plugin` tal como dice
DECISIONES.md §8 (con `@{argLine}` para no perder JaCoCo) y comprueba que `jacoco.csv` no queda en cero.

Notas para T3: además de la configuración, adapta los tests de verificación de T2 a la seguridad real
(`@Import(SecurityConfig.class)`, `@ActiveProfiles("test")`, `httpBasic(...)`) y agrega `@ActiveProfiles("test")` a
`PlaylistApiApplicationTests`; si no, fallan en cuanto el perfil base exige variables.

## Prompts de tarea

Los envía el orquestador al lanzar cada agente. Se guardan tal cual en `docs/ai-evidencia/<agente>.md`.

**T1 · refactor-poo**
```text
Refactoriza ejercicio1-refactor-equipo/original/Equipo.java aplicando POO (Equipo, Jugador, separación de
responsabilidades). Antes de escribir código, propón en docs/ai-evidencia/s1.md al menos 4 diseños alternativos
(herencia por posición, Builder, Strategy para reportes, Lombok, enum…) con pros y contras, y espera la elección de
Rouse. Requisitos: Java 21 sin dependencias; verificar.sh y verificar.ps1 compilan el original y el refactor y comparan
sus salidas, que deben ser idénticas. Salida de referencia del original (ejecutada el 28-nov-2026):
Equipo A - Titulos: 5 - Total jugadores: 5 / Titular: Juan (Delantero) / Titular: Pedro (Portero) /
Titular: Luis (Defensa) / Suplente: Mario (Mediocampo) / Suplente: Ana (Delantero)
```

**T2 · api-core**
```text
Implementa en playlist-api (Spring Boot 4.1.3, Java 21; el esqueleto, el pom y el wrapper ya existen) lo definido en
docs/DECISIONES.md §2–§5: entidades ListaReproduccion y Cancion, repositorio con @EntityGraph, DTOs record con los
nombres exactos del contrato, servicio transaccional con el mapeo, controlador /lists (POST 201 + Location codificada,
GET, GET/{listName}, DELETE 204) y ManejadorErrores con ProblemDetail (400 con errores por campo, 404, 409; las
excepciones inesperadas se registran y devuelven 500 sin detalles internos). No configures seguridad. Sigue la §1.1
(cambios de Boot 4). Configura Mockito como agente en surefire. Verifica con mvnw verify y con curl contra la app.
```

**T3 · seguridad**
```text
Aplica docs/DECISIONES.md §6 y §7 y las correcciones del análisis de docs/ai-evidencia/ej3-respuesta.md: Basic sin
sesión; USER lee y ADMIN crea y borra; denyAll por defecto; BCrypt; usuarios desde variables de entorno validados con
@Validated (la app no arranca sin ellos); credenciales del datasource por variables; perfil dev con valores de demo
marcados SOLO LOCAL; consola H2 solo en dev con su propia SecurityFilterChain. 401 y 403 en problem+json; sin
WWW-Authenticate si llega X-Requested-With. No cambies el contrato. Verifica 401, 403 y 201 con curl, y que la app
falla al arrancar sin variables (pega el mensaje de error).
```

**T4 · tests-ia (tanda generada del Ej. 2)**
```text
Para ListaReproduccionController y ListaReproduccionService genera pruebas con JUnit 5 y Mockito: @WebMvcTest para
POST /lists y GET /lists/{listName}, y Mockito puro para el servicio. Incluye el caso feliz y el error principal de
cada endpoint (201 con Location, 400 nombre null, 200, 404). No agregues otros casos. Usa @MockitoBean (Boot 4),
@ActiveProfiles("test"), @Import(SecurityConfig.class) y httpBasic(...) con las credenciales de
application-test.properties.
Guarda este prompt y los tests tal como los generaste en docs/ai-evidencia/s4.md.
```

**T5 · tests-cobertura**
```text
1) Ejecuta solo la tanda generada (.\mvnw.cmd verify "-Dtest=ListaReproduccionControllerTest,ListaReproduccionServiceTest")
y copia los porcentajes reales de JaCoCo (líneas y ramas por paquete, desde target/site/jacoco/jacoco.csv) en
docs/ai-evidencia/cobertura-antes.md. 2) Implementa los tests de
docs/ai-evidencia/huecos.md aprobados por Rouse, en su orden de riesgo, salvo los que Rouse escribe (T5a). 3) Rompe a propósito lo que prueba cada test
nuevo, confirma que falla (pega la salida) y restáuralo. 4) Mide de nuevo y guarda cobertura-despues.md. No edites la
tanda de T4.
```

**T6 · front-postman**
```text
Crea un front Vue 3 vendorizado (static/vendor), servido en /: login, listado, formulario de creación con canciones
dinámicas, búsqueda por nombre, borrado con confirmación, y método, código HTTP y Location de la última petición.
Responsive (375 px a 1440 px), accesible (etiquetas, foco visible, teclado) y con mensajes de validación por campo a
partir de "errores". Credenciales solo en memoria. Envía X-Requested-With. Crea la colección Postman con variables
(baseUrl, usuarios) y requests con tests: crear 201, duplicado 409, nombre null 400, listar 200, obtener 200,
inexistente 404, USER crea 403, sin credenciales 401, borrar 204, borrar de nuevo 404. Verifícala con
npx newman run contra la app en perfil dev.
```

**T7 · docs-ci (después de G3)**
```text
1) Agrega springdoc-openapi 3.1.1: OpenApiConfig con título, versión, esquema basicAuth y ejemplos del contrato;
Swagger UI accesible y con autenticación. 2) Crea .github/workflows/ci.yml con matriz ubuntu-latest y windows-latest,
Temurin 21, caché de Maven, mvnw verify y el reporte JaCoCo como artefacto. 3) Escribe docs/arquitectura.md con
diagramas Mermaid de capas, entidad-relación y la secuencia de POST /lists con seguridad. No cambies el contrato ni el
comportamiento.
```
