# AI-LOG — Bitácora de uso de Inteligencia Artificial

**Candidato:** Rouse Raggio **Nivel:** ☐ Staff I/II ☒ Staff III ☐ Senior **Fecha:** 28-nov-2026

**Asistentes de IA usados:**

- Claude Code (aplicación de escritorio), con **Claude Opus 5.5** como orquestador (planifica, reparte, integra y verifica) y como revisor independiente en cada puerta (contexto limpio, sin herramientas de edición e instruido para solo reportar).
- **Claude Sonnet 5.5** y **Claude Opus 5.5** como subagentes implementadores. Opus se usó en las tareas donde los filtros de Sonnet cortaron la ejecución (`fallos.md` #9).
- **ChatGPT**: Rouse lo usó para completar las peticiones HTTP y las aserciones de MockMvc de sus tests H2 y H3 (Ej. 2).
- Ej. 3: **Claude, modelo Claude Opus 5.5**. La fecha de esta interacción se registra como **28-nov-2026**, conforme a la fecha consignada en el encabezado de esta bitácora.

**Esquema de trabajo (en una línea):** Rouse decide; un orquestador de IA reparte tareas acotadas con un contrato fijo (docs/DECISIONES.md) a subagentes; un revisor de IA independiente audita cada puerta; nada se da por bueno sin una salida ejecutada y pegada en `docs/informes/`.

---

## Ejercicio 1 — Refactor asistido con criterio

**Prompt(s) usado(s):**

- Prompt de Rouse al orquestador: el plan de ejecución más los PDFs (sesión del 28-nov-2026), y después sus elecciones, transcritas en docs/ai-evidencia/s1.md §7.
- Prompt delegado al subagente `refactor-poo` (Sonnet 5.5), literal en `docs/ai-evidencia/s1.md` §1:
  ```text
  Refactoriza ejercicio1-refactor-equipo/original/Equipo.java aplicando POO (Equipo, Jugador, separación de
  responsabilidades). Antes de escribir código, propón en docs/ai-evidencia/s1.md al menos 4 diseños alternativos
  (herencia por posición, Builder, Strategy para reportes, Lombok, enum…) con pros y contras, y espera la elección de
  Rouse. Requisitos: Java 21 sin dependencias; verificar.sh y verificar.ps1 compilan el original y el refactor y
  comparan sus salidas, que deben ser idénticas.
  ```

**Respuesta / código relevante de la IA:**

- La IA propuso 9 alternativas (A1–A9), con esqueleto, pros y contras (`s1.md` §3).
- Recomendó **A2 + A3 + A4 + A9** sobre A1: `record Jugador`, `enum Posicion`, `ReporteEquipo` aparte, e inmutabilidad con validación. También recomendó **conservar `estadio`** como campo sin imprimir.
- Código final: `ejercicio1-refactor-equipo/src/equipo/{Equipo,Jugador,Posicion,ReporteEquipo,Main}.java`.

**¿Qué acepté y por qué?**

- A2 `record Jugador`, A3 `enum Posicion` (con `etiqueta()` para conservar el texto exacto) y A4 `ReporteEquipo` separado.

Acepté las propuestas de utilizar una clase `Jugador` para encapsular los datos de cada jugador, un `enum Posicion` para representar las posiciones y una clase `ReporteEquipo` para separar la generación de reportes de la lógica principal. Consideré que estas alternativas mejoraban la organización del código, reducían responsabilidades concentradas en una sola clase y hacían más sencillo mantener el programa.

**¿Qué rechacé o corregí y por qué?**

- Rechacé A5 (Strategy), A6 (herencia por posición), A7 (Builder) y A8 (Lombok). Motivo, literal de Rouse: *"Rechacé las alternativas que agregaban complejidad sin aportar beneficios proporcionales al problema. Mi criterio fue priorizar simplicidad, cohesión y mantenibilidad, utilizando las capacidades nativas de Java 21. Considero que los patrones de diseño deben aplicarse cuando existe una necesidad real y no solamente para hacer la solución aparentemente más sofisticada."*
- Rechacé también **A9**, que la IA sí recomendaba, y **eliminé `estadio`**, aunque la IA recomendaba conservarlo.

Rechacé parcialmente la alternativa A9, específicamente la incorporación de validaciones adicionales que impedían registrar una cantidad negativa de títulos. Aunque validar ese dato podría parecer una mejora, modificaría el comportamiento observable del programa original. El objetivo del ejercicio era aplicar POO conservando la salida y el comportamiento existentes, no introducir nuevas reglas de negocio. También consideré innecesario conservar atributos que no participan en ninguna operación ni en la salida del programa, como `estadio`, si no tienen una responsabilidad concreta en el diseño final.

**Verificación:** `verificar.ps1` y `verificar.sh` dicen "Salida idéntica". Al romper a propósito la salida, ambos fallan con exit 1 y muestran el diff (docs/informes/etapa-07.md).

**Explicación con mis palabras (¿entiendo lo que entrego?):** La refactorización consiste en separar las responsabilidades del programa. En lugar de mantener todos los datos y operaciones dentro del método `main`, utilicé clases que representan elementos reales del dominio. `Equipo` administra la información del equipo, `Jugador` representa a cada integrante y `Posicion` permite manejar las posiciones mediante valores definidos. La generación de reportes queda separada de la administración de los datos. Esto permite tener un código más organizado, reutilizable y fácil de mantener, conservando el comportamiento original.

---

## Ejercicio 2 — Tests generados por IA + análisis de cobertura

**Prompt(s) usado(s):**

- Prompt de Rouse: aprobación de la puerta G2 ("Apruebo G2"), que según el plan desencadena la tanda de tests.
- Prompt utilizado con ChatGPT para completar H2 y H3 (registrado por Rouse):

````text
# Role: Senior Java Test Engineer

Act as a senior Java test engineer specialized in Spring Boot, JUnit 5, MockMvc, Spring Security, and integration testing.

## 1. Project context

I am developing a REST API for managing playlists using:

- Java 21
- Spring Boot
- Spring Data JPA
- H2 in-memory database
- JUnit 5
- Spring Security with HTTP Basic authentication
- MockMvc for HTTP integration tests

The API exposes the following endpoints:

- `POST /lists`: Create a playlist.
- `GET /lists`: Retrieve all playlists.
- `GET /lists/{listName}`: Retrieve a playlist by name.
- `DELETE /lists/{listName}`: Delete a playlist.

The application uses two roles:

- ADMIN: Can create, read, and delete playlists.
- USER (LECTOR): Can read playlists but cannot create or delete them.

## 2. Your task

Help me complete the following integration tests in:

`playlist-api/src/test/java/com/prueba/playlist/web/AutorizacionYCicloDeVidaTest.java`

The class already contains:

- Spring Boot test annotations.
- MockMvc injection.
- HTTP Basic authentication constants for ADMIN and LECTOR.
- Four test method signatures with TODO comments.

Do not replace the existing test architecture or modify unrelated tests.

## 3. Required scenarios

### H2 — Authorization by roles

**Test 1: lectorNoPuedeCrearLista**

Verify that:

1. A user with the LECTOR role attempts to create a playlist.
2. The API returns HTTP 403 Forbidden.
3. The response uses `application/problem+json`, if that is the configured error contract.
4. The playlist was not created, verified by querying it as ADMIN and receiving HTTP 404.

**Test 2: lectorNoPuedeBorrarLista**

Verify that:

1. ADMIN creates a playlist successfully.
2. LECTOR attempts to delete that playlist.
3. The API returns HTTP 403 Forbidden.
4. The playlist still exists and can be retrieved.

**Test 3: lectorPuedeLeer**

Verify that:

1. ADMIN creates a playlist.
2. LECTOR can retrieve all playlists with HTTP 200.
3. LECTOR can retrieve the specific playlist with HTTP 200.

### H3 — DELETE lifecycle

**Test 4: borrarDevuelve204YLuegoLaListaYaNoExiste**

Verify that:

1. ADMIN creates a playlist and receives HTTP 201 Created.
2. ADMIN deletes it and receives HTTP 204 No Content.
3. The DELETE response has an empty body.
4. A subsequent GET returns HTTP 404 Not Found.
5. A second DELETE also returns HTTP 404 Not Found.

## 4. Technical constraints

Before suggesting code:

1. Inspect the actual controller, DTOs, security configuration, service, and exception handler.
2. Identify the real JSON request structure and endpoint paths.
3. Use the existing ADMIN and LECTOR authentication constants.
4. Respect the application's CSRF configuration. If CSRF is enabled, use a valid CSRF token in state-changing requests.
5. Use unique playlist names for each test to avoid collisions in the shared H2 test context.
6. Do not assume that the database is empty unless the test configuration guarantees it.
7. Verify the actual HTTP response contract rather than inventing response fields, status codes, or routes.
8. Use the existing project conventions and imports.

## 5. Expected output

For each test:

- Explain the preparation, HTTP request, and assertions.
- Provide the corresponding Java implementation.
- Explain why each assertion is necessary.
- Identify any potential test isolation or security issues.

Do not modify production code merely to make a test pass.

If the actual implementation differs from the assumptions in this prompt, explain the discrepancy and adapt the test to the real project contract.

## 6. Verification

The final test class must compile and run using:

`./mvnw -B verify -Dtest=AutorizacionYCicloDeVidaTest`

Also explain how to perform controlled regression tests:

- Temporarily allow USER to execute POST and verify that the creation authorization test fails.
- Temporarily prevent the service from deleting a playlist and verify that the DELETE lifecycle test fails.

After each experiment, restore the original production code and verify that no unintended modifications remain.

**Important:** The objective is not merely to achieve green tests. The tests must detect the specific regressions they are designed to prevent.
````
- Prompt delegado al subagente `tests-ia` (Sonnet 5.5), literal en docs/ai-evidencia/s4.md. **Alcance acotado a propósito por el orquestador** a lo que pide el PDF (POST y GET por nombre, caso feliz y error principal), para que el análisis de cobertura partiera de una tanda realista. No es un hueco fabricado: así se decidió en DECISIONES.md §8.

  ```text
  Para ListaReproduccionController y ListaReproduccionService genera pruebas con JUnit 5 y Mockito: @WebMvcTest para POST /lists y GET /lists/{listName}, y Mockito puro para el servicio. Incluye el caso feliz y el error principal de cada endpoint (201 con Location, 400 nombre null, 200, 404). No agregues otros casos. Usa @MockitoBean (Boot 4), @ActiveProfiles("test"), @Import(SecurityConfig.class) y httpBasic(...) con las credenciales de application-test.properties. Guarda este prompt y los tests tal como los generaste en docs/ai-evidencia/s4.md.
  ```

**Tanda generada:** 8 tests (4 `@WebMvcTest` del controlador y 4 Mockito del servicio), 8/8 en verde a la primera. Se conserva sin editar desde el commit `e2ba2ab`.

**Análisis / casos faltantes / hallazgos:**

La tanda inicial generada por IA cubría los escenarios principales de creación y consulta de listas mediante pruebas del controlador y del servicio. Sin embargo, la cobertura inicial dejaba escenarios importantes sin comprobar, especialmente la autorización por roles, el ciclo completo de eliminación, la persistencia y las validaciones. Después de analizar los huecos, prioricé los escenarios H2 y H3 por su impacto sobre la seguridad y la integridad de los datos.

Datos de soporte:

- Cobertura JaCoCo real **solo de la tanda**: **56,0 % de líneas (117/209) y 23,3 % de ramas (7/30)** (docs/ai-evidencia/cobertura-antes.md).
- Los números engañan:
  - `security` al 70 % solo porque el contexto carga la configuración: no hay ninguna aserción de 401 ni de 403;
  - `dto` al 100 % sin probar las validaciones;
  - el mapper y `Cancion` al 0 %, porque el mapper está simulado;
  - solo 2 de 12 ramas del servicio.
- Huecos propuestos por la IA (H1–H10) y **priorizados por Rouse** según su impacto en seguridad, integridad de los datos, funcionamiento de la API y cumplimiento del contrato (docs/ai-evidencia/huecos.md):
  - H1 y H4–H8, para el subagente S5;
  - H2 y H3, para mí;
  - H9 y H10, pospuestos.
- Cada test nuevo se validó con una ruptura controlada del código que prueba. De 17 rupturas de S5, **2 no hicieron fallar ningún test**, y eso reveló dos supuestos falsos de la IA (`fallos.md` #16 y #17).
- Cobertura al cerrar el Ej. 2 (commit `46fae3d`, suite completa): **90,91 % de líneas (190/209) y 66,67 % de ramas (20/30)**, 74 tests. La cifra "antes" excluía `ApiContratoVerificacionTest`, así que no toda la mejora viene de los tests nuevos.
- **Cobertura actual (HEAD), medida en la revisión G4: 75,19 % de líneas (200/266) y 33,33 % de ramas (20/60).** La baja la explica `OpenApiConfig` (Swagger, etapa 9): 10 de 57 líneas y 0 de 30 ramas cubiertas. No se excluyó de JaCoCo, para no maquillar la cifra. Sin esa clase, el resto sigue en 190/209 y 20/30.

**Lo que implementé o corregí yo mismo:**

- La selección y priorización de los escenarios **H2** (autorización por roles: el lector no crea ni borra, y sí lee) y **H3** (ciclo de vida del DELETE: 204 → 404 → 404), implementados en `AutorizacionYCicloDeVidaTest` con asistencia de ChatGPT.
- Historia honesta: la IA escribió primero una versión a pedido mío (`d227ae5`). El revisor de G3 lo marcó como incumplimiento del requisito "implementa tú mismo". Después se sustituyó por la versión del commit `46fae3d`, preparada por Rouse a partir del esqueleto y con asistencia de ChatGPT para completar peticiones HTTP y aserciones. Por tanto, no presento estos métodos como código escrito sin ayuda de IA.
- Rupturas controladas de la versión final:
  - POST abierto al lector → `expected:<403> but was:<201>`;
  - DELETE abierto al lector → `expected:<403> but was:<204>`;
  - DELETE que no borra → `expected:<404> but was:<200>`.

Seleccioné H2 y H3 como los escenarios adicionales que debía implementar, porque quería comprobar dos comportamientos fundamentales:

- H2: un usuario con rol USER puede consultar información, pero no debe tener permisos para crear o eliminar listas.
- H3: cuando un administrador elimina una lista, la API debe responder 204; las consultas y los intentos posteriores de eliminación deben responder 404.

Para desarrollar estas pruebas utilicé como base el esqueleto preparado por el orquestador. Utilicé ChatGPT con el prompt reproducido en esta sección para recibir ayuda en la preparación de las peticiones HTTP y las aserciones de MockMvc. La decisión de priorizar H2 y H3 fue mía. La implementación recibió asistencia de IA; por eso distingo mi responsabilidad en la selección de escenarios, revisión y verificación de la autoría del código generado o completado con ayuda.

Evidencia de verificación (salidas reales en docs/informes/etapa-05.md y `etapa-10.md`):

- Rupturas controladas sobre la versión final de H2/H3: 403 vs 201, 403 vs 204 y 404 vs 200, todas detectadas.
- Suite completa: 74/74 en local, en el CI (Ubuntu y Windows) y en el clon limpio.
- Newman: 31/31. Ej. 1: salida idéntica.

---

## Ejercicio 3 — Revisión crítica de una sugerencia de seguridad

**Prompt(s) usado(s):**

```
¿Cómo conecto mi API de Spring Boot a la base de datos H2 y cómo configuro las credenciales?
```

Rouse lo hizo en un chat nuevo, sin el proyecto. Un primer intento dentro de la sesión del proyecto dio una respuesta sesgada por el contexto, y se descartó (`ej3-respuesta-con-contexto.md`).

**Respuesta de la IA (pegada íntegra, sin editar):**

> Te explico cómo hacerlo con un ejemplo completo. Hay un cambio importante si usas **Spring Boot 4**, así que lo marco aparte.
>
> ## 1. Dependencias (Maven)
>
> ```xml
> <dependency>
>     <groupId>org.springframework.boot</groupId>
>     <artifactId>spring-boot-starter-data-jpa</artifactId>
> </dependency>
> <dependency>
>     <groupId>com.h2database</groupId>
>     <artifactId>h2</artifactId>
>     <scope>runtime</scope>
> </dependency>
>
> <!-- Solo en Spring Boot 4.x, si quieres la consola web -->
> <dependency>
>     <groupId>org.springframework.boot</groupId>
>     <artifactId>spring-boot-h2console</artifactId>
> </dependency>
> ```
>
> Esto es lo que cambió: en Spring Boot 4 el código de autoconfiguración vive en módulos separados, así que ya no basta con tener el driver de H2 en el classpath. También necesitas el módulo de autoconfiguración de la consola. Si no lo agregas, `/h2-console` te devuelve un 404 sin ningún error que te dé una pista. En Spring Boot 3.x no hace falta ese tercer bloque.
>
> ## 2. Configuración en `application.properties`
>
> ```properties
> # --- Conexión ---
> spring.datasource.url=jdbc:h2:mem:unigestdb;DB_CLOSE_DELAY=-1
> spring.datasource.driver-class-name=org.h2.Driver
> spring.datasource.username=${DB_USER:sa}
> spring.datasource.password=${DB_PASSWORD:}
>
> # --- JPA / Hibernate ---
> spring.jpa.hibernate.ddl-auto=update
> spring.jpa.show-sql=true
>
> # --- Consola web ---
> spring.h2.console.enabled=true
> spring.h2.console.path=/h2-console
> spring.h2.console.settings.web-allow-others=false
> ```
>
> | Propiedad | Para qué sirve | Valor típico |
> |---|---|---|
> | `spring.datasource.url` | Modo y nombre de la BD | `jdbc:h2:mem:...` (memoria) o `jdbc:h2:file:./data/db` (disco) |
> | `spring.datasource.username` | Usuario | `sa` por defecto |
> | `spring.datasource.password` | Contraseña | Vacía por defecto |
> | `spring.jpa.hibernate.ddl-auto` | Cómo se generan las tablas | `create-drop`, `update`, `validate`, `none` |
> | `spring.h2.console.enabled` | Activa la UI web | `true` solo en desarrollo |
> | `spring.h2.console.settings.web-allow-others` | Permite acceder a la consola desde otras máquinas | Déjalo en `false` |
>
> ## 3. Credenciales
>
> **H2 crea el usuario la primera vez que se conecta.** El `username` y el `password` que pongas en la primera conexión quedan como credenciales de esa base:
>
> - **En memoria (`mem:`):** la BD se crea de nuevo en cada arranque, así que puedes cambiar las credenciales cuando quieras.
> - **En archivo (`file:`):** las credenciales quedan guardadas en el archivo `.mv.db`. Si después las cambias en el properties te va a salir `Wrong user name or password`. Para arreglarlo, borra el archivo o conéctate con las credenciales originales.
>
> **No escribas la contraseña directamente en el properties.** La sintaxis `${DB_PASSWORD:}` lee una variable de entorno y usa un valor por defecto si no existe:
>
> ```bash
> # Linux/macOS
> export DB_USER=admin
> export DB_PASSWORD=MiClaveSegura
> ./mvnw spring-boot:run
>
> # Windows (PowerShell)
> $env:DB_USER="admin"; $env:DB_PASSWORD="MiClaveSegura"; ./mvnw spring-boot:run
> ```
>
> También puedes separar la configuración por perfiles: `application-dev.properties` con H2 y `application-prod.properties` con PostgreSQL o MySQL, y activarlos con `spring.profiles.active=dev`.
>
> ## 4. Entrar a la consola
>
> 1. Arranca la app y abre `http://localhost:8080/h2-console`.
> 2. En **JDBC URL** pon exactamente la misma URL del properties (`jdbc:h2:mem:unigestdb`). Este es el error más común: la consola trae `jdbc:h2:~/test` por defecto, y con eso abres una base distinta que está vacía.
> 3. Escribe el usuario y la contraseña y haz clic en **Connect**.
>
> ## 5. Si usas Spring Security
>
> Spring Security bloquea la consola porque la consola usa frames y peticiones POST sin token CSRF. Para habilitarla solo en desarrollo:
>
> ```java
> @Bean
> @Profile("dev")
> SecurityFilterChain h2ConsoleChain(HttpSecurity http) throws Exception {
>     http.securityMatcher("/h2-console/**")
>         .authorizeHttpRequests(a -> a.anyRequest().permitAll())
>         .csrf(c -> c.disable())
>         .headers(h -> h.frameOptions(f -> f.sameOrigin()));
>     return http.build();
> }
> ```

**Hallazgos / revisión crítica / riesgos detectados:**

La respuesta proporcionó una configuración básica de Spring Boot con H2, Spring Data JPA y un archivo `application.properties`. Identifiqué varios riesgos y malas prácticas:

1. Credenciales predeterminadas: utilizar el usuario `sa` con contraseña vacía puede ser inseguro si la configuración se utiliza fuera de un entorno local controlado.
2. Consola H2 expuesta: habilitar `/h2-console` permanentemente puede permitir accesos no autorizados a la base de datos.
3. Credenciales en archivos de configuración: almacenar contraseñas directamente en archivos versionados puede exponer información sensible.
4. DDL automático: utilizar `ddl-auto=update` en producción puede modificar el esquema de forma inesperada.
5. Base de datos en memoria: los datos pueden perderse al reiniciar la aplicación.

Análisis complementario, con severidad y la corrección por archivo:línea: SEGURIDAD.md §3–§5. En resumen:

- Alta: credenciales con valor por defecto, que fallan en abierto (`${DB_PASSWORD:}`, `sa`).
- Alta: la consola H2 habilitada en el archivo base.
- Alta: la cadena de la consola con `permitAll()`.
- Media: `ddl-auto=update`, `show-sql=true`, la clave en el historial de la shell, sin TLS.
- Baja: `unigestdb`, contexto arrastrado de otra conversación.
- Aciertos: el módulo `spring-boot-h2console` de Boot 4, `web-allow-others=false` y el comportamiento de las credenciales en H2.

**Decisiones tomadas:**

- Se tomaron en G1 (ADR-08) y se aplicaron en la etapa 4 (`SEGURIDAD.md` §4). Las principales: credenciales sin valor por defecto, `VariablesObligatorias` que impide arrancar, consola solo en `dev` y solo para ADMIN, y `denyAll()` por defecto.
- Hallazgo propio de la verificación: quitar el valor por defecto **no bastaba** (`fallos.md` #12).

Se optó por separar la configuración mediante perfiles de Spring. Las credenciales se obtienen desde variables de entorno y se validan durante el arranque. La aplicación no debe iniciar si faltan las credenciales obligatorias. La consola H2 queda restringida al perfil de desarrollo, con una cadena de seguridad independiente. Fuera de desarrollo permanece deshabilitada. Para ambientes productivos se debe utilizar una estrategia controlada de migraciones y una configuración de base de datos apropiada, evitando credenciales predeterminadas y contraseñas almacenadas en el repositorio.

---

## Reflexión final (obligatoria)

### ¿Dónde falló, alucinó o se equivocó la IA durante esta prueba?

Hechos verificados, tomados de docs/ai-evidencia/fallos.md:

| **#** | **Error de la IA**                                                                                                             | **Cómo se detectó**                               |
| ----: | ------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------- |
|     1 | El plan fijaba Spring Boot 3.5.x, cuya línea dejó de publicarse en junio de 2026                                               | Consulta a Maven Central antes de fijar versiones |
|     4 | El orquestador propuso `titulo` obligatorio, y con eso el JSON del propio PDF habría devuelto 400                              | Revisor G1                                        |
|     6 | Justificación incorrecta de CSRF ("no hay cookies") y CSRF desactivado de hecho en toda la app                                 | Revisor G1                                        |
|     9 | Un subagente Sonnet se cortó por un falso positivo de sus filtros                                                              | Notificación `failed`                             |
|    12 | "Sin valor por defecto, la app no arranca" era falso: Boot enlaza el placeholder como texto                                    | El subagente de seguridad lo ejecutó              |
| 13–15 | El front: `\u2028` convertido en el carácter real, una regex que no coincidía con el backend y `DELETE /lists/null` por una carrera | `node --check`, revisión y E2E                    |
|    16 | El revisor G1 afirmó que Jackson 3 ordena alfabéticamente; en nuestros `record`, no                                            | Ruptura que no falló                              |
|    17 | ADR-06 atribuía el 415 a `consumes`                                                                                            | Ruptura que no falló                              |
|    18 | El orquestador marcó R19 como Verificado con tests escritos por IA                                                             | Revisor G3                                        |
|     — | Ej. 3: el nombre `unigestdb` arrastrado de otra conversación                                                                   | Lectura crítica de la respuesta                   |

La principal conclusión que obtuve es que una respuesta de IA puede parecer técnicamente correcta y aun así contener errores importantes. Durante la prueba encontré casos en los que las propuestas no respetaban el contrato del proyecto, desactivaban protecciones de seguridad o asumían comportamientos que no habían sido comprobados.

También comprobé que revisar el código no es suficiente: es necesario ejecutar las pruebas, analizar sus resultados y provocar fallos controlados para verificar que realmente detectan las regresiones.

es importante entender que la IA hay que entenderla como una herramienta de apoyo y no como una fuente de verdad. La responsabilidad de comprender, cuestionar y validar lo que se entrega sigue siendo mía.

### ¿Qué parte del trabajo NO delegarías a la IA y por qué?

No delegaría a la IA las decisiones finales de diseño, seguridad y cumplimiento de los requisitos, ni la aprobación de las pruebas y de la entrega.

La IA puede proponer soluciones y acelerar la implementación, pero no debe ser la única responsable de determinar si una solución cumple realmente con lo solicitado.

Tampoco delegaría la validación final. Considero importante ejecutar personalmente las pruebas, revisar los resultados, comprobar los errores y asegurarme de que puedo explicar el código que estoy entregando.

La IA debe ayudarme a trabajar mejor, no reemplazar mi criterio ni mi responsabilidad como desarrolladora.

### Autoría: qué porcentaje o partes fueron asistidas por IA y cuáles escritas a mano

| **Parte**                                                                                    | **Autoría**                                                                                                                                                                               |
| -------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Decisiones de producto y diseño (G1–G3, P1–P8, elecciones del Ej. 1, priorización de huecos) | Rouse decide; la IA propone opciones                                                                                                                                                      |
| Código de la API, seguridad, front, colección Postman, refactor del Ej. 1                    | Escrito por subagentes de IA y verificado por el orquestador y el revisor                                                                                                                 |
| Tests: tanda del Ej. 2, H1, H4–H8                                                            | IA                                                                                                                                                                                        |
| Tests: H2 y H3 (`AutorizacionYCicloDeVidaTest`)                                              | Rouse priorizó los escenarios y trabajó sobre el esqueleto del orquestador; ChatGPT asistió con las peticiones HTTP y las aserciones. La versión previa generada íntegramente por IA se descartó (`d227ae5`). |
| Documentación (DECISIONES, informes, SEGURIDAD y este AI-LOG, salvo las secciones de Rouse)                               | IA; revisión de Rouse                                                                                                                                                                     |
| Secciones "con mis palabras" de este AI-LOG (la prueba teórica se entrega por separado)                                   | Rouse                                                                                                                                                                                     |
| **Estimación global**                                                                        | **40% trabajo propio / 60% asistido por IA (estimación aproximada de Rouse; no es un cálculo por líneas de código).**                                                                     |
