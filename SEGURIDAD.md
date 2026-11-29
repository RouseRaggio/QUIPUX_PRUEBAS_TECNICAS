# Análisis de seguridad (Ejercicio 3)

> **Borrador del orquestador (IA, Opus 5.5), pendiente de la revisión de Rouse.** La tabla de riesgos parte de la
> lectura que hizo el orquestador de la respuesta de la IA y de las verificaciones de las etapas 4 y G2. Rouse la
> revisa, ajusta las severidades con su criterio y escribe la valoración final del AI-LOG § Ej. 3.
> **Ajustes pedidos por Rouse tras su revisión (28-nov-2026), pendientes de su aprobación:** precisión del riesgo de la
> consola H2 y contexto de CVE-2021-42392 (§3.1), alcance real de `show-sql` (riesgo 5), justificación de CSRF según el
> modelo de clientes (§4.1), cabecera `Host` y proxies de confianza (§5), y referencias actualizadas.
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
| 5 | `spring.jpa.show-sql=true` | Hibernate escribe en la salida estándar cada sentencia SQL **con marcadores `?`**: expone la estructura (tablas, columnas, consultas) y agrega ruido y coste, pero **no** los valores de los parámetros. Los valores solo se registrarían si además se activa el log de *binding* (`org.hibernate.orm.jdbc.bind` en `TRACE`), que la respuesta no propone. Copiado tal cual a producción, invita a que alguien suba después ese nivel de log | Baja |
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

Por eso `permitAll()` **no** implica por sí solo exposición desde Internet. Con `web-allow-others=false`, el servlet
de H2 rechaza a los clientes que no sean locales, aunque Spring Security los deje pasar. El riesgo de la respuesta es
la **combinación**:
- consola habilitada fuera de desarrollo (capa 1);
- ninguna autenticación de la aplicación delante (capa 2);
- credenciales por defecto de la base (riesgo 1).

Basta con que alguien cambie `web-allow-others` o publique el puerto detrás de un proxy local (que hace ver las
peticiones como locales) para que la consola quede abierta. En este proyecto las tres capas están cerradas por
separado (defensa en profundidad).

*Alcance de la verificación:* las pruebas se hicieron desde la misma máquina. Se comprobaron las capas 1 y 2
(`etapa-04.md`); el rechazo de clientes remotos de la capa 3 es el comportamiento documentado de H2 y **no** se probó
desde otra máquina.

**CVE-2021-42392.** Afecta a la consola de H2 desde la versión **1.1.100 hasta la 2.0.204**, y se corrigió en la
**2.0.206**. Para explotarla hacen falta, a la vez:
- una consola H2 afectada que el atacante pueda alcanzar (capas 1 a 3 abiertas para él);
- poder enviar el formulario de conexión con una clase de driver o URL JNDI (por ejemplo `javax.naming.InitialContext`
  con una URL `ldap://` bajo su control);
- que el servidor pueda abrir conexiones salientes hacia el servidor del atacante.

Con esas condiciones, la consola hace una búsqueda JNDI que puede terminar en ejecución remota de código. **Este
proyecto usa H2 2.4.240** (versión que gestiona Spring Boot 4.1.3, comprobada con `mvnw dependency:list`), posterior a
la corrección. La lección para el Ej. 3 es otra: la respuesta de la IA no fija versión ni condiciona la consola a un
perfil, así que no protege a quien la copie en un proyecto con una versión antigua de H2. Existe además
CVE-2022-23221, un fallo de la consola similar que se corrigió en la 2.1.210, también anterior a la versión usada.

**Lección clave, verificada en este proyecto** (`fallos.md` #12): quitar el valor por defecto **no basta**. En
`@ConfigurationProperties`, Spring Boot enlaza un `${VARIABLE}` sin resolver como texto literal. Sin las variables, la
app arrancó y aceptó como ADMIN el texto `${APP_SEGURIDAD_ADMIN_USUARIO}`.

## 4. Cómo se corrigió en el código

| Riesgo | Corrección | Dónde |
| --- | --- | --- |
Rutas relativas a `playlist-api/src/main/`.

| Riesgo | Corrección | Dónde |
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
  variable en memoria (`:50`), `X-Requested-With: XMLHttpRequest` (`:46`) y `credentials: 'omit'` (`:55`). El
  navegador no adjunta cookies ni credenciales Basic que tuviera en caché: solo viaja la cabecera explícita. El front
  se sirve desde el mismo origen que la API.
- **Postman/newman, Swagger UI y curl:** envían la cabecera `Authorization` de forma explícita.

**Por qué es adecuado para este modelo.** Un ataque CSRF necesita que el navegador de la víctima adjunte
**automáticamente** una credencial a una petición que origina otro sitio. Aquí:
1. Los clientes previstos no usan credenciales ambientales: el front y las herramientas envían la cabecera a mano.
2. El único caso de credencial ambiental es que alguien abra `/lists` directamente en el navegador, vea la ventana
   nativa de Basic y el navegador recuerde la clave. Aun así, un sitio ajeno no puede enviar una petición que cambie
   datos:
   - un formulario HTML solo puede enviar `application/x-www-form-urlencoded`, `multipart/form-data` o `text/plain`, y
     `POST /lists` solo acepta JSON. Con otro tipo, el `@RequestBody` tipado responde **415** (verificado en G2 con
     `x-www-form-urlencoded`; `fallos.md` #17 precisa que el 415 viene del `@RequestBody` tipado y no de `consumes`);
   - un `fetch` de otro origen con `Content-Type: application/json`, o un `DELETE`, exige una pre-solicitud CORS. La
     app no configura CORS: la pre-solicitud `OPTIONS` desde otro origen recibe 401 sin cabeceras
     `Access-Control-Allow-*` (verificado en G2), y el navegador no envía la petición real.
3. Los GET no cambian estado.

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
| Sin Content-Security-Policy; Vue compila las plantillas con `new Function` | Front de demostración | Build con plantillas precompiladas y CSP estricta |
| La cookie `XSRF-TOKEN` de la cadena 3 sin `SameSite` ni `Secure` (sobre HTTP) | No hay rutas no seguras permitidas en esa cadena | `SameSite=Strict` con `setCookieCustomizer` y HTTPS |
| La cabecera `Location` del 201 se construye a partir de la cabecera `Host` de la petición (`ServletUriComponentsBuilder.fromCurrentContextPath()`, `ListaReproduccionController.java:33-34`): un cliente puede hacer que la respuesta apunte a otro dominio | En local no hay proxy, y el riesgo se limita a la respuesta que recibe el propio cliente | Detrás de un proxy: `server.forward-headers-strategy=native`, y que Tomcat acepte `X-Forwarded-*` **solo** de proxies de confianza (`server.tomcat.remoteip.internal-proxies` limitado a sus IP). Además, una **lista controlada de hosts permitidos**: el proxy o el balanceador rechaza cualquier `Host` que no sea el dominio público. Sin estas dos piezas, cualquiera podría falsear el `Host` o los `X-Forwarded-*` |
| `"nombre": 123` se acepta como `"123"` (coerción de Jackson, P8) | No rompe el contrato de salida | Desactivar la coerción si se exige un tipo estricto |
| Rechazos del firewall y de Tomcat (p. ej. `%2F`) salen como 400 sin `problem+json` | Ocurren antes de Spring MVC | Un `RequestRejectedHandler` propio |
| La colección de Postman lleva las claves de demo de `dev` | Marcadas SOLO LOCAL; es el cliente configurado que pide el PDF | Variables de entorno de Postman no versionadas |
