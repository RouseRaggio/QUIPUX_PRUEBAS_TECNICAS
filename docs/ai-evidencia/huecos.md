# Huecos de la tanda generada (Ej. 2): candidatos para que Rouse los ordene y apruebe

> **Estado: BORRADOR del orquestador (IA).** El Ej. 2 evalúa este análisis, así que el orden por riesgo, qué se
> implementa y **cuáles 2 escribe Rouse** (T5a) los decide Rouse. Mientras no haya aprobación, S5 no implementa nada.
> Fuentes: `cobertura-antes.md` (JaCoCo real, solo la tanda), revisión G2 (`docs/informes/etapa-04.md`) y la lectura
> de la tanda (`s4.md`).

| ID | Escenario faltante | Evidencia del hueco | Riesgo si se rompe sin que un test lo note | Propuesta de riesgo (IA) | Clase destino |
| --- | --- | --- | --- | --- | --- |
| H1 | Sin credenciales → 401 `problem+json` con `WWW-Authenticate`; con `X-Requested-With` → sin `WWW-Authenticate` | `EntradaNoAutenticada` 2/2 ramas sin cubrir; G2: 401 solo probado con curl | Endpoints abiertos o el front con la ventana nativa del navegador | Alto | `ListasApiIntegrationTest` |
| H2 | USER intenta POST/DELETE → 403; USER lee → 200 | `AccesoDenegado` sin cubrir; G2: autorización solo con curl | Un lector puede crear o borrar: rompe R9 | Alto | `ListasApiIntegrationTest` |
| H3 | Ciclo DELETE: 204 sin cuerpo → GET 404 → DELETE 404 | `eliminar` sin cubrir en controlador y servicio | Borrado que no borra, o 500 en lugar de 404 | Alto | `ListasApiIntegrationTest` |
| H4 | Persistencia real: cascada de canciones, orden conservado (`@OrderColumn`), `orphanRemoval`, `UNIQUE` del nombre | `Cancion` 0 %, mapper 0 %; nada toca la base de datos | Canciones perdidas o desordenadas, duplicados | Alto | `ListaReproduccionRepositoryTest` (`@DataJpaTest`) |
| H5 | Duplicado de punta a punta → 409 `problem+json`, incluida la carrera (violación de `uk_lista_nombre` → 409 y otra violación → 500) | 10/12 ramas del servicio sin cubrir; la carrera no la cubre nadie | Duplicados silenciosos o 500 ante dos POST simultáneos | Medio | `ListaReproduccionServiceTest2` o `ListasApiIntegrationTest` |
| H6 | Validaciones del nombre: `""`, `"  "`, `/ \ % ;`, control, `.`, `..`, > 100; canción `null` | El `@Pattern` solo se ejecuta con `nombre: null` | Listas creadas que luego no se pueden consultar ni borrar (ADR-05) | Medio | `ValidacionListaTest` (parametrizado) |
| H7 | Contrato JSON: todos los campos, orden del PDF, JSON literal del PDF → 201, `Location` con `ñ ? # +` | La tanda solo comprueba `$.nombre` | Romper el contrato del PDF sin que nada lo detecte | Medio | `ContratoJsonTest` |
| H8 | Errores en `problem+json`: 400 con `errores.nombre`, JSON mal formado → 400, 415 con `problem+json`, 500 genérico sin detalles | `ManejadorErrores` 7 líneas sin cubrir; el 400 de la tanda solo mira el status | Filtración de detalles internos o formato inconsistente | Medio | `ListasApiIntegrationTest` |
| H9 | `GET /lists` (listar, orden por nombre, `[]` vacío) | `listar` sin cubrir | Bajo impacto: endpoint de solo lectura | Bajo | `ListasApiIntegrationTest` |
| H10 | La app no arranca sin variables / con placeholder; consola H2 cerrada fuera de dev | Solo evidencia manual (G2) | Regresión de configuración segura | Bajo | Test con `ApplicationContextRunner` |

**Para decidir (Rouse):**
1. Ordenar por riesgo (puedes cambiar las columnas "riesgo" y "destino").
2. Marcar cuáles implementa S5 y cuáles se descartan, con su motivo.
3. Elegir **al menos 2 que escribes tú** (T5a). Pueden apoyarse en IA, documentándolo en el AI-LOG.
