# Etapa 09 — Diferenciadores y documentación

## Qué se implementó

- **D1 OpenAPI / Swagger UI** (agente `docs-ci`, Sonnet 5.5):
  - springdoc-openapi 3.1.1 con `OpenApiConfig`;
  - esquema `basicAuth` aplicado a las operaciones de `/lists`, con sus códigos y el ejemplo del JSON del PDF;
  - `/v3/api-docs/**`, `/swagger-ui/**` y `/swagger-ui.html` públicos en la cadena 3. `/lists` sigue protegido.
- **D2 CI:** `.github/workflows/ci.yml`, con:
  - matriz `ubuntu-latest` y `windows-latest`, Temurin 21 y caché de Maven;
  - `mvnw verify`, JaCoCo como artefacto y `verificar.sh` / `verificar.ps1`;
  - `verificar.sh` con bit de ejecución.
- **D3 Diagramas:** `docs/arquitectura.md` (capas, entidad-relación y secuencia de `POST /lists`), más un diagrama de
  capas en el README.
- **README** con instalación para Windows, arquitectura, pruebas y la sección "Autoría IA".

## Pruebas ejecutadas (orquestador)

```powershell
.\mvnw.cmd -B clean verify
& $jdk -jar target\playlist-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
curl.exe -s http://localhost:8080/v3/api-docs        # contenido
curl.exe -s -o NUL -w '%{http_code}' <ruta>          # códigos
```

## Resultados reales

```
clean verify exit=0
Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
api-docs bytes=3714 basicAuth=True lists=True pdf=True
/v3/api-docs             -> 200
/swagger-ui/index.html   -> 200
/swagger-ui.html         -> 302
/lists                   -> 401
/actuator                -> 401
puerto 8080 escuchando: False
```

## Limitaciones conocidas

- **El CI no se ha ejecutado:** no hubo push. El agente parseó el YAML con `js-yaml`. D2 queda **No verificado**
  hasta tener el enlace a una ejecución en verde.
- No se probó "Try it out" de Swagger en un navegador; solo se comprobó que el documento declara `basicAuth`.
- Los diagramas Mermaid no se vieron renderizados (se verá en GitHub después del push).
- El README enlaza `TEORICA.md`, que todavía no existe (lo escribe Rouse).

## Requisitos

- D1 → **Verificado**.
- D3 → Parcial: falta verlo renderizado en GitHub.
- D4 → **Verificado**: evidencia de la etapa 6 (capturas y E2E 37/0).
- D2 → No verificado (sin push).
- R22 → Parcial: falta el clon limpio de G4.

## Push y CI (actualización)

- **Merge con `origin/main`** (`Initial commit` de GitHub) usando `--allow-unrelated-histories`:
  - README con la versión del proyecto;
  - `.gitignore` combinado;
  - sin reescribir el historial.
- **Push** `2a13bd4..4643eea`, sin `--force`.
- **CI**, ejecución [46206477207](https://github.com/RouseRaggio/QUIPUX_PRUEBAS_TECNICAS/actions/runs/46206477207),
  `conclusion=success`:
```
verify (ubuntu-latest)  | [INFO] Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
verify (ubuntu-latest)  | [INFO] BUILD SUCCESS
verify (ubuntu-latest)  | Salida idéntica
verify (windows-latest) | [INFO] Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
verify (windows-latest) | [INFO] BUILD SUCCESS
verify (windows-latest) | Salida idéntica
```
El reporte de JaCoCo se subió como artefacto en los dos jobs. D2 y R16 → **Verificado**.