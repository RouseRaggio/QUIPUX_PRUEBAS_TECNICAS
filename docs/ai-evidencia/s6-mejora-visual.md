# S6 · Mejora visual del front (agente front-postman)

Rama `mejora-front`, sin commits (los hace el orquestador). Fecha: 2026-11-28.

## 1. Prompt recibido (literal)

```text
Mejora visual del front (pedido de Rouse: "podemos mejorar el front?"). Repositorio C:\Users\User\Downloads\QUIPUX, rama `mejora-front` (ya creada; NO cambies de rama, NO hagas commits). Windows, PowerShell; JDK real "C:\Program Files\Java\jdk-21\bin\java.exe"; .\mvnw.cmd desde playlist-api; Node 24 y Edge disponibles. La entrega ya está publicada en main: esta mejora no debe romper nada.

Archivos que puedes tocar: playlist-api/src/main/resources/static/index.html, static/assets/app.css y static/assets/app.js (solo lo relacionado con la presentación/plantilla/estado de UI). NO toques static/assets/api.js, static/vendor/**, Java, properties ni seguridad. Documenta en docs/ai-evidencia/s6-mejora-visual.md (prompt literal, decisiones, alternativas descartadas, salidas).

Objetivo: mejorar diseño visual, tipografía y estructura, con aspecto profesional y sobrio (herramienta interna bien hecha, no plantilla genérica):
1. Tipografía: pila de fuentes del sistema (sin fuentes externas, sin CDN), escala tipográfica coherente (p. ej. 12/14/16/20/24), pesos y altura de línea cuidados; números tabulares donde haya conteos/códigos.
2. Estructura: encabezado con el nombre de la app y la sesión (usuario y rol si ya se conoce en el cliente; si no, solo usuario) y botón de cerrar sesión; en escritorio, disposición en dos columnas (crear lista a la izquierda; buscar + listado + detalle a la derecha); en móvil, una columna. El panel "Última petición" debe quedar como una barra de estado compacta (método, ruta, código con color semántico, Location) que no domine la pantalla; corrige que el encabezado fijo quede pegado/solapado con la primera tarjeta.
3. Jerarquía de botones (primario, secundario, peligro), espaciado consistente (escala de 4/8 px), tarjetas con borde sutil, estados vacío y de carga, la lista de canciones dinámicas como filas compactas en rejilla en escritorio, ítems del listado con nombre, descripción y número de canciones legibles.
4. Modo oscuro con prefers-color-scheme, usando variables CSS (tokens) para colores.
5. Accesibilidad: mantener o mejorar todo lo existente (labels, aria-live, aria-invalid/aria-describedby por campo, foco visible, navegación con teclado, diálogo de borrado), contraste WCAG AA en claro y oscuro, prefers-reduced-motion.

Restricciones (no negociables):
- Misma funcionalidad: login, listar, crear con canciones dinámicas, buscar por nombre, ver detalle, borrar con confirmación, errores por campo (incluidas claves como canciones[0].titulo y canciones[0]), detail del problem+json, panel de última petición.
- Seguridad del front intacta: credenciales solo en memoria, sin localStorage/sessionStorage/cookies, sin v-html ni innerHTML con datos, X-Requested-With y credentials:'omit' (están en api.js, no lo toques).
- Sin librerías nuevas, sin imágenes externas, sin CDN.

Verificación obligatoria (pega salidas reales):
a) .\mvnw.cmd -B clean verify → 74 tests en verde (el front va dentro del jar).
b) Arranca el jar con --spring.profiles.active=dev (JVM real). Copia el script E2E existente C:\Users\User\AppData\Local\Temp\claude\afc4cb81fed148a5\053e8e58-edf8-43a5-bf1a-fbe8b2c0d538\scratchpad\s6\e2e.mjs (y api.mjs/app.mjs si los usa) a C:\Users\User\AppData\Local\Temp\claude\afc4cb81fed148a5\3d0e6b80-3001-4e53-87ed-414d53b33eb6\scratchpad\front-mejora\ y ejecútalo desde ahí. Si cambiaste la estructura del HTML, adapta SOLO los selectores, manteniendo las mismas comprobaciones (eran 37: login ok/ko, storage y cookies vacíos, 201 con Location en el panel, 409 y 400 por campo, búsqueda 200/404, XSS como texto, sin scroll horizontal a 375/1280/1440, diálogo con foco/Cancelar/Esc, DELETE 204, USER crea 403, X-Requested-With+Basic sin Cookie en todas las peticiones a /lists, sin peticiones fuera de localhost, consola limpia). Documenta cada selector adaptado. Debe terminar con 0 fallos.
c) Capturas "después" a 375, 1280 y 1440 px en modo claro, y 1280 en modo oscuro (emula prefers-color-scheme: dark), guardadas en docs/ai-evidencia/capturas/front-despues-375.png, -1280.png, -1440.png, -1280-oscuro.png. Las "antes" ya existen (e2e-375.png, e2e-1280.png).
d) npx --yes newman@6.2.3 run playlist-api\postman\playlist-api.postman_collection.json --color off → 31/31.
e) Comprobación de contraste: calcula la relación de contraste de los pares texto/fondo principales (texto normal, texto secundario, botones, badges de estado) en claro y oscuro y lista los valores (≥ 4.5:1 texto normal).
f) Detén la app por el PID que escucha en 8080 y confirma el puerto libre.

Devuelve informe: archivos tocados, decisiones de diseño, comandos, salidas reales (verify, E2E con su resumen, newman, contraste), rutas de las capturas y limitaciones.
```

## 2. Archivos tocados

| Archivo | Cambio |
|---|---|
| `playlist-api/src/main/resources/static/index.html` | Plantilla reestructurada (cabecera, barra de estado, tarjetas, filas de canciones, listado, detalle, estados vacío/carga). Mismos `id`, `ref`, manejadores, ARIA y textos de los botones. |
| `playlist-api/src/main/resources/static/assets/app.css` | Reescrito: tokens de color claro/oscuro, escala tipográfica y de espaciado, componentes. |
| `playlist-api/src/main/resources/static/assets/app.js` | Solo presentación/estado de UI: `claseEstado()` (color del código HTTP), `cuentaCanciones()` (singular/plural) y `busqueda.enviando` (botón "Buscando…"). Ninguna llamada, validación ni gestión de credenciales cambia. |
| `docs/ai-evidencia/capturas/front-despues-{375,1280,1440,1280-oscuro}.png` | Capturas nuevas. |
| `docs/ai-evidencia/s6-mejora-visual.md` | Este documento. |

No se tocó `api.js`, `vendor/**`, Java, properties ni seguridad (`git status` solo muestra los tres archivos del front y los nuevos de `docs/`).

## 3. Decisiones de diseño

**Tipografía.** Pila del sistema (`system-ui, -apple-system, "Segoe UI", Roboto, …`) y monoespaciada del sistema
(`ui-monospace, "Cascadia Mono", …`) para método, ruta y Location. Escala con tokens `--t-12/14/16/20/24`: 24 el
título de login; 20 el nombre de la lista en el detalle y el título del diálogo; 16 cuerpo, campos (evita el zoom de
iOS), títulos de tarjeta y nombre de lista; 14 etiquetas, botones, barra de estado y textos secundarios; 12 pistas
("obligatorio, máx. 100"), contadores, badges y etiquetas de los campos de canción. Pesos 400/600/650/700; altura de
línea 1.5 en texto y 1.3 en títulos. `font-variant-numeric: tabular-nums` en contadores, código HTTP, número de canción,
año y conteo de canciones.

**Estructura.**
- Cabecera clara con borde inferior (no un bloque de color): marca hecha con CSS (sin imágenes), nombre de la app,
  "Sesión **usuario**" y "Cerrar sesión". Solo usuario: el rol no se conoce en el cliente (la API no lo expone; ver
  `s6.md` §9).
- Cabecera `position: sticky` a partir de 768 px; en móvil es estática para no comerse altura. Con
  `scroll-padding-top` el foco y los anclajes no quedan debajo (verificado, §5.6).
- **Corrección del solapamiento:** la causa era CSS: `.contenedor { padding: 0 1rem }` (clase) anulaba
  `main { padding-top: 1rem }` (elemento) y la primera tarjeta quedaba pegada a la cabecera. Ahora `main` usa la clase
  `.principal` con `padding-top` de 16/24 px y el contenedor solo fija `padding-inline`.
- "Última petición" pasa de tarjeta con cuatro columnas a una barra de una línea (≈40 px en escritorio): etiqueta
  pequeña en versalitas, badge del método, ruta en monoespaciada, badge del código con color semántico (2xx verde, 4xx
  ámbar, 5xx o sin respuesta rojo; el texto "404 Not Found" acompaña siempre al color) y "Location". Los `dt` de
  método, ruta y código siguen en el DOM como texto para lectores (`.solo-lectores`); la región sigue siendo
  `aria-live="polite"`.
- Dos columnas desde 960 px (5fr / 7fr): crear a la izquierda; buscar, detalle y listado a la derecha. Una columna
  por debajo.

**Componentes.**
- Botones: primario (relleno de acento: "Crear lista", "Entrar"), secundario (superficie con borde: "Buscar", "Ver",
  "Actualizar", "Cancelar", "Añadir canción"), fantasma ("Quitar", "Cerrar detalle") y peligro (relleno rojo en el
  diálogo; contorno rojo en cada fila del listado, para que una lista larga no sea un muro de botones rojos). Alto 40
  px (32 px compactos), 44 px con puntero táctil (`pointer: coarse`).
- Espaciado con tokens de 4 px (`--e-1` … `--e-8`); tarjetas con borde de 1 px, radio 8 px y sombra mínima (ninguna en
  oscuro).
- Canciones dinámicas: cada canción es una fila compacta en rejilla con *container queries* sobre el `fieldset`:
  Título | Artista / Álbum | Año | Género (dos filas) en la columna de escritorio; una sola fila si el formulario mide
  ≥ 52 rem; tres filas (Título / Artista | Álbum / Año | Género) en móvil. El `legend` "Canción N" se mantiene para
  lectores; visualmente se ve "Canción N" + "Quitar".
- Listado: filas con nombre (16/600), descripción (14, secundario) y badge "N canciones" con plural correcto (antes
  "1 canción(es)"), acciones a la derecha; apilado en anchos pequeños (*container query* sobre la tarjeta).
- Detalle: tarjeta con filete de acento, sobretítulo "Detalle de la lista", canciones numeradas en filas con
  título — artista y una línea de metadatos (álbum · año · género).
- Estados vacíos (caja con borde discontinuo: "No hay listas." + pista) y de carga ("Cargando listas…",
  `aria-busy` en la tarjeta del listado, girador CSS en los botones "Entrando…", "Creando…", "Actualizando…";
  "Buscando…" en la búsqueda).

**Color y modo oscuro.** Todos los colores son variables CSS en `:root`, redefinidas en
`@media (prefers-color-scheme: dark)`; `color-scheme` y `<meta name="color-scheme" content="light dark">` hacen que
los controles nativos y la barra de desplazamiento sigan el modo. En oscuro, el primario y el peligro son colores
claros con texto oscuro (azul `#78b4ff` / `#0b1626`, rojo `#ff8f87` / `#2a0906`) porque un azul o rojo saturado con
texto blanco no llega a 4.5:1 sobre fondos oscuros.

**Accesibilidad mantenida o mejorada.** Se conservan todas las etiquetas, `aria-live`, `role="alert"`,
`aria-invalid`/`aria-describedby` por campo, el resumen de errores enfocable, el diálogo nativo con foco en Cancelar,
el enlace "Saltar al contenido" y los textos ocultos "la lista X" en Ver/Eliminar. Mejoras: anillo de foco de 3 px
con ≥ 6:1 en ambos modos; borde de los controles ≥ 3:1 (WCAG 1.4.11); el "+" de "Añadir canción" es
`content: "+" / ""` (decorativo, fuera del nombre accesible); "Quitar" visible con nombre accesible "Quitar canción N"
(cumple 2.5.3, la etiqueta visible está al principio); `inputmode="numeric"` en Año; los contadores conservan los
paréntesis para lectores ("Listas (3)"); `prefers-reduced-motion` anula transiciones y oculta el girador;
`forced-colors` mantiene bordes en badges.

## 4. Alternativas descartadas

- **Cabecera de color (azul) como antes:** se ve más "plantilla"; una cabecera de superficie con borde es más sobria
  y deja el acento solo para la acción primaria.
- **Barra de estado fija abajo (tipo IDE) o dentro de la cabecera fija:** con rutas o Location largas (nombres de
  hasta 100 caracteres codificados) crecería en varias líneas y taparía contenido o foco, sobre todo en móvil. Queda en
  el flujo, arriba del contenido.
- **Truncar ruta/Location con puntos suspensivos y `title`:** oculta información que es justo lo que la evaluación
  quiere ver y el `title` no es accesible con teclado; se parte la línea (`overflow-wrap: anywhere`).
- **Ocultar el anuncio vacío con `display: none`:** algunos lectores no anuncian una región viva que pasa de oculta a
  visible; se deja en el árbol con margen, relleno y borde a cero.
- **Cinco campos de canción en una fila en la columna de escritorio (~450 px):** campos de ~70 px, ilegibles. Se usan
  dos filas y una sola fila solo cuando hay ancho (≥ 52 rem).
- **Mostrar el rol:** la API no lo devuelve; deducirlo del nombre de usuario sería inventarlo.
- **Iconos SVG o fuentes de iconos:** no aportan a una herramienta interna y añaden peso; la marca es CSS puro.
- **Media queries para filas de canciones y del listado:** dependen del viewport y no del ancho real de la columna;
  las *container queries* (soportadas por Edge/Chrome/Firefox/Safari actuales) se adaptan a la columna. Sin soporte,
  el resultado es una columna simple (degradación aceptable).

## 5. Verificación (salidas reales)

### 5.1 `.\mvnw.cmd -B clean verify` (desde `playlist-api`)

Extracto filtrado (`Tests run|BUILD|Total time`; las líneas ERROR/WARN del log son de pruebas negativas esperadas):

```text
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.PlaylistApiApplicationTests
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.repository.ListaReproduccionRepositoryTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.service.ListaReproduccionServiceCarreraTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.service.ListaReproduccionServiceTest
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ApiContratoVerificacionTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.AutorizacionYCicloDeVidaTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ContratoJsonTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ListaReproduccionControllerTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ListasApiIntegrationTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ManejadorErroresTest
[INFO] Tests run: 20, Failures: 0, Errors: 0, Skipped: 0 -- in com.prueba.playlist.web.ValidacionListaTest
[INFO] Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: C:\Users\User\Downloads\QUIPUX\playlist-api\target\playlist-api-0.0.1-SNAPSHOT.jar
[INFO] BUILD SUCCESS
[INFO] Total time:  20.169 s
```

### 5.2 App en dev con el jar recién construido

`java.exe -jar target\playlist-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev` (JVM real
`C:\Program Files\Java\jdk-21\bin\java.exe`, PID 22772). Comprobación de que sirve el front nuevo:
`app.css servido: 200, contiene tokens oscuros: True`.

(Durante la iteración visual, antes del `verify`, se usó el jar con
`--spring.web.resources.static-locations=file:…/static/` para no reconstruir en cada cambio de CSS; esa instancia se
detuvo antes del `verify` y no interviene en ninguna de las salidas de esta sección.)

### 5.3 E2E (`node e2e.mjs <msedge.exe> <salida> admin <clave> lector <clave>`)

Copiado a `…\scratchpad\front-mejora\e2e.mjs`; **no hizo falta adaptar ningún selector**: la plantilla nueva conserva
los `id`, las clases que usa el script (`.ultima`, `.cabecera__sesion`, `.lista`, `.lista__nombre`, `.boton--peligro`,
`.resumen-errores`, `.detalle__canciones strong`, `form.busqueda`) y el texto inicial de los botones. SHA-256 idéntico
al original (`e30c0729…b9f1af` en ambas rutas). `api.mjs`/`app.mjs` no los importa el script, así que no se copiaron.
Las capturas que genera el script fueron a `scratchpad\front-mejora\e2e-out\` (no se pisaron las "antes").

```text
OK    Vue montado: formulario de login visible
OK    Login incorrecto muestra mensaje -> Usuario o contraseña incorrectos.
OK    Panel última petición: GET 401 -> Última peticiónMétodoGETRuta/listsCódigo HTTP401 UnauthorizedLocation—
OK    Login ADMIN correcto -> SesiónadminCerrar sesión
OK    Foco en el título de listas tras login
OK    Sin localStorage/sessionStorage
OK    document.cookie vacío -> ""
OK    Añadir canción enfoca su título
OK    POST 201 en el panel
OK    Panel sigue en POST 201 con Location codificada -> Última peticiónMétodoPOSTRuta/listsCódigo HTTP201 CreatedLocationhttp://localhost:8080/lists/Lista%20E2E%201795924298892
OK    La lista aparece en el listado
OK    409: mensaje junto al campo nombre -> Ya existe una lista con el nombre 'Lista E2E 1795924298892'
OK    400: error junto a nombre -> no debe estar vacío
OK    400: error junto a canciones[0].anno -> no debe superar 10 caracteres
OK    400: aria-invalid y aria-describedby en el campo
OK    400: resumen con el detail y foco en él -> La petición tiene campos inválidosCanción 1 · Año: no debe superar 10 caracteresNombre: no debe estar vacío
OK    Búsqueda 200 muestra el detalle
OK    Datos mostrados como texto (sin HTML ni plantilla) -> 1Canción <b>uno</b> {{ 7*7 }} — Artista
OK    Búsqueda 404 muestra el detail -> No existe la lista 'No existe nada'
OK    Nombre no transportable: aviso sin petición
OK    1280 px sin scroll horizontal -> 1280 <= 1280
OK    375 px sin scroll horizontal -> 375 <= 375
OK    1440 px sin scroll horizontal
OK    Diálogo modal abierto
OK    Foco en Cancelar dentro del diálogo
OK    Cancelar cierra y devuelve el foco al botón Eliminar
OK    Esc cierra el diálogo y devuelve el foco
OK    Reabrir tras cancelar conserva el nombre en el diálogo -> Se eliminará Lista E2E 1795924298892 con todas sus canciones. No se puede deshacer.
OK    DELETE 204 en el panel -> Última peticiónMétodoDELETERuta/lists/Lista%20E2E%201795924298892Código HTTP204 No ContentLocation—
OK    La lista desaparece del listado
OK    Cerrar sesión vuelve al login
OK    USER crea -> 403 con detail visible -> No tiene permisos para esta operación
OK    Todas las peticiones a /lists (10) llevan X-Requested-With
OK    Todas llevan Authorization: Basic
OK    Ninguna lleva Cookie
OK    Peticiones solo a localhost (sin CDN) -> http://localhost:8080
OK    Sin errores ni avisos en la consola

Resumen E2E: 37 comprobaciones, 0 fallos
exit 0
```

### 5.4 Capturas

Script propio `scratchpad\front-mejora\capturas.mjs` (Edge headless por CDP, sin dependencias): crea por la API tres
listas de ejemplo, en la UI abre el detalle de una, crea otra (la barra queda en `POST 201` con su Location) y deja
dos canciones a medio rellenar en el formulario; captura y, al final, borra las cuatro listas (`DELETE … 204` ×4).
Consola del navegador: limpia. El modo oscuro se emula con `Emulation.setEmulatedMedia`
(`prefers-color-scheme: dark`).

- `docs/ai-evidencia/capturas/front-despues-375.png`
- `docs/ai-evidencia/capturas/front-despues-1280.png`
- `docs/ai-evidencia/capturas/front-despues-1440.png`
- `docs/ai-evidencia/capturas/front-despues-1280-oscuro.png`

Comparar con `e2e-375.png` y `e2e-1280.png` (antes).

### 5.5 Newman (`npx --yes newman@6.2.3 run playlist-api\postman\playlist-api.postman_collection.json --color off`)

```text
┌─────────────────────────┬──────────────────┬──────────────────┐
│                         │         executed │           failed │
├─────────────────────────┼──────────────────┼──────────────────┤
│              iterations │                1 │                0 │
├─────────────────────────┼──────────────────┼──────────────────┤
│                requests │               10 │                0 │
├─────────────────────────┼──────────────────┼──────────────────┤
│            test-scripts │               10 │                0 │
├─────────────────────────┼──────────────────┼──────────────────┤
│      prerequest-scripts │                1 │                0 │
├─────────────────────────┼──────────────────┼──────────────────┤
│              assertions │               31 │                0 │
├─────────────────────────┴──────────────────┴──────────────────┤
│ total run duration: 1295ms                                    │
├───────────────────────────────────────────────────────────────┤
│ total data received: 1.64kB (approx)                          │
├───────────────────────────────────────────────────────────────┤
│ average response time: 52ms [min: 3ms, max: 69ms, s.d.: 17ms] │
└───────────────────────────────────────────────────────────────┘
exit 0
```

### 5.6 Teclado y cabecera fija (comprobación adicional)

`scratchpad\front-mejora\teclado.mjs`: viewport 1280×500, sesión iniciada y una canción añadida; 30 Tab y 30 Shift+Tab
comprobando que el elemento con foco nunca queda bajo la cabecera fija; luego emula `prefers-reduced-motion`.

```text
cabecera position=sticky; 56 focos comprobados (Tab y Shift+Tab), 0 tapados por la cabecera
recorrido: f-c0-artista > f-c0-album > f-c0-anno > f-c0-genero > boton-agregar-cancion > Crear lista > b-nombre > Buscar > Actualizar > Saltar al contenido > Cerrar sesión > f-nombre > f-descripcion > Quitar canción 1 > f-c0-titulo > …
prefers-reduced-motion: transición de .boton = 1e-05s
exit 0
```

La primera ejecución dio falsos positivos por dos fallos del propio script (no del front): pulsaba "Entrar" antes de
que Vue montara (la plantilla sin compilar ya contiene `#l-usuario`; se añadió la espera de `[v-cloak]` como en
`e2e.mjs`) y contaba como tapado el enlace "Saltar al contenido", que está por encima de la cabecera (`z-index` 20
frente a 10).

### 5.7 Contraste (WCAG 2.x)

`node contraste.mjs app.css`: lee los tokens hexadecimales directamente de `app.css` (bloque `:root` y bloque
`prefers-color-scheme: dark`), así que los valores corresponden al CSS entregado.

```text
CLARO
OK    14.99:1 (min 4.5)  Texto normal / fondo de página  [#1c2026 / #f4f5f7]
OK    16.36:1 (min 4.5)  Texto normal / tarjeta  [#1c2026 / #ffffff]
OK     6.78:1 (min 4.5)  Texto secundario / tarjeta  [#535c68 / #ffffff]
OK     6.21:1 (min 4.5)  Texto secundario / fondo de página  [#535c68 / #f4f5f7]
OK     6.37:1 (min 4.5)  Texto secundario / superficie hundida (canciones, vacío)  [#535c68 / #f6f8fa]
OK     5.77:1 (min 4.5)  Texto secundario / contador neutro  [#535c68 / #eaedf1]
OK    13.93:1 (min 4.5)  Texto normal / contador y método (neutro)  [#1c2026 / #eaedf1]
OK     6.67:1 (min 4.5)  Botón primario: texto / fondo  [#ffffff / #0b5cad]
OK     8.60:1 (min 4.5)  Botón primario hover: texto / fondo  [#ffffff / #094c8f]
OK    16.36:1 (min 4.5)  Botón secundario: texto / fondo  [#1c2026 / #ffffff]
OK    13.93:1 (min 4.5)  Botón secundario hover: texto / fondo  [#1c2026 / #eaedf1]
OK     6.54:1 (min 4.5)  Botón peligro: texto / fondo  [#ffffff / #b3261e]
OK     8.91:1 (min 4.5)  Botón peligro hover: texto / fondo  [#ffffff / #8f1d17]
OK     7.19:1 (min 4.5)  Botón peligro contorno: texto / tarjeta  [#a8231c / #ffffff]
OK     6.29:1 (min 4.5)  Botón peligro contorno hover: texto / fondo suave  [#a8231c / #fdeceb]
OK     6.67:1 (min 4.5)  Enlace / acento como texto sobre tarjeta  [#0b5cad / #ffffff]
OK     5.78:1 (min 4.5)  Badge 2xx: texto / fondo  [#176b2c / #e3f4e7]
OK     7.02:1 (min 4.5)  Badge 4xx: texto / fondo  [#7a4500 / #fff1d6]
OK     6.29:1 (min 4.5)  Badge 5xx/red: texto / fondo  [#a8231c / #fdeceb]
OK     7.19:1 (min 4.5)  Error de campo / tarjeta  [#a8231c / #ffffff]
OK     6.29:1 (min 4.5)  Resumen de errores: texto / fondo  [#a8231c / #fdeceb]
OK     5.78:1 (min 4.5)  Anuncio de éxito: texto / fondo  [#176b2c / #e3f4e7]
OK     3.79:1 (min 3)  Borde de control / tarjeta (no texto, 1.4.11)  [#7b8490 / #ffffff]
OK     3.56:1 (min 3)  Borde de control / superficie hundida (1.4.11)  [#7b8490 / #f6f8fa]
OK     6.11:1 (min 3)  Anillo de foco / fondo de página (2.4.13)  [#0b5cad / #f4f5f7]
OK     6.67:1 (min 3)  Anillo de foco / tarjeta  [#0b5cad / #ffffff]

OSCURO
OK    15.40:1 (min 4.5)  Texto normal / fondo de página  [#e5e9ee / #0f1216]
OK    14.17:1 (min 4.5)  Texto normal / tarjeta  [#e5e9ee / #171b21]
OK     7.60:1 (min 4.5)  Texto secundario / tarjeta  [#a3adb9 / #171b21]
OK     8.26:1 (min 4.5)  Texto secundario / fondo de página  [#a3adb9 / #0f1216]
OK     7.97:1 (min 4.5)  Texto secundario / superficie hundida (canciones, vacío)  [#a3adb9 / #13161b]
OK     6.19:1 (min 4.5)  Texto secundario / contador neutro  [#a3adb9 / #262c34]
OK    11.54:1 (min 4.5)  Texto normal / contador y método (neutro)  [#e5e9ee / #262c34]
OK     8.45:1 (min 4.5)  Botón primario: texto / fondo  [#0b1626 / #78b4ff]
OK    10.49:1 (min 4.5)  Botón primario hover: texto / fondo  [#0b1626 / #9dc8ff]
OK    14.17:1 (min 4.5)  Botón secundario: texto / fondo  [#e5e9ee / #171b21]
OK    11.54:1 (min 4.5)  Botón secundario hover: texto / fondo  [#e5e9ee / #262c34]
OK     8.36:1 (min 4.5)  Botón peligro: texto / fondo  [#2a0906 / #ff8f87]
OK    10.56:1 (min 4.5)  Botón peligro hover: texto / fondo  [#2a0906 / #ffb0aa]
OK     8.47:1 (min 4.5)  Botón peligro contorno: texto / tarjeta  [#ff9a92 / #171b21]
OK     7.84:1 (min 4.5)  Botón peligro contorno hover: texto / fondo suave  [#ff9a92 / #3a1714]
OK     9.06:1 (min 4.5)  Enlace / acento como texto sobre tarjeta  [#8cbfff / #171b21]
OK     8.30:1 (min 4.5)  Badge 2xx: texto / fondo  [#7ad98f / #12301b]
OK     9.03:1 (min 4.5)  Badge 4xx: texto / fondo  [#f2c46b / #342608]
OK     7.84:1 (min 4.5)  Badge 5xx/red: texto / fondo  [#ff9a92 / #3a1714]
OK     8.47:1 (min 4.5)  Error de campo / tarjeta  [#ff9a92 / #171b21]
OK     7.84:1 (min 4.5)  Resumen de errores: texto / fondo  [#ff9a92 / #3a1714]
OK     8.30:1 (min 4.5)  Anuncio de éxito: texto / fondo  [#7ad98f / #12301b]
OK     4.14:1 (min 3)  Borde de control / tarjeta (no texto, 1.4.11)  [#737d8a / #171b21]
OK     4.34:1 (min 3)  Borde de control / superficie hundida (1.4.11)  [#737d8a / #13161b]
OK     9.85:1 (min 3)  Anillo de foco / fondo de página (2.4.13)  [#8cbfff / #0f1216]
OK     9.06:1 (min 3)  Anillo de foco / tarjeta  [#8cbfff / #171b21]

52 pares, 0 por debajo del mínimo
```

### 5.8 Parada

```text
PID en 8080: 22772 (C:\Program Files\Java\jdk-21\bin\java.exe)
Puerto 8080 libre
```

Otras comprobaciones: `node --check assets/app.js` OK; sin U+2028 literal en `app.js` (lección de `s6.md` §8.1);
`grep` de `localStorage|sessionStorage|document.cookie|v-html|innerHTML|https?://` en `index.html`, `app.js` y
`app.css`: solo el comentario de `app.js` que dice "Sin v-html ni innerHTML".

## 6. Limitaciones

- El contraste se calculó para colores sólidos de los tokens; los botones deshabilitados (`opacity: 0.6`) quedan por
  debajo de 4.5:1, algo que WCAG exime para controles inactivos.
- Las *container queries* necesitan un navegador actual; sin soporte, canciones y listado se ven en una columna
  (funcional, menos compacto).
- No se probó con un lector de pantalla real ni en Safari/Firefox; las comprobaciones automáticas son con Edge
  headless. La revisión visual y de teclado humana sigue siendo del orquestador/Rouse.
- El rol no se muestra en la cabecera porque la API no lo expone (sin cambio de contrato).
- `capturas.mjs`, `teclado.mjs` y `contraste.mjs` viven en el scratchpad, fuera del repositorio, como `e2e.mjs`.

## 7. Ajuste de ancho

Pedido de Rouse, transmitido por el orquestador: en una pantalla de ~2000 px el contenido quedaba limitado a 1280 px
con grandes franjas vacías a los lados ("quita estos espacios"). Solo se tocó `app.css`.

### 7.1 Cambio en `app.css` (respecto a la versión de las secciones anteriores)

```diff
-.contenedor {
-  width: 100%;
-  max-width: 80rem;            /* 1280 px */
-  margin-inline: auto;
-  padding-inline: var(--e-4);
-}
+/* Ocupa todo el ancho de la ventana (sin tope): en pantallas grandes no quedan franjas vacías a los lados.
+   Las líneas de texto largas se limitan dentro de cada tarjeta (ver .lista__descripcion y .detalle__descripcion). */
+.contenedor {
+  width: 100%;
+  max-width: none;
+  margin-inline: auto;
+  padding-inline: var(--e-4);
+}
 @media (min-width: 768px) {
   .contenedor { padding-inline: var(--e-6); }
 }
+@media (min-width: 1440px) {
+  .contenedor { padding-inline: var(--e-8); }
+}
 …
-.detalle__descripcion { font-size: var(--t-14); }
+.detalle__descripcion { max-width: 75ch; font-size: var(--t-14); }
 …
-.lista__descripcion { margin-top: var(--e-1); font-size: var(--t-14); color: var(--texto-secundario); }
+.lista__descripcion { max-width: 75ch; margin-top: var(--e-1); font-size: var(--t-14); color: var(--texto-secundario); }
```

- La cabecera, la barra de última petición, los avisos y la rejilla usan `.contenedor`, así que todos ocupan el ancho
  completo. El margen lateral es de 16 px (móvil), 24 px (≥ 768 px) y 32 px (≥ 1440 px).
- La rejilla sigue en 5fr/7fr. A 2560 px el formulario mide más de 52 rem y cada canción pasa a una sola fila (la
  *container query* que ya existía); a 1920 px quedan dos filas por canción. Las filas del listado mantienen nombre a
  la izquierda y conteo + acciones a la derecha.
- Para que el texto no forme líneas larguísimas, las descripciones (listado y detalle) tienen un tope de 75 caracteres
  dentro de su tarjeta. La página no tiene tope.
- La tarjeta de login no cambia: sigue en `max-width: 26rem` y centrada (`margin-inline: auto`).

Alternativa descartada: subir el tope a 1600–1920 px. Seguiría dejando franjas en pantallas más anchas, y Rouse pidió
quitarlas.

### 7.2 Verificación (salidas reales)

`.\mvnw.cmd -B clean verify`:

```text
[INFO] Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: C:\Users\User\Downloads\QUIPUX\playlist-api\target\playlist-api-0.0.1-SNAPSHOT.jar
[INFO] BUILD SUCCESS
[INFO] Total time:  20.036 s
```

Jar en dev con la JVM real (PID 8496): `app.css 200: 200; max-width none: True`.

E2E (`e2e.mjs` sin cambios): las 37 comprobaciones dieron `OK` (las mismas de §5.3; incluyen 375/1280/1440 sin
scroll horizontal):

```text
Resumen E2E: 37 comprobaciones, 0 fallos
exit 0
```

Capturas (`capturas.mjs`, datos de ejemplo creados y luego borrados) con comprobación de scroll horizontal:

```text
POST Clásicos del rock 201
POST Concentración 201
POST Pendientes de revisar 201
scroll horizontal 375px: 375 <= 375 -> OK
scroll horizontal 1280px: 1280 <= 1280 -> OK
scroll horizontal 1440px: 1440 <= 1440 -> OK
scroll horizontal 1920px: 1920 <= 1920 -> OK
scroll horizontal 2560px: 2560 <= 2560 -> OK
consola: (limpia)
DELETE Clásicos del rock 204
DELETE Concentración 204
DELETE Pendientes de revisar 204
DELETE Viaje por carretera 204
```

Capturas nuevas o regeneradas:

- `docs/ai-evidencia/capturas/front-despues-1920.png` (1920×1080)
- `docs/ai-evidencia/capturas/front-despues-2560.png` (2560×1440)
- `docs/ai-evidencia/capturas/front-despues-1920-oscuro.png`
- `docs/ai-evidencia/capturas/front-despues-1280.png` y `front-despues-1440.png`, regeneradas. La de 1280 sale igual
  que antes, byte a byte: con 1280 px de ventana el tope de 1280 px nunca actuaba. La de 1440 sí cambia: antes había
  80 px de franja a cada lado y ahora solo los 32 px de margen. `front-despues-375.png` y
  `front-despues-1280-oscuro.png` no se regeneraron porque el cambio no les afecta.

Parada:

```text
PID en 8080: 8496 (C:\Program Files\Java\jdk-21\bin\java.exe)
Puerto 8080 libre
```
