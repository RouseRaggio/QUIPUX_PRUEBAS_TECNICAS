# Etapa 05 — Pruebas (Ejercicio 2)

## Qué se implementó

| Paso | Quién | Evidencia |
| --- | --- | --- |
| Tanda generada por IA: POST y GET por nombre, controlador y servicio, 8 tests | Agente `tests-ia` (Sonnet 5.5) | `docs/ai-evidencia/s4.md`, commit `e2ba2ab` (sin edición posterior) |
| Cobertura "antes", solo la tanda | Orquestador | `cobertura-antes.md`: 56,0 % líneas / 23,3 % ramas |
| Análisis de huecos, 10 candidatos | Orquestador (IA), con la revisión G2 como insumo | `huecos.md`, propuesta original |
| **Priorización y decisión** | **Rouse** | `huecos.md`, "Decisión humana": H1 y H4–H8 a S5; H2 y H3 propios; H9 y H10 pospuestos |
| H1, H4–H8 con ruptura controlada, 49 tests en 6 clases | Agente `tests-cobertura` (Sonnet 5.5) | `s5.md`: 17 rupturas, 15 detectadas, 2 que revelaron supuestos falsos (`fallos.md` #16 y #17) |
| H2 y H3, 4 tests en `AutorizacionYCicloDeVidaTest` | **Escritos por el orquestador (IA) a pedido de Rouse** | Este informe (abajo) |
| Cobertura "después" y final | Orquestador | `cobertura-despues.md` y tabla de abajo |

**Autoría de H2 y H3 (transparencia).** Rouse se había reservado H2 y H3 (T5a). Después pidió al orquestador que los
escribiera. El Ej. 2 lo permite ("puedes apoyarte en IA, pero deben quedar en el proyecto y pasar"), así que el AI-LOG
debe decir esto tal cual:
- el código es de la IA;
- el aporte de Rouse es elegir H2 y H3 por su riesgo (autorización por roles y ciclo de vida del recurso), revisarlos
  y explicarlos con sus palabras.

No se presentan como escritos a mano.

## Pruebas ejecutadas

```powershell
.\mvnw.cmd -B -q test "-Dtest=AutorizacionYCicloDeVidaTest"     # verde, y luego cada ruptura
# Ruptura H2: POST /lists pasa de hasRole(ADMIN) a hasAnyRole(USER, ADMIN) en SecurityConfig
# Ruptura H3: se comenta repositorio.delete(lista) en ListaReproduccionService#eliminar
git diff --quiet -- playlist-api/src/main                       # restaurado
.\mvnw.cmd -B clean verify                                      # suite completa + JaCoCo
```

## Resultados reales

Ruptura controlada de los tests H2 y H3 (orquestador):
```
== verde exit=0
== ruptura-H2 exit=1
[ERROR] com.prueba.playlist.web.AutorizacionYCicloDeVidaTest.lectorNoPuedeCrearLista -- Time elapsed: 0.088 s <<< FAILURE!
java.lang.AssertionError: Status expected:<403> but was:<201>
== ruptura-H3 exit=1
[ERROR] com.prueba.playlist.web.AutorizacionYCicloDeVidaTest.borrarDevuelve204YLuegoLaListaYaNoExiste -- Time elapsed: 1.489 s <<< FAILURE!
java.lang.AssertionError: Status expected:<404> but was:<200>
src/main restaurado: True
```

Suite completa (`clean verify`, orquestador):
```
Tests run: 1  -- PlaylistApiApplicationTests
Tests run: 7  -- repository.ListaReproduccionRepositoryTest
Tests run: 3  -- service.ListaReproduccionServiceCarreraTest
Tests run: 4  -- service.ListaReproduccionServiceTest            (tanda IA)
Tests run: 12 -- web.ApiContratoVerificacionTest
Tests run: 4  -- web.AutorizacionYCicloDeVidaTest                (H2, H3)
Tests run: 9  -- web.ContratoJsonTest
Tests run: 4  -- web.ListaReproduccionControllerTest             (tanda IA)
Tests run: 9  -- web.ListasApiIntegrationTest
Tests run: 1  -- web.ManejadorErroresTest
Tests run: 20 -- web.ValidacionListaTest
Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Cobertura JaCoCo final (de `jacoco.csv`):

| Paquete | Líneas | Ramas |
| --- | --- | --- |
| `domain` | 26/27 (96,30 %) | n/a |
| `com.prueba.playlist` | 1/3 (33,33 %) | n/a |
| `dto` | 2/2 (100,00 %) | n/a |
| `security` | 88/104 (84,62 %) | 7/16 (43,75 %) |
| `service` | 43/43 (100,00 %) | 13/14 (92,86 %) |
| `web` | 30/30 (100,00 %) | n/a |
| **Total** | **190/209 (90,91 %)** | **20/30 (66,67 %)** |

Evolución: solo la tanda IA, 56,0 % / 23,3 % → con S5, 89,47 % / 66,67 % → con H2 y H3, **90,91 % / 66,67 %**. "Antes"
excluía `ApiContratoVerificacionTest`; parte de la mejora viene de ahí.

## Limitaciones conocidas

- Sin cubrir: `VariablesObligatorias` y la cadena de la consola H2 (H10, pospuesto con evidencia manual de G2),
  `main()` y unos pocos getters o `toString`.
- La carrera de H5 se prueba con el repositorio simulado, sin concurrencia real.
- El 100 % de `dto` no prueba las validaciones: lo que las prueba son las rupturas de H6.

## Requisitos

R9, R13, R17, R19 → **Verificado**. R18 → Parcial: faltan el análisis y la reflexión del AI-LOG (etapa 8).
