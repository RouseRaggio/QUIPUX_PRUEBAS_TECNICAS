Hoy [application.properties](playlist-api/src/main/resources/application.properties) solo tiene `spring.application.name`, y la app igual arranca. Como H2 está en el classpath, Spring Boot crea por su cuenta una base en memoria con el usuario `sa` y sin contraseña. Ese es justo el comportamiento por defecto que el Ejercicio 3 pide criticar. Lo que sigue es la configuración que ya fijaste en `docs/DECISIONES.md` §7 (ADR-08).

## 1. Dependencias
Las dos que necesitas ya están en el `pom.xml`:
- **`com.h2database:h2`** (runtime): el driver.
- **`spring-boot-h2console`**: en Boot 4 la consola es un módulo aparte.

El driver y el dialecto de Hibernate se deducen solos de la URL `jdbc:h2:...`, así que no hace falta configurar ninguno de los dos.

## 2. Configuración base, sin secretos
En `application.properties`, cada credencial se toma de una variable de entorno, **sin valor por defecto**. Si falta una variable, la app no arranca:

```properties
spring.application.name=playlist-api

# DB_URL es SOLO para H2 en memoria: con ddl-auto=create-drop, apuntarla a una base real la BORRARÍA.
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USUARIO}
spring.datasource.password=${DB_CLAVE}
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.open-in-view=false

# Consola H2 apagada fuera de dev
spring.h2.console.enabled=false

# Usuarios de la API (UsuariosProperties, con @NotBlank en cada campo)
app.seguridad.admin.usuario=${APP_SEGURIDAD_ADMIN_USUARIO}
app.seguridad.admin.clave=${APP_SEGURIDAD_ADMIN_CLAVE}
app.seguridad.lector.usuario=${APP_SEGURIDAD_LECTOR_USUARIO}
app.seguridad.lector.clave=${APP_SEGURIDAD_LECTOR_CLAVE}
```

## 3. Perfiles `dev` y `test`
- **`application-dev.properties`:** valores de demostración, encabezados con `# SOLO LOCAL — no usar fuera de este equipo`. Por ejemplo, `spring.datasource.url=jdbc:h2:mem:playlistdb`. Además activa la consola con `spring.h2.console.enabled=true`, `spring.h2.console.path=/h2-console` y `spring.h2.console.settings.web-allow-others=false`.
- **`src/test/resources/application-test.properties`:** valores ficticios. Las pruebas lo usan con `@ActiveProfiles("test")`.

## 4. Cómo arrancarla
Con variables de entorno, sin perfil (sería el caso "real"):

```powershell
$env:DB_URL="jdbc:h2:mem:playlistdb"; $env:DB_USUARIO="app"; $env:DB_CLAVE="<clave>"; $env:APP_SEGURIDAD_ADMIN_USUARIO="admin"; $env:APP_SEGURIDAD_ADMIN_CLAVE="<clave>"; $env:APP_SEGURIDAD_LECTOR_USUARIO="lector"; $env:APP_SEGURIDAD_LECTOR_CLAVE="<clave>"; .\mvnw.cmd spring-boot:run
```

Con el perfil `dev`:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## 5. Detalles a tener en cuenta
- **Credenciales de H2 en memoria:** el usuario y la clave se fijan con la primera conexión, que es la que crea la base. En la práctica solo protegen la consola, porque nadie más se conecta. Igual conviene sacarlas de variables, para que el patrón sirva cuando se use una base real.
- **Seguridad de la consola:** solo existe en `dev`, en la cadena 1 con `hasRole("ADMIN")` y `frameOptions().sameOrigin()`. Fuera de `dev` la ruta cae en el `denyAll()` de la cadena 3.
- **Paquete de `PathRequest.toH2Console()`:** cambió respecto de Boot 3 (DECISIONES §1.1). Confírmalo antes de copiar código de Boot 3.
- **Contraseñas de la API:** llegan en texto plano por variable de entorno y se codifican con BCrypt al arrancar. Esta limitación ya está documentada en el ADR-08.

Según el `CLAUDE.md`, no escribo código de producción: esta configuración es la tarea T3, que le corresponde al agente `seguridad`.
