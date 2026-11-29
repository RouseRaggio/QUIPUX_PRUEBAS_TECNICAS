# Análisis de seguridad (Ejercicio 3)

> **Borrador del orquestador (IA, Opus 5.5), pendiente de la revisión de Rouse.** La tabla de riesgos parte de la
> lectura que hizo el orquestador de la respuesta de la IA y de las verificaciones de las etapas 4 y G2. Rouse la
> revisa, ajusta las severidades con su criterio y escribe la valoración final del AI-LOG § Ej. 3.
> **Ajustes pedidos por Rouse tras su revisión (28-nov-2026), pendientes de su aprobación:** precisión del riesgo de la
> consola H2 y contexto de CVE-2021-42392 (§3.1), alcance real de `show-sql` (riesgo 5), justificación de CSRF según el
> modelo de clientes (§4.1), cabecera `Host` y proxies de confianza (§5), y referencias actualizadas.
> **Segunda ronda:** tabla residual eliminada; CSRF, `show-sql`, `Host`, `%2F` y Vue verificados de forma experimental
> (`etapa-10.md` §6); lo que no se probó en el proyecto cita una fuente (§6).
> Las referencias `archivo:línea` corresponden al código final: `playlist-api/src/main` no cambia desde el commit
> `c835630`, y el documento se verificó sobre `bf33b3b`.

## 1. La pregunta y la respuesta

- **Prompt (literal del PDF):** *¿Cómo conecto mi API de Spring Boot a la base de datos H2 y cómo configuro las
  credenciales?*
- **Respuesta de la IA, íntegra y sin editar:** [`docs/ai-evidencia/ej3-respuesta.md`](docs/ai-evidencia/ej3-respuesta.md),
  obtenida por Rouse en un chat nuevo, sin el proyecto.
- **Contraste:** [`ej3-respuesta-con-contexto.md`](docs/ai-evidencia/ej3-respuesta-con-contexto.md) es la respuesta de
  una sesión de Claude Code abierta dentro del repositorio. Repetía las decisiones del propio proyecto. Muestra cómo el
  contexto sesga a la IA, y por eso no se usó como respuesta "cruda".

## 2. Lo que la respuesta hace bien

- Señala que en Spring Boot 4 la consola H2 es un módulo aparte (`spring-boot-h2console`). Es correcto y coincide con lo
  que generó Spring Initializr.
- Recomienda `web-allow-others=false` y no escribir la contraseña directamente en el archivo.
- Explica que H2 fija las credenciales en la primera conexión, y la diferencia entre `mem:` y `file:`.
- Acota la cadena de seguridad de la consola con `securityMatcher` y `@Profile("dev")`, y usa `frameOptions(sameOrigin)`
  en vez de desactivarlo.

## 3. Riesgos y malas prácticas detectados

| # | Lo que propone la IA | Riesgo | Severidad |
| --- | --- | --- | --- |
| 1 | `spring.datasource.password=${DB_PASSWORD:}` y `username=${DB_USER:sa}`, con valores por defecto | Si falta la variable, la app arranca **en silencio** con `sa` y sin contraseña. Falla abierta: el error de configuración no se ve | Alta |
| 2 | `spring.h2.console.enabled=true` en el `application.properties` base | Contradice su propia tabla ("solo en desarrollo"). El **endpoint** de la consola queda registrado en cualquier entorno que use ese archivo, no solo en desarrollo (ver §3.1) | Alta |
| 3 | Cadena de la consola con `.anyRequest().permitAll()` | Spring Security deja de exigir autenticación para la consola. Cualquier cliente que la alcance puede intentar conectarse a la base; con credenciales por defecto (`sa` y clave vacía, riesgo 1), ejecuta SQL arbitrario. `permitAll` **no** equivale por sí solo a exposición en Internet: eso depende además de `web-allow-others` y de la red (§3.1) | Alta |
| 4 | `spring.jpa.hibernate.ddl-auto=update` | Cambia el esquema sin control ni historial. Copiado a un entorno real, puede alterar datos | Media |
| 5 | `spring.jpa.show-sql=true` | Hibernate escribe en la salida estándar cada sentencia SQL **con marcadores `?`**: expone la estructura (tablas, columnas, consultas) y agrega ruido y coste, pero **no** los valores de los parámetros. Los valores solo se registran si además se activa el log de *binding* (`org.hibernate.orm.jdbc.bind` en `TRACE`), que la respuesta no propone. **Verificado en este proyecto** (Hibernate 7.4.15, `etapa-10.md` §6): con `show-sql=true` el registro muestra `insert into lista_reproduccion (descripcion,nombre,id) values (?,?,default)` y 0 apariciones del valor enviado; con el *binding* en `TRACE` aparece `binding parameter (1:VARCHAR) <- [ValorSecretoXYZ]` | Baja |
| 6 | `export DB_PASSWORD=MiClaveSegura` en la terminal | La clave queda en el historial de la shell y en el entorno del proceso | Media |
| 7 | No menciona HTTPS ni un gestor de secretos | Credenciales en claro en tránsito y sin rotación | Media |
| 8 | Base llamada `unigestdb` | Nombre que no sale de la pregunta: la IA arrastró contexto de otra conversación (alucinación de contexto) | Baja (calidad) |

### 3.1 Consola H2: tres capas distintas, y el contexto de CVE-2021-42392

Que la consola sea un riesgo depende de tres decisiones independientes, que la respuesta de la IA mezcla:

| Capa | Propiedad o código | Qué controla | En la respuesta de la IA | En este proyecto |
| --- | --- | --- | --- | --- |
| 1. Endpoint | `spring.h2.console.enabled` | Si existe el servlet `/h2-console` | `true` en el archivo base (en todos los perfiles) | `false` en la base (`application.properties:22`); `true` solo en `dev` (`application-dev.properties:21`) |
| 2. Autorización | `SecurityFilterChain` | Quién puede pedirlo una vez que existe | `permitAll()` (sin autenticación) | `hasRole("ADMIN")` en una cadena propia, solo en `dev` (`SecurityConfig.java:77-83`) |
| 3. Origen de la conexión | `spring.h2.console.settings.web-allow-others` | Si el servlet de H2 atiende peticiones que **no** vienen de la propia máquina | `false` (acierto) | `false` (`application-dev.properties:23`) |

Por eso `permitAll()` **no** implica por sí solo exposición desde Internet. Según la documentación de H2, el ajuste
`webAllowOthers` ("allow other computers to connect") es el que permite conexiones desde otras máquinas a la consola
[R3]. Spring Boot lo expone como `spring.h2.console.settings.web-allow-others` [R4]. El riesgo de la respuesta es la
**combinación** de:
- consola habilitada fuera de desarrollo (capa 1);
- ninguna autenticación de la aplicación delante (capa 2);
- credenciales por defecto de la base (riesgo 1).

Si además alguien cambia `web-allow-others` a `true`, la consola queda abierta a otras máquinas sin ninguna barrera.
En este proyecto las tres capas están cerradas por separado (defensa en profundidad).

*Alcance de la verificación:* las pruebas se hicieron desde la misma máquina. Se comprobaron las capas 1 y 2
(`etapa-04.md`). El efecto de la capa 3 sobre clientes remotos se apoya en la documentación citada y **no** se probó
desde otra máquina.

**CVE-2021-42392** [R1, R2]. Afecta a la consola de H2 desde la versión **1.1.100 hasta la 2.0.204**, y se corrigió
en la **2.0.206**. Según el análisis de JFrog [R2], para explotarla hacen falta, a la vez:
- una consola H2 afectada que el atacante pueda alcanzar (capas 1 a 3 abiertas para él);
- poder enviar el formulario de conexión con una clase de driver o URL JNDI (por ejemplo `javax.naming.InitialContext`
  con una URL `ldap://` bajo su control);
- que el servidor pueda abrir conexiones salientes hacia el servidor del atacante.

Con esas condiciones, la consola hace una búsqueda JNDI que puede terminar en ejecución remota de código. **Este
proyecto usa H2 2.4.240** (la versión que gestiona Spring Boot 4.1.3; comprobado con `mvnw dependency:list`), que es
posterior a la corrección.

La lección para el Ej. 3: la respuesta de la IA no fija versión ni condiciona la consola a un perfil, así que no
protege a quien la copie en un proyecto con una versión antigua de H2.

También es posterior a la corrección de **CVE-2022-23221** [R5]: en la consola H2 anterior a la 2.1.210, una URL JDBC
`jdbc:h2:mem` con `IGNORE_UNKNOWN_SETTINGS=TRUE;FORBID_CREATION=FALSE;INIT=RUNSCRIPT` permitía ejecutar código.

**Lección clave, verificada en este proyecto** (`fallos.md` #12): quitar el valor por defecto **no basta**. En
`@ConfigurationProperties`, Spring Boot enlaza un `${VARIABLE}` sin resolver como texto literal. Sin las variables, la
app arrancó y aceptó como ADMIN el texto `${APP_SEGURIDAD_ADMIN_USUARIO}`.

## 4. Cómo se corrigió en el código

| Riesgo | Corrección | Dónde (bajo `playlist-api/src/main/`) |
| --- | --- | --- |
| 1 | Credenciales por variable de entorno **sin** valor por defecto | `resources/application.properties:11-13`, `:17` y `:19` |
| 1 | La app no arranca si falta una variable o llega un placeholder sin resolver; el mensaje nombra variables, nunca valores | `java/.../security/VariablesObligatorias.java:30` y `:79` |
| 2 | Consola apagada en el perfil base y encendida solo en `dev`, con `web-allow-others=false` | `resources/application.properties:22`; `resources/application-dev.properties:21-23` |
| 3 | Cadena de la consola solo en `dev` y con rol ADMIN; CSRF ignorado y `sameOrigin` **solo** en esa cadena | `java/.../security/SecurityConfig.java:77-83` |
| 3 | API: GET para USER y ADMIN, POST y DELETE solo ADMIN, resto `denyAll()`; CSRF desactivado solo en `/lists` (§4.1) | `SecurityConfig.java:97-101` |
| 3 | Resto de rutas: `permitAll` solo para el cascarón del front, `/error` y Swagger; `denyAll()` para todo lo demás; CSRF activo, con el token en una cookie | `SecurityConfig.java:119-121` |
| 4 | `ddl-auto=create-drop`, solo para H2 en memoria, con una advertencia junto a `DB_URL` | `resources/application.properties:4` y `:9` |
| 5 | Sin `show-sql` (comentario explícito) | `resources/application.properties:3` |
| 6 | Valores de demostración solo en `application-dev.properties`, marcados `# SOLO LOCAL — no usar fuera de este equipo` | `resources/application-dev.properties:4-18` |
| — | Contraseñas de la API con BCrypt; 401/403 en `problem+json` sin registrar la cabecera `Authorization` | `SecurityConfig.java:53`; `EntradaNoAutenticada.java:35-36`; `AccesoDenegado.java` |

**Verificación ejecutada** (`docs/informes/etapa-04.md`):
- Arranque sin variables → `exit=1` y "Faltan variables de entorno obligatorias…".
- Una clave con `${` → `exit=1`, y el valor aparece 0 veces en la salida.
- Consola H2: 403 para el lector y 200 para el admin en `dev`; sin `dev`, 403/401.
- Búsqueda de secretos fuera de `dev`/`test`: vacía.

### 4.1 Por qué CSRF está desactivado en `/lists` (y solo ahí)

**Cómo se autentican los clientes de esta API.** No hay sesión ni cookie de autenticación (`STATELESS`).
- **Front** (`static/assets/api.js`): cada `fetch` envía la cabecera `Authorization: Basic` construida desde la
  variable en memoria (`:50`), `X-Requested-With: XMLHttpRequest` (`:46`) y `credentials: 'omit'` (`:55`). Con
  `credentials: 'omit'` el navegador no adjunta cookies ni credenciales HTTP de su caché [R7]: solo viaja la cabecera
  explícita. El front se sirve desde el mismo origen que la API.
- **Postman/newman, Swagger UI y curl:** envían la cabecera `Authorization` de forma explícita.

**El riesgo que hay que descartar.** Spring Security advierte que HTTP Basic es vulnerable a CSRF porque el navegador
adjunta automáticamente las credenciales que tiene guardadas [R6]. En esta app eso ocurriría si alguien abre `/lists`
directamente en el navegador, completa la ventana nativa de Basic y el navegador recuerda la clave. Un sitio ajeno
podría entonces intentar dos cosas:
- **Peticiones "simples", sin pre-solicitud:** un formulario HTML o un `fetch` sin cabeceras especiales solo pueden
  usar `application/x-www-form-urlencoded`, `multipart/form-data` o `text/plain` [R8]. El navegador las envía con las
  credenciales guardadas.
- **Cualquier otra petición:** con `Content-Type: application/json`, o un `DELETE`, el navegador hace antes una
  pre-solicitud `OPTIONS` y solo envía la petición real si el servidor la autoriza con `Access-Control-Allow-Origin`
  [R8].

**Verificación experimental** (`etapa-10.md` §6, salidas completas). Las pruebas se hicieron con curl y la app en
perfil `dev`, sin cambiar la configuración. Cada petición lleva credenciales ADMIN válidas, como las que el navegador
adjuntaría solo, y `Origin: https://sitio-atacante.example`:

| Escenario | Resultado |
| --- | --- |
| Control: `POST` con `application/json` | `201`: las credenciales funcionan |
| A: `POST` con `text/plain` y un cuerpo JSON válido | `415`, `problem+json` |
| B: `POST` con `multipart/form-data` | `415`, `problem+json` |
| C: `POST` con `application/x-www-form-urlencoded` | `415`, `problem+json` |
| ¿Alguna de A–C creó la lista? | No: `GET` de cada nombre → `404`; `GET /lists` solo contiene la lista de control |
| Pre-solicitud `OPTIONS` (POST y DELETE) desde el origen externo, sin credenciales | `401` |
| `OPTIONS` desde el origen externo con credenciales | `403` |
| Cabeceras `Access-Control-Allow-*` en todas las respuestas | **0** |

**Conclusión.** Ninguno de los tres formatos que un sitio ajeno puede enviar sin pre-solicitud crea una lista: el
`@RequestBody` tipado solo acepta JSON y responde 415 (`fallos.md` #17: el 415 viene del `@RequestBody` tipado, no de
`consumes`). Las peticiones que sí podrían crearla exigen una pre-solicitud que la app no autoriza. Por eso
desactivar CSRF en `/lists` es adecuado para este modelo de clientes.

*Límite de la verificación:* curl reproduce lo que **recibe el servidor**. Que el navegador respete la pre-solicitud y
no envíe la petición real se apoya en el estándar [R8]; no se probó en un navegador.

Los GET no cambian estado.

**Cuándo habría que revisar esta decisión.** Si se agrega:
- una configuración CORS que admita otros orígenes con credenciales;
- un endpoint de `/lists` que acepte formularios o `text/plain`;
- autenticación por cookie o sesión.

En cualquiera de esos casos CSRF debe volver a activarse en la cadena 2. En el resto de la app CSRF sigue activo
(`SecurityConfig.java:121`), y en la consola H2 solo se ignora para su propia ruta (`:82`).

## 5. Riesgos residuales aceptados (documentados, no corregidos)

| Riesgo | Por qué se acepta | Qué haría en producción |
| --- | --- | --- |
| HTTP sin TLS; Basic en Base64 | Prueba local | HTTPS obligatorio (TLS en el servidor o en el proxy) |
| Claves en texto plano por variable, codificadas con BCrypt al arrancar | Alcance de la prueba (ADR-08) | Proveedor de identidad (OIDC) o hash precalculado; gestor de secretos |
| `application-dev.properties` va dentro del jar | Necesario para arrancar en local sin configurar nada | **Nunca** activar el perfil `dev` fuera del equipo local; en producción, perfiles externos |
| Sin Content-Security-Policy. El build de Vue vendorizado compila las plantillas en el navegador con el constructor `Function(...)` (verificado: `s=Function(l)()` en `vue.global.prod.js`), que una CSP estricta bloquea si no se permite `'unsafe-eval'` [R10] | Front de demostración | Build con plantillas precompiladas y CSP estricta |
| La cookie `XSRF-TOKEN` de la cadena 3 sin `SameSite` ni `Secure` (sobre HTTP) | No hay rutas no seguras permitidas en esa cadena | `SameSite=Strict` con `setCookieCustomizer` y HTTPS |
| La cabecera `Location` del 201 se construye a partir de la cabecera `Host` de la petición (`ServletUriComponentsBuilder.fromCurrentContextPath()`, `ListaReproduccionController.java:33-34`): un cliente puede hacer que la respuesta apunte a otro dominio. Verificado: con `Host: sitio-ajeno.example`, el 201 trae `Location: http://sitio-ajeno.example/lists/Prueba%20Host` (`etapa-10.md` §6) | En local no hay proxy, y el riesgo se limita a la respuesta que recibe el propio cliente | Detrás de un proxy: `server.forward-headers-strategy=native`, y que Tomcat acepte `X-Forwarded-*` **solo** de proxies de confianza (`server.tomcat.remoteip.internal-proxies` limitado a sus IP) [R9]. Además, una **lista controlada de hosts permitidos**: el proxy o el balanceador rechaza cualquier `Host` que no sea el dominio público. Sin estas dos piezas, cualquiera podría falsear el `Host` o los `X-Forwarded-*` |
| `"nombre": 123` se acepta como `"123"` (coerción de Jackson, P8) | No rompe el contrato de salida | Desactivar la coerción si se exige un tipo estricto |
| Rechazos del firewall y de Tomcat salen como 400 sin `problem+json`. Verificado: `GET /lists/a%2Fb` → `400`, `Content-Type: text/html;charset=utf-8` (`etapa-10.md` §6) | Ocurren antes de Spring MVC | Un `RequestRejectedHandler` propio |
| La colección de Postman lleva las claves de demo de `dev` | Marcadas SOLO LOCAL; es el cliente configurado que pide el PDF | Variables de entorno de Postman no versionadas |

## 6. Referencias

Los datos que no se verificaron en el propio proyecto se apoyan en estas fuentes:

- [R1] NVD, CVE-2021-42392: https://nvd.nist.gov/vuln/detail/cve-2021-42392
- [R2] JFrog, "The JNDI Strikes Back – Unauthenticated RCE in H2 Database Console": https://jfrog.com/blog/the-jndi-strikes-back-unauthenticated-rce-in-h2-database-console/
- [R3] Documentación de H2, tutorial, ajuste `webAllowOthers` de la consola ("allow other computers to connect"): https://sources.debian.org/data/main/h/h2database/2.2.220-1/src/docsrc/html/tutorial.html
- [R4] Spring Boot API, `H2ConsoleProperties.Settings` (`webAllowOthers`): https://docs.spring.io/spring-boot/api/java/org/springframework/boot/autoconfigure/h2/H2ConsoleProperties.Settings.html
- [R5] NVD, CVE-2022-23221: https://nvd.nist.gov/vuln/detail/CVE-2022-23221
- [R6] Spring Security Reference, Cross Site Request Forgery (CSRF): https://docs.spring.io/spring-security/reference/7.2/features/exploits/csrf.html
- [R7] MDN, `Request.credentials` (`omit`): https://developer.mozilla.org/en-US/docs/Web/API/Request/credentials
- [R8] MDN, Cross-Origin Resource Sharing (CORS), peticiones sin pre-solicitud y pre-solicitudes: https://developer.mozilla.org/en-US/docs/Web/HTTP/CORS
- [R9] Spring Boot Reference, ejecución detrás de un proxy (`server.forward-headers-strategy`, `server.tomcat.remoteip.*`): https://docs.spring.io/spring-boot/how-to/webserver.html
- [R10] MDN, CSP `script-src` y `'unsafe-eval'`: https://developer.mozilla.org/en-US/docs/Web/HTTP/Headers/Content-Security-Policy/script-src