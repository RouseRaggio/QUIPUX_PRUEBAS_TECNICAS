# Etapa 06 — Frontend y cliente REST (Postman)

## Qué se implementó

Agente `front-postman` (Opus 5.5). Detalle completo en `docs/ai-evidencia/s6.md`.

- Front Vue 3.5.46 vendorizado (`static/vendor/vue/vue.global.prod.js` + `LICENSE`), servido en `/` por la misma app.
  Incluye:
  - login, listado, creación con canciones dinámicas, búsqueda por nombre y borrado con `<dialog>` de confirmación;
  - un panel "Última petición" con método, ruta, código HTTP y `Location`.
- Seguridad del front:
  - credenciales en una variable de módulo, fuera del estado de Vue, sin `localStorage`, `sessionStorage` ni cookies;
  - `X-Requested-With` y `credentials: 'omit'` en cada `fetch`;
  - `encodeURIComponent` para el nombre en la URL;
  - sin `v-html`.
- Accesibilidad:
  - errores de `errores` junto a cada campo, con `aria-invalid` y `aria-describedby`;
  - resumen de errores que recibe el foco y `aria-live`;
  - foco visible, contraste AA y `forced-colors`.
- Colección Postman v2.1 (`playlist-api/postman/playlist-api.postman_collection.json`):
  - 10 requests con 31 aserciones;
  - variables de colección y nombres únicos por ejecución, así que se puede repetir.
- Integrity del tarball de Vue verificado contra el registro de npm (`sha512-0kW5Cgfj…o0Kg==`, coinciden las tres
  fuentes). newman fijado en 6.2.3.

## Pruebas ejecutadas

Verificación independiente del orquestador (desde `playlist-api`, app en perfil `dev`, JVM real):
```powershell
& $jdk -jar target\playlist-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
npx --yes newman@6.2.3 run postman\playlist-api.postman_collection.json --color off
```
Revisión visual: capturas a 375 px y 1280 px de la prueba E2E del agente (Edge headless; 37 comprobaciones, 0 fallos).
Las revisó el orquestador. El navegador integrado no puede abrir un `localhost` arrancado desde la sesión.

## Resultados reales

```
→ 07 Crear con rol USER -> 403
  POST http://localhost:8080/lists [403 Forbidden, 460B, 76ms]
  √  Status 403 Forbidden
  √  Content-Type application/problem+json
→ 08 Listar sin credenciales -> 401
  √  WWW-Authenticate Basic (la petición no lleva X-Requested-With)
→ 09 Borrar (ADMIN) -> 204
  √  Sin cuerpo
→ 10 Borrar de nuevo (ADMIN) -> 404
┌─────────────────────────┬────────────────────┬───────────────────┐
│                         │           executed │            failed │
│              iterations │                  1 │                 0 │
│                requests │                 10 │                 0 │
│            test-scripts │                 10 │                 0 │
│      prerequest-scripts │                  1 │                 0 │
│              assertions │                 31 │                 0 │
└─────────────────────────┴────────────────────┴───────────────────┘
newman exit=0
```
El agente probó además que los tests no pasan en vacío: con `--env-var adminPass=clave-incorrecta`, 16 de las 31
aserciones fallan (exit 1).

Capturas revisadas a 375 y 1280 px:
- el diseño se adapta y no hay scroll horizontal;
- los errores de validación aparecen junto a su campo;
- la búsqueda rechaza `a/b` en el cliente con la misma regla del backend;
- el panel muestra `GET /lists/No%20existe%20nada → 404`.

Las capturas están versionadas en `docs/ai-evidencia/capturas/e2e-375.png` y `e2e-1280.png`. La E2E se repitió en la revisión G3: "37 comprobaciones, 0 fallos". El script `e2e.mjs` no se versiona: vive en la carpeta temporal de la sesión.

## Limitaciones conocidas

- Detalle visual menor: el encabezado fijo queda pegado al borde superior de la primera tarjeta.
- `vue.global.prod.js` compila las plantillas con `new Function`: una CSP estricta exigiría `'unsafe-eval'` o pasar al
  build runtime. No hay CSP configurada.
- La API no expone el rol: el front muestra "crear" y "borrar" también al USER, que recibe 403 con su `detail`.
- Navegación con teclado: la cubrió la E2E del agente (foco del diálogo, Esc). El orquestador no la repitió a mano.

## Requisitos

- R14 → **Verificado** (newman 31/31 por el orquestador).
- R15 → **Verificado** (capturas revisadas y E2E del agente; flujo crear, listar, buscar y borrar).
- D4 → adelantado por S6 pero **no se marca hasta después de G3**, porque es un diferenciador. La evidencia ya existe.

## Rediseño visual posterior a G4 (28-nov-2026, a pedido de Rouse)

Hecho en la rama `mejora-front` por el agente `front-postman` (Opus 5.5) e integrado en `main` con aprobación de Rouse
(merge `47e5260`). Detalle, decisiones y salidas en `docs/ai-evidencia/s6-mejora-visual.md`.

- **Cambios:**
  - tipografía del sistema con escala 12/14/16/20/24;
  - encabezado con la sesión;
  - "Última petición" como barra compacta con el código HTTP en color;
  - dos columnas desde 960 px, a ancho completo (Rouse pidió quitar las franjas vacías de las pantallas anchas);
  - canciones en filas compactas y jerarquía de botones;
  - modo oscuro con tokens de color.
  - Se corrigió también el encabezado pegado a la primera tarjeta (limitación abierta de esta etapa).
- **Sin cambios:** `api.js`, `vendor/`, la seguridad del front (credenciales en memoria, sin `v-html`), el Java y los
  properties.
- **Verificación:**
  - `clean verify` 74/74 (el agente lo ejecutó dos veces y el orquestador una);
  - E2E 37/0 con el mismo script y sin cambiar selectores;
  - newman 31/31;
  - 52 pares de contraste AA en modo claro y oscuro;
  - 56 focos de teclado sin quedar tapados por la cabecera;
  - sin scroll horizontal a 375, 1280, 1440, 1920 y 2560 px.
- **Capturas:** `docs/ai-evidencia/capturas/front-despues-*.png` (antes: `e2e-375.png` y `e2e-1280.png`).
- **Limitaciones:**
  - solo se probó con Edge, sin lector de pantalla real;
  - a 2560 px los campos de una línea quedan muy anchos;
  - la cabecera no muestra el rol, porque la API no lo expone.