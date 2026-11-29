> **SUPERADO (revisión G3).** Rouse pidió después al orquestador que escribiera los tests; el cuerpo de
> `AutorizacionYCicloDeVidaTest` lo escribió la IA (`docs/informes/etapa-05.md`). Este esqueleto NO debe citarse en el
> AI-LOG como trabajo propio.

# T5a — Esqueleto para los tests de Rouse (H2 y H3)

> Apoyo de IA (orquestador, Opus 5.5). Va en el AI-LOG § Ej. 2, en "Lo que implementé o corregí yo mismo".
> El orquestador entrega solo la estructura: anotaciones, credenciales del perfil `test` y la firma de cada método.
> Las peticiones y las aserciones las escribe Rouse.

**Dónde va:** `playlist-api/src/test/java/com/prueba/playlist/web/AutorizacionYCicloDeVidaTest.java`. Créalo cuando S5
termine: S5 está compilando `src/test` y un archivo a medio escribir rompería su build.

```java
package com.prueba.playlist.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Tests escritos por Rouse (Ej. 2, T5a): H2 autorización por roles y H3 ciclo de vida del DELETE. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AutorizacionYCicloDeVidaTest {

    // Credenciales ficticias de src/test/resources/application-test.properties
    private static final RequestPostProcessor ADMIN  = httpBasic("admin-test", "ficticia-admin-test");
    private static final RequestPostProcessor LECTOR = httpBasic("lector-test", "ficticia-lector-test");

    @Autowired
    private MockMvc mvc;

    // ---------- H2: autorización por roles ----------

    @Test
    void lectorNoPuedeCrearLista() throws Exception {
        // TODO Rouse: POST /lists con LECTOR y un JSON válido → esperar 403 y Content-Type problem+json.
        //      Comprobar también que la lista NO quedó creada (GET con ADMIN → 404).
    }

    @Test
    void lectorNoPuedeBorrarLista() throws Exception {
        // TODO Rouse: crear una lista con ADMIN; DELETE con LECTOR → 403; GET con LECTOR → 200 (sigue existiendo).
    }

    @Test
    void lectorPuedeLeer() throws Exception {
        // TODO Rouse: crear una lista con ADMIN; GET /lists y GET /lists/{nombre} con LECTOR → 200.
    }

    // ---------- H3: ciclo de vida del DELETE ----------

    @Test
    void borrarDevuelve204YLuegoLaListaYaNoExiste() throws Exception {
        // TODO Rouse: crear con ADMIN → 201; DELETE con ADMIN → 204 y cuerpo vacío;
        //      GET → 404; DELETE de nuevo → 404 (problem+json).
    }
}
```

**Usa un nombre de lista distinto en cada test**: todos los tests de la clase comparten el contexto y la base H2.

## Ejecutar solo tu clase

Desde `playlist-api` (y con S5 y S6 ya terminados):
```powershell
.\mvnw.cmd -B verify "-Dtest=AutorizacionYCicloDeVidaTest"
```

## Ruptura controlada (tu condición: el test debe detectar la regresión)

| Test | Qué romper temporalmente | Dónde | Resultado esperado |
| --- | --- | --- | --- |
| H2 | Cambiar `.requestMatchers(HttpMethod.POST, "/lists").hasRole(ROL_ADMIN)` por `.hasAnyRole(ROL_USER, ROL_ADMIN)` | `security/SecurityConfig.java`, cadena 2 | `lectorNoPuedeCrearLista` falla: espera 403 y recibe 201 |
| H3 | En `ListaReproduccionService#eliminar`, comentar `repositorio.delete(lista);` | `service/ListaReproduccionService.java` | `borrarDevuelve204...` falla: el GET posterior da 200, no 404 |

Ejecuta, copia la línea `expected:<...> but was:<...>` al AI-LOG, restaura el original y comprueba que no quede nada:
`git diff --quiet -- playlist-api/src/main; $LASTEXITCODE` debe devolver `0`.
