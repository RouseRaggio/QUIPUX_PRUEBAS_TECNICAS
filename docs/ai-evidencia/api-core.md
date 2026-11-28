# Evidencia del agente api-core (T2, etapa 3, relanzamiento)

Fecha: 28-nov-2026. Entorno: Windows 11, PowerShell, JDK 21 en el PATH (sin `JAVA_HOME`), Maven Wrapper `.\mvnw.cmd`.

## 1. Prompt recibido (literal)

Instrucciones del agente:

```text
Eres el agente api-core. Trabajas solo en los archivos que te asigna docs/PLAN-TAREAS.md (tarea T2) y sigues
docs/DECISIONES.md al pie de la letra, incluida la §1.1 (cambios de Spring Boot 4). Si el contrato es ambiguo, te
detienes y preguntas al orquestador; no decides tú.

Reglas:
- No afirmes que un test pasó sin ejecutarlo; pega la salida real del comando.
- No agregues dependencias fuera de DECISIONES.md §11.
- No escribas secretos ni configuración sensible en el código.
- No silencies excepciones: se registran y se traducen a una respuesta HTTP clara.
- No cambies el contrato de la API (rutas, campos, códigos).
- No configures seguridad: eso es de la tarea T3.
- Windows: usa `.\mvnw.cmd` desde `playlist-api`.

Al terminar: guarda tu prompt y un resumen fiel de lo que propusiste (incluidas las alternativas descartadas) en
docs/ai-evidencia/api-core.md, y devuelve un informe con archivos tocados, comandos ejecutados, salida real y
limitaciones.
```

Mensaje del orquestador:

```text
Tarea T2 (etapa 3), RELANZAMIENTO. Un intento anterior de este mismo agente se interrumpió a mitad de camino y dejó archivos sin commit. Repositorio: C:\Users\User\Downloads\QUIPUX (Windows 11, PowerShell, JDK 21 en el PATH sin JAVA_HOME, sin Maven instalado: usa siempre .\mvnw.cmd desde C:\Users\User\Downloads\QUIPUX\playlist-api).

Instrucciones de Rouse para este relanzamiento (literal):
"Continúa la implementación de la API desde el estado actual del repositorio.
Antes de modificar archivos:
1. Lee docs/DECISIONES.md.
2. Lee docs/PLAN-TAREAS.md.
3. Revisa el estado de Git y los cambios pendientes.
4. Inspecciona los archivos que S2 alcanzó a crear.
REGLAS IMPORTANTES:
* No sobrescribas trabajo existente sin justificación.
* No elimines ni modifiques los 3 commits del ejercicio POO.
* No hagas reset, rebase ni modificaciones destructivas.
* Conserva Spring Boot 4.1.3 y Java 21.
* Respeta el contrato JSON del PDF.
* Utiliza las dependencias y decisiones aprobadas en G1.
* No implementes todavía seguridad; corresponde a S3.
Completa la API con: Entidades JPA. Repositorios. DTOs. Servicios transaccionales. Controlador REST. POST, GET, GET por nombre y DELETE. Validaciones. Manejo centralizado de excepciones.
Ejecuta mvnw.cmd verify y documenta las salidas reales.
Al terminar, entrega un informe con archivos modificados, pruebas ejecutadas, resultados y limitaciones.
No marques la etapa como completada si no has verificado la compilación y las pruebas."

Estado conocido (verifícalo tú con git status / git diff): sin commit hay 11 archivos en src/main/java/com/prueba/playlist/{domain,dto,repository,service,web}/ y un cambio en src/main/resources/application.properties. No están compilados ni revisados. Revisa cada uno contra DECISIONES.md §2–§5 y §1.1 (Boot 4) y corrige lo que no cumpla, explicando por qué en tu informe; conserva lo que esté bien.

Precisiones del orquestador (contrato cerrado en DECISIONES.md; si algo es ambiguo, detente y reporta):
1. Paquete com.prueba.playlist; paquetes y clases de DECISIONES §3. Records con @JsonPropertyOrder en el orden del PDF. Todos los campos de canción opcionales (solo @Size); reglas de `nombre` según §2.1 y ADR-05. POST con consumes = application/json; Location absoluta y codificada. 409 solo para la violación de uk_lista_nombre (saveAndFlush); resto → 500 genérico registrado. ManejadorErrores extiende ResponseEntityExceptionHandler; no actives spring.mvc.problemdetails.enabled.
2. application.properties: solo spring.application.name, spring.jpa.hibernate.ddl-auto=create-drop y spring.jpa.open-in-view=false en esta tarea. Nada de credenciales ni ${VAR} (eso es T3).
3. pom.xml: solo maven-dependency-plugin (goal properties) y maven-surefire-plugin con <argLine>@{argLine} -javaagent:${org.mockito:mockito-core:jar}</argLine>. Ninguna dependencia nueva.
4. Tests: crea UNA clase de aceptación, src/test/java/com/prueba/playlist/web/ApiContratoVerificacionTest.java (@SpringBootTest + @AutoConfigureMockMvc, o el equivalente de Boot 4 que resuelva el compilador), usando spring-security-test (.with(user("admin").roles("ADMIN")) y .with(csrf())) porque la seguridad por defecto de Boot sigue activa. Casos: POST 201 + Location codificada (nombre con espacio) + cuerpo con todos los campos; JSON literal del PDF con campos de canción "" → 201; nombre null → 400 con errores.nombre y Content-Type application/problem+json; nombre con "/" → 400; duplicado → 409; GET /lists 200; GET /lists/{nombre} 200; GET inexistente 404; DELETE 204 sin cuerpo; DELETE inexistente 404; POST con text/plain → 415. NO crees ListaReproduccionControllerTest ni ListaReproduccionServiceTest (son de la tarea T4). No toques PlaylistApiApplicationTests.
5. No arranques la app ni uses curl en esta tarea: la verificación es .\mvnw.cmd -B verify (la verificación con curl se hará en T3 con credenciales reales).
6. Tras configurar Mockito como agente, comprueba que target/site/jacoco/jacoco.csv tiene líneas cubiertas > 0 en los paquetes de la API y que el aviso "Mockito is currently self-attaching" ya no aparece. Pega las líneas pertinentes.
7. Si un import de Boot 4 no compila, búscalo en los jars de ~/.m2 (jar tf / javap); no adivines.
8. No hagas commits. Archivos fuera de playlist-api: solo docs/ai-evidencia/api-core.md.

Al terminar escribe docs/ai-evidencia/api-core.md (este prompt literal + qué encontraste en los archivos parciales + qué conservaste/corregiste + alternativas descartadas) y devuelve el informe: archivos tocados, comandos exactos, salida real pegada (líneas BUILD, Tests run por clase, aviso de Mockito, extracto de jacoco.csv) y limitaciones.
```

## 2. Estado encontrado

`git status`: sin commit, `application.properties` modificado y 11 archivos nuevos en `domain`, `dto`, `repository`,
`service` y `web` (más `docs/ai-evidencia/ej3-respuesta.md`, que no es de T2 y no se tocó). `git log` conserva los
commits previos, incluidos los del Ej. 1 (`36ad70e`, `890ecc0`, `26cd095`); no se hizo reset, rebase ni commit.

## 3. Revisión de los archivos parciales

| Archivo | Resultado | Motivo |
| --- | --- | --- |
| `domain/ListaReproduccion.java` | Conservado | `@Table(uniqueConstraints = @UniqueConstraint(name = "uk_lista_nombre"))`, `nombre` `nullable=false, length=100`, `descripcion` 500, `@OneToMany(cascade=ALL, orphanRemoval=true)` + `@JoinColumn(lista_id, nullable=false)` + `@OrderColumn(posicion)` (nullable por defecto, como exige §4). No lleva además `unique=true` en `@Column`: crearía una segunda restricción sin nombre y la traducción a 409 depende del nombre. |
| `domain/Cancion.java` | Conservado | Campos y longitudes de §2.1/§4, sin referencia de vuelta. |
| `dto/CancionDto.java` | Conservado | `record`, `@JsonPropertyOrder` del PDF, solo `@Size` (P1). |
| `dto/ListaReproduccionDto.java` | **Corregido (mensaje)** | Reglas correctas: `@NotBlank`, `@Size(100)`, `@Pattern` que excluye `/ \ % ;`, `\p{Cntrl}`, U+2028/U+2029 y `.`/`..`; `descripcion` 500; `canciones` máx. 100 con `List<@Valid CancionDto>`. El mensaje del `@Pattern` contenía un `\` literal; en las plantillas de mensajes de Bean Validation `\` es carácter de escape, así que el texto final no era predecible (no se comprobó cómo se mostraba). Se reescribió como "barra invertida" para evitarlo. La expresión regular no cambió. |
| `repository/ListaReproduccionRepository.java` | Conservado | `findByNombre` y `findAll(Sort)` con `@EntityGraph("canciones")`; `existsByNombre`. |
| `service/ListaDuplicadaException.java`, `ListaNoEncontradaException.java` | Conservados | `RuntimeException` del paquete `service` (§3). |
| `service/ListaReproduccionMapper.java` | Conservado | Mapeo explícito; `canciones` `null` → `[]`; el `id` no pasa al DTO. |
| `service/ListaReproduccionService.java` | **Corregido (menor)** | Correcto: `@Transactional`, lecturas `readOnly`, `existsByNombre` → 409, `saveAndFlush` y traducción a `ListaDuplicadaException` solo si la cadena de causas nombra `uk_lista_nombre`; cualquier otra `DataIntegrityViolationException` se relanza (→ 500 registrado). Cambio: `toLowerCase()` → `toLowerCase(Locale.ROOT)` (H2 informa `UK_LISTA_NOMBRE` en mayúsculas; sin `Locale.ROOT` la comparación depende de la configuración regional, p. ej. la `I` turca). |
| `web/ListaReproduccionController.java` | Conservado | Solo importa `dto` y `service`; `POST consumes = application/json`; `Location` absoluta con `fromCurrentContextPath().path("/lists/{nombre}").encode().buildAndExpand(...)` (codificación estricta de la variable); `GET`, `GET /{listName}`, `DELETE` → 204 sin cuerpo. |
| `web/ManejadorErrores.java` | Conservado | `@RestControllerAdvice` que extiende `ResponseEntityExceptionHandler`; 400 con mapa `errores` (primer mensaje por campo, rutas tipo `canciones[0].titulo`), 400 sin detalles del parser, 404, 409, y `Exception` → 500 genérico con `log.error(..., ex)`. 415 lo da la clase base. `instance` lo rellena Spring MVC con la ruta de la petición. |
| `application.properties` | Conservado | Exactamente las tres propiedades permitidas; sin credenciales ni `${VAR}`. |

## 4. Cambios nuevos

- `pom.xml`: `maven-dependency-plugin` (goal `properties`, versión gestionada por Boot: 3.10.0) y `maven-surefire-plugin`
  con `<argLine>@{argLine} -javaagent:${org.mockito:mockito-core:jar}</argLine>`. Sin dependencias nuevas.
- `src/test/java/com/prueba/playlist/web/ApiContratoVerificacionTest.java`: 11 casos de la precisión 4, con
  `@SpringBootTest` + `@AutoConfigureMockMvc`. El import de Boot 4 se comprobó en el jar
  `spring-boot-webmvc-test-4.1.3.jar`: `org/springframework/boot/webmvc/test/autoconfigure/AutoConfigureMockMvc.class`.

## 5. Verificación (salida real)

`.\mvnw.cmd -B verify` (desde `playlist-api`):

```text
[INFO] --- jacoco:0.8.16:prepare-agent (prepare-agent) @ playlist-api ---
[INFO] --- dependency:3.10.0:properties (rutas-dependencias) @ playlist-api ---
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.428 s -- in com.prueba.playlist.PlaylistApiApplicationTests
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.239 s -- in com.prueba.playlist.web.ApiContratoVerificacionTest
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Línea de comandos de la JVM de los tests (`.\mvnw.cmd -B -X test`, "Forking command line"), recortada:

```text
-javaagent:C:\\Users\\User\\.m2\\repository\\org\\jacoco\\org.jacoco.agent\\0.8.16\\org.jacoco.agent-0.8.16-runtime.jar=destfile=...\\target\\jacoco.exec -javaagent:C:\Users\User\.m2\repository\org\mockito\mockito-core\5.23.0\mockito-core-5.23.0.jar -jar ...surefirebooter...jar
```

Aviso de Mockito: `Select-String -Pattern "self-attaching"` sobre el log → 0 coincidencias. Aviso que **sí** aparece:
`Java HotSpot(TM) 64-Bit Server VM warning: Sharing is only supported for boot loader classes because bootstrap classpath has been appended`
(CDS de la JVM, porque un agente añade al bootstrap classpath; no afecta a los resultados).

`target/site/jacoco/jacoco.csv` (columnas LINE_MISSED, LINE_COVERED):

```text
com.prueba.playlist.domain,ListaReproduccion        1, 11
com.prueba.playlist.domain,Cancion                  1, 14
com.prueba.playlist.dto,CancionDto                  0, 1
com.prueba.playlist.dto,ListaReproduccionDto        0, 1
com.prueba.playlist.service,ListaReproduccionMapper 0, 10
com.prueba.playlist.service,ListaReproduccionService 13, 16
com.prueba.playlist.web,ListaReproduccionController 0, 11
com.prueba.playlist.web,ManejadorErrores            5, 14
```

## 6. Alternativas descartadas

- Reescribir los archivos parciales desde cero: cumplían §2–§5; solo se corrigieron dos detalles.
- Añadir `unique = true` en `@Column(nombre)` además de la restricción nombrada: duplica la restricción con un nombre
  generado y rompe la traducción a 409, que depende de `uk_lista_nombre`.
- Traducir cualquier `DataIntegrityViolationException` a 409: contradice §4 (otras violaciones son 500).
- `@WebMvcTest` para la aceptación: es el tipo de test de la tanda T4; se pidió contexto completo.
- `spring.mvc.problemdetails.enabled=true`: solo registraría el manejador de Boot que `ManejadorErrores` reemplaza (§5).
- `-Xshare:off` para silenciar el aviso de CDS: no está en DECISIONES §8; se documenta en su lugar.
- Arrancar la app y probar con `curl`: excluido por la precisión 5 (pasa a T3).

## 7. Limitaciones y puntos abiertos (para el orquestador)

- **Ambigüedad no resuelta:** un elemento `null` dentro de `canciones` (`"canciones": [null]`) no está definido en el
  contrato. Por lectura del código (no ejecutado): `@Valid` omite los elementos `null`, el mapeo lanzaría
`NullPointerException` y la respuesta sería 500 genérico (registrado). Las opciones
  (`@NotNull` en el elemento → 400, o ignorarlo) cambian las reglas de validación, así que no se decidió aquí.
- Ningún test de T2 crea mocks, así que la ausencia del aviso de auto-adjuntado es una prueba débil por sí sola; la
  prueba fuerte es la línea de comandos con los dos `-javaagent`. La tanda de T4 (que sí usa Mockito) lo confirmará.
- Las ramas de carrera (`saveAndFlush` con violación de `uk_lista_nombre`) y el 500 no están cubiertas por estos tests
  (`ListaReproduccionService` 13 líneas sin cubrir, `ManejadorErrores` 5); son candidatos para `huecos.md` (T5).
- Los tests usan `user(...)` + `csrf()` sobre la seguridad por defecto de Boot; T3 los adapta a `SecurityConfig`.
- La aplicación no se arrancó ni se probó con `curl` (precisión 5).
