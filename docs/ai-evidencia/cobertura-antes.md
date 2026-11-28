# Cobertura JaCoCo "antes": solo la tanda generada por IA (Ej. 2)

Medición del orquestador, ejecutando **solo** la tanda de T4, sin `ApiContratoVerificacionTest` ni
`PlaylistApiApplicationTests` (DECISIONES.md §8). Se hizo en una copia aislada del proyecto para no interferir con el
agente del front, que usaba `playlist-api/target` en ese momento. La copia tiene el mismo `pom.xml`, `src/main` y
`src/test` que el commit `e2ba2ab`, sin `static/`, que no afecta a la cobertura de Java.

```powershell
.\mvnw.cmd -B clean verify "-Dtest=ListaReproduccionControllerTest,ListaReproduccionServiceTest"
```
```
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.454 s -- in com.prueba.playlist.service.ListaReproduccionServiceTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.828 s -- in com.prueba.playlist.web.ListaReproduccionControllerTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Por paquete (calculado de `target/site/jacoco/jacoco.csv`)

| Paquete | Líneas cubiertas | Líneas | Ramas cubiertas | Ramas |
| --- | --- | --- | --- | --- |
| `com.prueba.playlist.domain` | 6/27 | 22,2 % | 0/0 | n/a |
| `com.prueba.playlist` | 1/3 | 33,3 % | 0/0 | n/a |
| `com.prueba.playlist.dto` | 2/2 | 100,0 % | 0/0 | n/a |
| `com.prueba.playlist.security` | 73/104 | 70,2 % | 5/16 | 31,3 % |
| `com.prueba.playlist.service` | 15/43 | 34,9 % | 2/14 | 14,3 % |
| `com.prueba.playlist.web` | 20/30 | 66,7 % | 0/0 | n/a |
| **Total** | **117/209** | **56,0 %** | **7/30** | **23,3 %** |

## Por clase (líneas no cubiertas, líneas cubiertas, ramas no cubiertas, ramas cubiertas)

```
domain.ListaReproduccion,6,6,0,0
domain.Cancion,15,0,0,0
PlaylistApiApplication,2,1,0,0
dto.CancionDto,0,1,0,0
dto.ListaReproduccionDto,0,1,0,0
security.UsuariosProperties.Usuario,1,1,0,0
security.RespuestaProblema,7,3,0,0
security.AccesoDenegado,3,4,0,0
security.UsuariosProperties,0,1,0,0
security.EntradaNoAutenticada,5,4,2,0
security.VariablesObligatorias,10,23,9,5
security.SecurityConfig,5,37,0,0
service.ListaReproduccionMapper,10,0,2,0
service.ListaReproduccionService,18,11,10,2
service.ListaNoEncontradaException,0,2,0,0
service.ListaDuplicadaException,0,2,0,0
web.ManejadorErrores,7,12,0,0
web.ListaReproduccionController,3,8,0,0
```

## Cómo leer estos números (observaciones del orquestador)

- **El 70 % de `security` engaña.** Casi todo se cubre porque `@WebMvcTest` + `@Import(SecurityConfig.class)` levanta
  la configuración al arrancar el contexto. No hay ninguna aserción sobre 401 ni 403. `EntradaNoAutenticada` y
  `AccesoDenegado` tienen sus ramas sin cubrir: cargar una clase no es probar su comportamiento.
- **El `dto` al 100 % no significa nada.** Los `record` solo tienen el constructor canónico; las reglas de validación
  (`@Pattern`, `@Size`, `@NotNull` en el elemento) solo se ejecutan en el caso `nombre: null`.
- **`ListaReproduccionMapper` al 0 % y `Cancion` al 0 %.** El test del servicio mockea el mapper y el del controlador
  mockea el servicio: la conversión real de canciones no la ejecuta ningún test de la tanda.
- **`ListaReproduccionService`: 2 de 12 ramas.** Faltan `eliminar`, `listar` y la traducción de la violación de
  `uk_lista_nombre` (la carrera entre dos POST).
- **`ManejadorErrores`: 7 líneas sin cubrir.** Son el 409, el JSON mal formado y el 500 genérico.
- **`ListaReproduccionController`: 3 líneas sin cubrir.** Son `listar` y `eliminar`.

La tanda cumple lo que pide el PDF (POST y GET por nombre). Lo que no cubre es justamente donde está el riesgo:
seguridad real, DELETE, errores no felices y la persistencia de las canciones. Estos números son la base de
`huecos.md`.
