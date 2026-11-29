# Etapa 10 — Verificación final (G4)

## 1. Clon limpio en Windows siguiendo solo el README

**Orquestador (28-nov-2026, clon de `5ac0b7c`):**
```
== mvnw.cmd verify exit=0
Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
== .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"   (comando literal del README)
The following 1 profile is active: "dev"
Started PlaylistApiApplication in 4.543 seconds (process running for 4.896)
GET / -> 200 ; GET /lists lector -> 200 ; GET /swagger-ui/index.html -> 200
== newman 6.2.3: requests 10 / 0 fallos ; assertions 31 / 0 fallos
== ejercicio1-refactor-equipo\verificar.ps1: Salida idéntica (exit 0)
```

**Revisor G4 (clon propio de `b8f5832`):**
- `verify`: 74/74 y `BUILD SUCCESS`.
- Arranque con el comando del README.
- `/`, Swagger y `/v3/api-docs`: 200.
- `/lists`: 401 sin credenciales; 200 con el lector y con el admin.
- POST del lector: 403. POST con el JSON del PDF: 201 con `Location`.
- DELETE: 204 y después 404. POST sin nombre: 400.
- `/h2-console/`: 401 anónimo y 200 para el admin. `/actuator`: 401.
- Puerto 8080 libre al terminar.

Nota del entorno: los dos primeros intentos de `spring-boot:run` del orquestador fallaron porque usó `mvnw.cmd` sin
`.\` y la sesión define `NoDefaultCurrentDirectoryInExePath=1`. El README usa `.\mvnw.cmd`, que es correcto.

## 2. CI

Ejecuciones 46206477207 (`4643eea`) y 46210806527 (`b8f5832`): `verify (ubuntu-latest)` y `verify (windows-latest)`
en verde, con 74/74 y "Salida idéntica" en ambos.

## 3. Cobertura: corrección de la revisión G4

El revisor detectó que el README y el AI-LOG daban 90,91 % / 66,67 % como cobertura actual. Esa cifra corresponde al
cierre del Ej. 2 (`46fae3d`). Al agregar `OpenApiConfig` en la etapa 9 no se volvió a medir (`fallos.md` #20).
Medición del orquestador en HEAD:
```
Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
TOTAL HEAD: 200/266 (75,19 %) lineas, 20/60 (33,33 %) ramas
sin OpenApiConfig (solo informativo): 190/209 (90,91 %) lineas, 20/30 (66,67 %) ramas
OpenApiConfig: L 10/57, B 0/30
```
Se publican las dos cifras, cada una con su contexto. `OpenApiConfig` no se excluye de JaCoCo.

## 4. Revisión G4 (agente revisor, Opus, contexto limpio)

Sin hallazgos de seguridad ni de código. Hallazgos altos:
- **H1.** El remoto iba 3 commits atrás, con el AI-LOG en borrador. Se resuelve con el push final.
- **H2.** Cobertura desactualizada. Corregido (§3).
- **H3.** `SEGURIDAD.md` sigue marcado como borrador pendiente de la revisión de Rouse. **Decisión de Rouse.**

Medios y bajos corregidos en este commit:
- "borrador" en la autoría del AI-LOG;
- `TEORICA.md` como entrega aparte;
- el prompt de la tanda del Ej. 2 pegado literal en el AI-LOG;
- notas de autoría en `etapa-05.md` y `cobertura-despues.md`;
- bloques de salida rotos;
- la redacción sobre el revisor;
- "cada grupo de tests" en el README;
- el comentario del CI;
- la fila #19 de `fallos.md` y el orden de sus filas.

Señalados en el texto de Rouse, **sin modificarlo**:
- H7, A9 "rechazada parcialmente" frente a rechazada entera;
- H13, la crítica de "contraseñas en archivos versionados";
- H14, la pérdida de datos en memoria como riesgo de seguridad;
- H15, redacción;
- H16, la fecha del Ej. 3.

## 5. Historial (D5)

Dictamen del revisor: **cumple**.
- 52 commits; todos siguen Conventional Commits salvo el `Initial commit` de GitHub.
- Tipos coherentes; implementación y tests en commits separados.
- Sin force push y sin secretos, binarios ni PDFs en ningún commit.

```
6b8c350 docs: R23 queda a cargo de Rouse fuera del flujo del orquestador
788bbde docs: R21 verificado y registro del fallo #19 del orquestador
29122ce docs(ai-log): agrega las reflexiones finales de Rouse y quita la marca de borrador
b8f5832 docs: completa los datos del Ej. 3 y marca R2, R18 y R20 como verificados
0d5a828 docs(ai-log): incorpora la versión revisada de Rouse
f07e70d docs(ai-log): incorpora las secciones escritas por Rouse y declara la asistencia de ChatGPT en H2 y H3
cd373ae docs: clon limpio en Windows siguiendo solo el README (G4, R22 verificado)
5ac0b7c docs: CI en verde en Ubuntu y Windows y push verificado
4643eea chore: integra el Initial commit de GitHub conservando ambos historiales
34f89d6 docs: README con instalación en Windows, arquitectura, pruebas y Autoría IA (etapa 9)
30a3d1c docs: diagramas Mermaid de capas, entidad-relación y secuencia de POST /lists
3c6020e ci: verifica la API y el Ej. 1 en Ubuntu y Windows con Temurin 21
c835630 feat(docs): publica OpenAPI 3 y Swagger UI con el esquema Basic
515f41f docs: borradores de AI-LOG y SEGURIDAD.md con la evidencia real (etapa 8)
6ba45ef docs: R19 verificado con la versión de Rouse de H2 y H3
46fae3d test(ej2): reemplaza H2 y H3 por la versión escrita por Rouse
8c0995a docs: aplica la revisión G3 y corrige R19 a No verificado
7528994 docs: informe de la etapa 5 con cobertura final 90,91 % líneas y 66,67 % ramas
d227ae5 test(ej2): agrega H2 (autorización por roles) y H3 (ciclo de vida del DELETE)
e34d2e8 docs(ej2): cobertura después (89,47 % líneas, 66,67 % ramas), matriz y supuestos corregidos
4a93543 test(ej2): cubre los huecos H1 y H4-H8 aprobados por Rouse, con ruptura controlada
260f62c docs: informe de la etapa 6 (front y Postman verificados) y esqueleto de los tests de Rouse
4c8d29e test(postman): agrega la colección de 10 requests verificada con newman
726af4f feat(front): agrega el front Vue 3 vendorizado y accesible que consume /lists
8531b93 docs(ej2): registra la decisión de Rouse sobre los huecos de cobertura
85ac526 docs(ej2): mide la cobertura JaCoCo de la tanda generada y propone los huecos
e2ba2ab test(ej2): agrega la tanda de tests generada por IA para POST y GET /lists/{listName}
7742d71 docs: registra la aprobación de G2
1c2ae38 docs: registra las decisiones P6-P8 de G2 y su verificación
061b415 refactor(security): deja VariablesObligatorias como único control de variables y CSRF sin sesión en la cadena 3
f227d61 docs: registra la revisión G2 y corrige los hallazgos de documentación
75a23b4 docs: informe de la etapa 4 con arranque fallido, curl real y búsqueda de secretos
761b497 test(security): autentica los tests de contrato contra la seguridad real con el perfil test
108caca feat(security): Basic sin sesión con roles USER/ADMIN, tres cadenas y secretos por variables de entorno
e3f9476 docs(ej3): guarda la respuesta independiente de la IA y la respuesta sesgada como contraste
1acd8fa fix(api): responde 400 cuando canciones contiene un elemento null
f33dc71 docs: informe de la etapa 3 con verificación independiente y ejecución real
bef46bc test(api): agrega la prueba de aceptación del contrato de T2
44e2850 feat(api): implementa /lists con capas, validación y errores RFC 7807
ee1e981 build: ejecuta Mockito como agente de Java sin perder el agente de JaCoCo
26cd095 docs: informe de la etapa 7 con la verificación independiente del Ej. 1 (R1 verificado)
890ecc0 refactor(ej1): separa Equipo, Jugador, Posicion y ReporteEquipo con verificación de salida idéntica
4c2958e docs: mide la cobertura previa del Ej. 2 solo con la tanda generada
bae94c9 docs: registra la aprobación de G1 y excluye los PDFs de la evaluación
2a13bd4 Initial commit
ea22330 docs: aplica la revisión G1 a decisiones, plan de tareas y trazabilidad
0aa21fd build: quita spring-boot-starter-validation-test sin uso
f8f0e81 docs: fija decisiones técnicas, plan de tareas y agentes (etapa 2)
b1a3edd build: crea el esqueleto de playlist-api con Spring Boot 4.1.3, Maven Wrapper y JaCoCo
36ad70e chore(ej1): agrega Equipo.java original del enunciado
1ada7bc docs: agrega la matriz de trazabilidad R1-R23 y D1-D5 (etapa 1)
5e8413d chore: inicializa el repositorio con .gitattributes y .gitignore
```
## 6. Verificaciones experimentales de SEGURIDAD.md (pedidas por Rouse, 28-nov-2026)

Todas con el jar de HEAD (`src/main` sin cambios desde `c835630`), perfil `dev` y la configuración de producción
**sin modificar**. `show-sql` se activó solo con un argumento de arranque. Credenciales: ADMIN de demostración del
perfil `dev`.

### 6.1 CSRF en `/lists`: formatos que un sitio ajeno puede enviar sin pre-solicitud

Un primer intento dio salida vacía en el control y en el escenario A: el JSON se escapaba mal en la línea de
comandos de PowerShell. Se repitió enviando los cuerpos desde archivos. Esta es la salida de la repetición:
```
The following 1 profile is active: "dev"
Started PlaylistApiApplication in 4.658 seconds (process running for 5.189)
== CONTROL: POST application/json (admin) -> se espera 201
HTTP/1.1 201 
Location: http://localhost:8080/lists/CSRF%20control
Content-Type: application/json
{"nombre":"CSRF control","descripcion":"d","canciones":[]}
== A: POST Content-Type text/plain con cuerpo JSON valido (admin, Origin externo)
HTTP/1.1 415 
Content-Type: application/problem+json
{"detail":"Content-Type 'text/plain' is not supported.","instance":"/lists","status":415,"title":"Unsupported Media Type"}
== B: POST multipart/form-data (admin, Origin externo)
HTTP/1.1 415 
Content-Type: application/problem+json
{"detail":"Content-Type 'multipart/form-data;boundary=------------------------vnTQt3gDBSrvVmAJgEL5I9' is not supported.","instance":"/lists","status":415,"title":"Unsupported Media Type"}
== C: POST application/x-www-form-urlencoded (admin, Origin externo)
HTTP/1.1 415 
Content-Type: application/problem+json
{"detail":"Content-Type 'application/x-www-form-urlencoded' is not supported.","instance":"/lists","status":415,"title":"Unsupported Media Type"}
== D: ninguna de A-C creo una lista (admin)
GET /lists/CSRF%20textplain -> 404
GET /lists/CSRF%20multipart -> 404
GET /lists/CSRF%20urlencoded -> 404
GET /lists/CSRF%20control -> 200
GET /lists -> nombres: [CSRF control]
== E1: preflight OPTIONS (POST) desde origen externo
HTTP/1.1 401 
Content-Type: application/problem+json;charset=UTF-8
{"detail":"Se requieren credenciales válidas","instance":"/lists","status":401,"title":"Unauthorized"}
== E2: preflight OPTIONS (DELETE) desde origen externo
HTTP/1.1 401 
Content-Type: application/problem+json;charset=UTF-8
{"detail":"Se requieren credenciales válidas","instance":"/lists/CSRF%20control","status":401,"title":"Unauthorized"}
== E3: OPTIONS con credenciales admin desde origen externo
HTTP/1.1 403 
Content-Type: application/problem+json;charset=UTF-8
{"detail":"No tiene permisos para esta operación","instance":"/lists","status":403,"title":"Forbidden"}
cabeceras Access-Control-Allow-* en todas las respuestas: 0
== LIMPIEZA: DELETE de la lista de control (admin)
HTTP/1.1 204 
puerto 8080 escuchando: False
```

### 6.2 `show-sql`: sentencias frente a valores

Se envió un POST con `"nombre":"ValorSecretoXYZ"` en dos arranques: con `--spring.jpa.show-sql=true`, y con
`--logging.level.org.hibernate.orm.jdbc.bind=TRACE` además.
```
== show-sql=true (sin log de binding)
Hibernate: insert into lista_reproduccion (descripcion,nombre,id) values (?,?,default)
lineas con el valor 'ValorSecretoXYZ' en el log: 0
== show-sql=true + logging.level.org.hibernate.orm.jdbc.bind=TRACE
Hibernate: insert into lista_reproduccion (descripcion,nombre,id) values (?,?,default)
lineas con el valor 'ValorSecretoXYZ' en el log: 2
puerto 8080 escuchando: False
--- ejemplo de binding:
binding parameter (1:VARCHAR) <- [ValorSecretoXYZ]
```

### 6.3 Riesgos residuales: cabecera `Host`, `%2F` y compilación de Vue
```
== Vue: apariciones de 'new Function' en vue.global.prod.js: 0
== Host: POST con cabecera Host: sitio-ajeno.example (admin)
HTTP/1.1 201 
Location: http://sitio-ajeno.example/lists/Prueba%20Host
== %2F en la ruta (admin)
HTTP/1.1 400 
Content-Type: text/html;charset=utf-8
puerto 8080 escuchando: False
```
`vue.global.prod.js` no contiene `new Function`. Sí contiene el constructor `Function(...)`:
`s=Function(l)();return s._rc=!0` (1 aparición), además de `registerRuntimeCompiler`.
## 7. Cierre de la entrega (28-nov-2026)

- **Push final** `b8f5832..ddbca7b`, sin `--force`.
- **CI** [46214761183](https://github.com/RouseRaggio/QUIPUX_PRUEBAS_TECNICAS/actions/runs/46214761183) sobre `ddbca7b`:
```
conclusion=success
verify (ubuntu-latest)  | [INFO] Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
verify (ubuntu-latest)  | Salida idéntica
verify (windows-latest) | [INFO] Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
verify (windows-latest) | Salida idéntica
```
- **D3:** en GitHub, `docs/arquitectura.md` muestra 3 iframes de Mermaid (301, 673 y 708 px de alto) sin mensajes de
  error. Captura en `docs/ai-evidencia/capturas/arquitectura-github.jpg`. El primer intento recibió un 503 de GitHub
  (caída temporal del sitio); el reintento cargó bien.
- **Zip de entrega** (`git archive` de `ddbca7b`, 414 KB, 141 archivos), probado en una carpeta limpia:
  - sin `target/`, `.class`, `.idea`, `node_modules` ni PDFs;
  - `.\mvnw.cmd -B verify` → `Tests run: 74, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`;
  - `verificar.ps1` → "Salida idéntica".

  El zip final se regenera desde el commit de cierre, que solo agrega documentación.
- **Estado de la matriz:** 27 de 28 filas en Verificado. R23 (teórica) queda a cargo de Rouse, que la entrega por
  separado.