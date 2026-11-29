# Análisis de seguridad (Ejercicio 3)

> **Borrador del orquestador (IA, Opus 5.5), pendiente de la revisión de Rouse.** La tabla de riesgos parte de la
> lectura que hizo el orquestador de la respuesta de la IA y de las verificaciones de las etapas 4 y G2. Rouse la
> revisa, ajusta las severidades con su criterio y escribe la valoración final del AI-LOG § Ej. 3. Las referencias
> `archivo:línea` corresponden al commit `6ba45ef`.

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
| 2 | `spring.h2.console.enabled=true` en el `application.properties` base | Contradice su propia tabla ("solo en desarrollo"). La consola queda activa en cualquier entorno que use ese archivo | Alta |
| 3 | Cadena de la consola con `.anyRequest().permitAll()` | Cualquiera que llegue al puerto ejecuta SQL arbitrario contra la base. Algunas versiones de H2 tuvieron fallos de ejecución remota de código a través de la consola | Alta |
| 4 | `spring.jpa.hibernate.ddl-auto=update` | Cambia el esquema sin control ni historial. Copiado a un entorno real, puede alterar datos | Media |
| 5 | `spring.jpa.show-sql=true` | Vuelca sentencias, y potencialmente datos, en los registros | Media |
| 6 | `export DB_PASSWORD=MiClaveSegura` en la terminal | La clave queda en el historial de la shell y en el entorno del proceso | Media |
| 7 | No menciona HTTPS ni un gestor de secretos | Credenciales en claro en tránsito y sin rotación | Media |
| 8 | Base llamada `unigestdb` | Nombre que no sale de la pregunta: la IA arrastró contexto de otra conversación (alucinación de contexto) | Baja (calidad) |

**Lección clave, verificada en este proyecto** (`fallos.md` #12): quitar el valor por defecto **no basta**. En
`@ConfigurationProperties`, Spring Boot enlaza un `${VARIABLE}` sin resolver como texto literal. Sin las variables, la
app arrancó y aceptó como ADMIN el texto `${APP_SEGURIDAD_ADMIN_USUARIO}`.

## 4. Cómo se corrigió en el código

| Riesgo | Corrección | Dónde |
| --- | --- | --- |
| 1 | Credenciales por variable de entorno **sin** valor por defecto | `playlist-api/src/main/resources/application.properties:11-13` y `:17` |
| 1 | La app no arranca si falta una variable o llega un placeholder sin resolver; el mensaje nombra variables, nunca valores | `security/VariablesObligatorias.java:30` y `:79` |
| 2 | Consola apagada en el perfil base y encendida solo en `dev`, con `web-allow-others=false` | `application.properties:22`; `application-dev.properties:21-23` |
| 3 | Cadena de la consola solo en `dev` y con rol ADMIN; CSRF ignorado y `sameOrigin` **solo** en esa cadena | `security/SecurityConfig.java:77-83` |
| 3 | El resto de la app: `denyAll()` por defecto; CSRF desactivado solo en `/lists`, con su justificación (ADR-06) | `SecurityConfig.java:98-101` y `:120` |
| 4 | `ddl-auto=create-drop`, solo para H2 en memoria, con una advertencia junto a `DB_URL` | `application.properties:4` y `:9` |
| 5 | Sin `show-sql` | `application.properties` |
| 6 | Valores de demostración solo en `application-dev.properties`, marcados `# SOLO LOCAL — no usar fuera de este equipo` | `application-dev.properties:4-17` |
| — | Contraseñas de la API con BCrypt; 401/403 en `problem+json` sin registrar la cabecera `Authorization` | `SecurityConfig.java:53`; `EntradaNoAutenticada`, `AccesoDenegado` |

**Verificación ejecutada** (`docs/informes/etapa-04.md`):
- Arranque sin variables → `exit=1` y "Faltan variables de entorno obligatorias…".
- Una clave con `${` → `exit=1`, y el valor aparece 0 veces en la salida.
- Consola H2: 403 para el lector y 200 para el admin en `dev`; sin `dev`, 403/401.
- Búsqueda de secretos fuera de `dev`/`test`: vacía.

## 5. Riesgos residuales aceptados (documentados, no corregidos)

| Riesgo | Por qué se acepta | Qué haría en producción |
| --- | --- | --- |
| HTTP sin TLS; Basic en Base64 | Prueba local | HTTPS obligatorio (TLS en el servidor o en el proxy) |
| Claves en texto plano por variable, codificadas con BCrypt al arrancar | Alcance de la prueba (ADR-08) | Proveedor de identidad (OIDC) o hash precalculado; gestor de secretos |
| `application-dev.properties` va dentro del jar | Necesario para arrancar en local sin configurar nada | **Nunca** activar el perfil `dev` fuera del equipo local; en producción, perfiles externos |
| Sin Content-Security-Policy; Vue compila las plantillas con `new Function` | Front de demostración | Build con plantillas precompiladas y CSP estricta |
| La cookie `XSRF-TOKEN` de la cadena 3 sin `SameSite` ni `Secure` (sobre HTTP) | No hay rutas no seguras permitidas en esa cadena | `SameSite=Strict` con `setCookieCustomizer` y HTTPS |
| `Location` se construye con la cabecera `Host` del cliente | Local | `server.forward-headers-strategy` y hosts permitidos detrás del proxy |
| `"nombre": 123` se acepta como `"123"` (coerción de Jackson, P8) | No rompe el contrato de salida | Desactivar la coerción si se exige un tipo estricto |
| Rechazos del firewall y de Tomcat (p. ej. `%2F`) salen como 400 sin `problem+json` | Ocurren antes de Spring MVC | Un `RequestRejectedHandler` propio |
| La colección de Postman lleva las claves de demo de `dev` | Marcadas SOLO LOCAL; es el cliente configurado que pide el PDF | Variables de entorno de Postman no versionadas |
