# Cobertura JaCoCo "después": suite completa sin los tests de Rouse (T5b)

**Qué se comparó, sin maquillar.** "Antes" (`cobertura-antes.md`) midió **solo la tanda generada por IA** (8 tests:
`ListaReproduccionControllerTest` y `ListaReproduccionServiceTest`). "Después" mide **toda la suite actual**: esa tanda
**más** `ApiContratoVerificacionTest` y `PlaylistApiApplicationTests` (que en "antes" se excluyeron a propósito) **más**
los 6 archivos nuevos de S5 (H1, H4, H5, H6, H7, H8). **No incluye** los tests de Rouse (H2 y H3,
`AutorizacionYCicloDeVidaTest`, T5a), que aún no existen. Por eso la mejora no es atribuible solo a S5: una parte la
aportan los dos archivos que "antes" no se ejecutaban (ver "Atribución" abajo).

Medición hecha en una copia aislada (`scratchpad\copia-t5`, mismo `pom.xml`, `src/main` y `src/test` del repo, sin
`static/`), con `src/main` restaurado y `git diff --quiet -- playlist-api/src/main` = 0.

```powershell
.\mvnw.cmd -B clean verify
```
```
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.PlaylistApiApplicationTests
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.repository.ListaReproduccionRepositoryTest
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.service.ListaReproduccionServiceCarreraTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.service.ListaReproduccionServiceTest
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ApiContratoVerificacionTest
Tests run: 9, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ContratoJsonTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ListaReproduccionControllerTest
Tests run: 9, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ListasApiIntegrationTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ManejadorErroresTest
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ValidacionListaTest
Tests run: 70, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Por paquete (calculado de `target/site/jacoco/jacoco.csv`)

| Paquete | Líneas antes | Líneas después | Ramas antes | Ramas después |
| --- | --- | --- | --- | --- |
| `com.prueba.playlist.domain` | 6/27 (22,2 %) | **26/27 (96,3 %)** | n/a | n/a |
| `com.prueba.playlist` | 1/3 (33,3 %) | 1/3 (33,3 %) | n/a | n/a |
| `com.prueba.playlist.dto` | 2/2 (100,0 %) | 2/2 (100,0 %) | n/a | n/a |
| `com.prueba.playlist.security` | 73/104 (70,2 %) | **85/104 (81,7 %)** | 5/16 (31,3 %) | **7/16 (43,8 %)** |
| `com.prueba.playlist.service` | 15/43 (34,9 %) | **43/43 (100,0 %)** | 2/14 (14,3 %) | **13/14 (92,9 %)** |
| `com.prueba.playlist.web` | 20/30 (66,7 %) | **30/30 (100,0 %)** | n/a | n/a |
| **Total** | 117/209 (56,0 %) | **187/209 (89,5 %)** (89,47 %) | 7/30 (23,3 %) | **20/30 (66,7 %)** |

Las líneas totales no cambian (209), así que la comparación es sobre el mismo código.

### Por clase (líneas no cubiertas, líneas cubiertas, ramas no cubiertas, ramas cubiertas)

```
domain.ListaReproduccion,1,11,0,0
domain.Cancion,0,15,0,0
PlaylistApiApplication,2,1,0,0
dto.CancionDto,0,1,0,0
dto.ListaReproduccionDto,0,1,0,0
security.UsuariosProperties.Usuario,1,1,0,0
security.RespuestaProblema,0,10,0,0
security.AccesoDenegado,3,4,0,0
security.UsuariosProperties,0,1,0,0
security.EntradaNoAutenticada,0,9,0,2
security.VariablesObligatorias,10,23,9,5
security.SecurityConfig,5,37,0,0
service.ListaReproduccionMapper,0,10,0,2
service.ListaReproduccionService,0,29,1,11
service.ListaNoEncontradaException,0,2,0,0
service.ListaDuplicadaException,0,2,0,0
web.ManejadorErrores,0,19,0,0
web.ListaReproduccionController,0,11,0,0
```

## Atribución (cuánto sube cada grupo, sin inflar)

- Lo que "antes" ya no medía y ahora sí: `ApiContratoVerificacionTest` (12 tests) y `PlaylistApiApplicationTests`. Aporta
  parte del salto en `service` y `web` (ciclo completo, `listar`, `eliminar`). No es mérito de S5.
- Lo que aportan los archivos de S5, comprobado por las rupturas controladas (`s5.md`): `RespuestaProblema` y
  `EntradaNoAutenticada` (las 2 ramas del `X-Requested-With`, H1), `ManejadorErrores` 409/400/500 (H5, H8),
  `Cancion` y `ListaReproduccion` (H4, ejecutan JPA real), la rama de la carrera en `ListaReproduccionService` (H5) y
  la validación de `ListaReproduccionDto` (H6, aunque JaCoCo no lo muestra: los `record` solo tienen el constructor,
  las anotaciones no cuentan como líneas).
- **El porcentaje no mide lo que más importa.** `dto` sigue en 2/2 igual que antes, pero ahora sus reglas se ejecutan
  con 14 nombres inválidos y 4 válidos; lo demuestra la ruptura de H6 (8 fallos al aflojar el `@Pattern`), no JaCoCo.

## Qué quedó sin cubrir y por qué

| Elemento | Líneas / ramas sin cubrir | Motivo |
| --- | --- | --- |
| `security.AccesoDenegado` | 3 líneas | El 403 es H2, reservado a Rouse (T5a); no se implementó aquí. |
| `security.VariablesObligatorias` | 10 líneas, 9 ramas (de 14) | Es H10 (arranque sin variables / placeholder), pospuesto por Rouse; hay verificación manual en G2. |
| `security.SecurityConfig` | 5 líneas (80 a 84) | Cadena 1 de la consola H2 (solo perfil `dev` y `spring.h2.console.enabled`): el perfil `test` no la crea. Relacionada con H10. |
| `security.UsuariosProperties.Usuario` | 1 línea | El `toString()` que oculta la clave: ningún test lo invoca (nada lo imprime). Ver limitaciones. |
| `PlaylistApiApplication` | 2 líneas | El `main(...)`: los tests arrancan el contexto con `@SpringBootTest`, no con `main`. |
| `domain.ListaReproduccion` | 1 línea | `getId()`, sin uso (el `id` no sale en el JSON por diseño). |
| `service.ListaReproduccionService` | 1 rama (de 14) | `t.getCause() == t ? null : ...` en `nombraRestriccionUnica`: la rama de una excepción que es su propia causa; defensa contra bucles que no ocurre con H2. |
| `GET /lists` (H9) | sin hueco en líneas | H9 estaba pospuesto, pero `listar` queda ejecutado por `ApiContratoVerificacionTest`. No hay un test específico de orden por nombre ni de `[]`; sigue pendiente como aserción. |
| H2 y H3 (Rouse) | — | Autorización por roles (403) y ciclo DELETE: los escribe Rouse en `AutorizacionYCicloDeVidaTest`. Sin ellos, `AccesoDenegado` tiene 3 de 7 líneas sin cubrir (el `handle` del 403) y la rama 403 no está probada por la suite medida aquí. |

Cuando existan los tests de Rouse, la cobertura de `AccesoDenegado` y de `eliminar` (ya ejecutado por
`ApiContratoVerificacionTest`) se volverá a medir; estas cifras no son el valor final.


> **Cifra al cerrar el Ej. 2 (con H2 y H3, commit `46fae3d`):** 74 tests, 190/209 líneas (90,91 %) y 20/30 ramas (66,67 %). La versión de H2 y H3 que queda es la de Rouse, con asistencia de ChatGPT (`46fae3d`); la versión escrita por la IA (`d227ae5`) fue sustituida.
