# Huecos de la tanda generada (Ej. 2): candidatos para que Rouse los ordene y apruebe

## Decisión humana de Rouse (28-nov-2026), literal

> **Ejercicio 2 — Decisión humana sobre escenarios faltantes**
> Estado: Aprobación propuesta por Rouse.
> Criterio de priorización: Se priorizaron los escenarios según su impacto potencial sobre la seguridad, integridad de
> los datos, funcionamiento de la API y cumplimiento del contrato REST.
> Decisiones:
> - H1: aprobado para S5.
> - H2: reservado para implementación propia (T5a).
> - H3: reservado para implementación propia (T5a).
> - H4: aprobado para S5.
> - H5: aprobado para S5, separando la prueba de duplicados ordinarios de la carrera concurrente.
> - H6: aprobado para S5.
> - H7: aprobado para S5.
> - H8: aprobado para S5.
> - H9: pospuesto por menor prioridad.
> - H10: pospuesto porque existe verificación manual en G2.
>
> Justificación de autoría propia: Decidí escribir personalmente H2 y H3 porque representan dos riesgos importantes:
> la autorización incorrecta de usuarios y la eliminación inconsistente de recursos. Estas pruebas me permiten
> demostrar que comprendo el control de acceso por roles y el ciclo de vida de los recursos en una API REST.
>
> **[Nota del orquestador, revisión G3: la justificación de arriba quedó SUPERADA el 28-nov. H2 y H3 los escribió la IA a pedido de Rouse; ver "Cambio posterior" más abajo y `docs/informes/etapa-05.md`.]**
>
> Condición de ejecución: S5 no debe implementar ningún escenario hasta recibir la aprobación expresa de Rouse. Las
> pruebas nuevas deberán demostrar que detectan las regresiones mediante pruebas de ruptura controlada.

**Nota del orquestador sobre archivos.** H1 (S5) y H2/H3 (Rouse) tenían la misma clase destino. Para que dos autores no
escriban en el mismo archivo:
- Los tests de Rouse van en una clase propia: `AutorizacionYCicloDeVidaTest`.
- `ListasApiIntegrationTest` queda para S5 (H1 y H8).

H5 se divide en dos partes:
- Duplicado ordinario, de punta a punta → 409.
- Carrera, a nivel de servicio con el repositorio simulado: `DataIntegrityViolationException` con `uk_lista_nombre`
  → `ListaDuplicadaException`; cualquier otra violación → se propaga y termina en 500.

**Cambio posterior (28-nov-2026):** Rouse pidió al orquestador que escribiera H2 y H3 (pregunta literal: "no puedes hacer tu los test?"). Los escribió la IA; Rouse conserva la elección y la revisión. Detalle en `docs/informes/etapa-05.md`.

---

**Resolución (28-nov-2026, tras la revisión G3):** Rouse entregó su propia versión de H2 y H3, que reemplaza la de la IA. Verificación en `etapa-05.md`.

## Propuesta original del orquestador (sin cambios)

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
