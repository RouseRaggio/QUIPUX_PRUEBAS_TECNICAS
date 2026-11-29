# Etapa 10 — Verificación final (G4): en curso

## Clon limpio en Windows siguiendo solo el README (orquestador, 28-nov-2026)

Clon nuevo de `https://github.com/RouseRaggio/QUIPUX_PRUEBAS_TECNICAS.git` (HEAD `5ac0b7c`) en una carpeta vacía,
sin `docs/enunciado/` (correcto: no se versiona).

```
== mvnw.cmd verify exit=0
Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
== .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"   (comando literal del README)
The following 1 profile is active: "dev"
Started PlaylistApiApplication in 4.543 seconds (process running for 4.896)
GET / -> 200
GET /lists lector -> 200
GET /swagger-ui/index.html -> 200
== java -jar ... --spring.profiles.active=dev + newman 6.2.3
/v3/api-docs -> 200 ; /lists sin credenciales -> 401 ; GET /lists admin -> 200
requests 10 / 0 fallos ; assertions 31 / 0 fallos ; newman exit=0
== ejercicio1-refactor-equipo\verificar.ps1
Salida idéntica
exit=0
puerto 8080 escuchando: False
```

Nota del entorno de verificación: los dos primeros intentos de `spring-boot:run` fallaron por el comando del
orquestador. Se usó `mvnw.cmd` sin `.\`, y la sesión define `NoDefaultCurrentDirectoryInExePath=1`. El README
usa `.\mvnw.cmd`, que es correcto.

## Pendiente para cerrar G4

- Rouse: las 14 marcas `[PENDIENTE — Rouse]` de `AI-LOG.md` y `TEORICA.md`.
- Ver en GitHub que los diagramas Mermaid se dibujan (D3).
- Revisión final del agente `revisor`.
- `TRAZABILIDAD.md` final (todas las filas Verificado o No verificado), zip probado y borrador del correo.