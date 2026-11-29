# T7 docs-ci: prompt, decisiones y salidas

## Prompt de la tarea (PLAN-TAREAS.md, T7)

> 1) Agrega springdoc-openapi 3.1.1: OpenApiConfig con título, versión, esquema basicAuth y ejemplos del contrato;
> Swagger UI accesible y con autenticación. 2) Crea .github/workflows/ci.yml con matriz ubuntu-latest y
> windows-latest, Temurin 21, caché de Maven, mvnw verify y el reporte JaCoCo como artefacto. 3) Escribe
> docs/arquitectura.md con diagramas Mermaid de capas, entidad-relación y la secuencia de POST /lists con seguridad.
> No cambies el contrato ni el comportamiento.

Precisiones del orquestador: solo la dependencia springdoc en `pom.xml`; en `SecurityConfig` solo las rutas de D1 en la
cadena 3 (más `/swagger-ui.html` si springdoc lo necesita); "Try it out" debe seguir exigiendo Basic; CI sin
`-DskipTests` ni `continue-on-error`; sin commits.

## Propuesta / decisiones

- `pom.xml`: `org.springdoc:springdoc-openapi-starter-webmvc-ui:3.1.1` (nada más).
- `config/OpenApiConfig.java`: bean `OpenAPI` (título, versión, esquema `basicAuth` http/basic) y un
  `OpenApiCustomizer` que, solo para `/lists*`, agrega el requisito de seguridad `basicAuth`, documenta los códigos
  (GET 200/401/403/404; POST 201/400/401/403/409/415; DELETE 204/401/403/404; GET `/lists` sin 404) y añade el ejemplo
  del JSON del PDF al cuerpo del POST. No se tocó el controlador.
- `SecurityConfig`, cadena 3: se agregaron `/v3/api-docs/**` y `/swagger-ui/**` al `permitAll`. Una primera
  verificación mostró que `GET /swagger-ui.html` devolvía 401 (es la redirección a `/swagger-ui/index.html`), así que
  se agregó también `/swagger-ui.html`, como autorizó el orquestador. `/lists` sigue en la cadena 2.
- `.github/workflows/ci.yml`: matriz `ubuntu-latest`/`windows-latest`, `actions/checkout@v4`,
  `actions/setup-java@v4` (temurin 21, `cache: maven`), `./mvnw -B verify` (Linux) y `.\mvnw.cmd -B verify` (pwsh,
  Windows) con `working-directory: playlist-api`; `actions/upload-artifact@v4` con `target/site/jacoco` y nombre
  `jacoco-${{ matrix.os }}`; pasos de `verificar.sh` (con `bash`, porque en el índice de git tiene modo 100644, sin
  bit de ejecución) y `verificar.ps1`.
- `docs/arquitectura.md`: flowchart de capas, erDiagram y sequenceDiagram de `POST /lists`, con nombres tomados del
  código.

## Salidas reales

`.\mvnw.cmd -B clean verify` (JAVA_HOME = jdk-21), tras los cambios finales:

```
[INFO] Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: ...\playlist-api\target\playlist-api-0.0.1-SNAPSHOT.jar
[INFO] BUILD SUCCESS
```

Arranque con `java -jar ... --spring.profiles.active=dev`:

```
curl -i /v3/api-docs            -> HTTP/1.1 200, Content-Type: application/json (sin credenciales)
JSON contiene "basicAuth": True; contiene "/lists": True; contiene el ejemplo del PDF: True
curl -i /swagger-ui.html        -> HTTP/1.1 302, Location: /swagger-ui/index.html
curl /swagger-ui/index.html     -> 200
curl /v3/api-docs/swagger-config-> 200
curl /lists (sin credenciales)  -> 401
curl -X POST /lists sin cred.   -> 401
curl /actuator                  -> 401 (denyAll de la cadena 3)
```

Antes de agregar `/swagger-ui.html`: `curl -i /swagger-ui.html` devolvía `HTTP/1.1 401`.

Detención: PID que escuchaba en 8080 = 26760 (`Stop-Process`); después, puerto 8080 libre: True.

YAML: `js-yaml` (npm, en un directorio temporal) cargó `ci.yml` sin error: jobs `build`, matriz
`{"os":["ubuntu-latest","windows-latest"]}`, 7 pasos. `skipTests` y `continue-on-error` no aparecen (0 coincidencias).

## Limitaciones

- El CI no se ejecutó (no hay push): el YAML solo está parseado, no ejecutado. No se afirma que esté en verde; falta
  el enlace a una ejecución real.
- No se probó Swagger UI en un navegador ni "Try it out" interactivo; se comprobó que `/lists` sigue en 401 sin
  credenciales y que el documento declara `basicAuth` en las operaciones.
- Un intento de `POST /lists` autenticado con curl desde PowerShell no devolvió salida (problema de comillas del
  comando, no del servicio); el POST autenticado está cubierto por los tests existentes (74 en verde).
- Los diagramas Mermaid no se renderizaron aquí; se escribieron revisando la sintaxis a mano.
- Los warnings de springdoc sobre dejar `/v3/api-docs` y Swagger UI habilitados por defecto son esperados (D1); no se
  deshabilitaron en producción porque el contrato no es secreto (DECISIONES.md §10).
- `ci.yml` usa `cache-dependency-path: playlist-api/pom.xml` porque el `pom.xml` no está en la raíz.
