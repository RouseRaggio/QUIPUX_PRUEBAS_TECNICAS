# Etapa 07 — Refactor POO (Ejercicio 1)

## Qué se implementó

Flujo en dos fases con el agente `refactor-poo` (Sonnet 5.5):

1. **Propuestas.** 9 alternativas (A1–A9) con esqueleto de código, pros y contras, más una recomendación de la IA
   (A2 + A3 + A4 + A9 sobre A1). Están en `docs/ai-evidencia/s1.md` §1–§6.
2. **Elección de Rouse** (`s1.md` §7, literal):
   - Aceptadas: A2 `record Jugador`, A3 `enum Posicion`, A4 `ReporteEquipo` separado, sobre la base de A1.
   - Rechazadas: A5 Strategy, A6 herencia por posición, A7 Builder, A8 Lombok y A9 (inmutabilidad + validación), que
     la IA sí recomendaba.
   - `estadio`: eliminado (código muerto en el original; no afecta la salida).
3. **Implementación** de lo aceptado en `ejercicio1-refactor-equipo/src/equipo/` y los scripts
   `verificar.ps1` / `verificar.sh`.

Diseño resultante: `Main` arma los datos e imprime; `ReporteEquipo` produce las líneas (no conoce la consola);
`Equipo` agrupa nombre, títulos, titulares y suplentes y calcula `totalJugadores()`; `Jugador` es un `record`;
`Posicion` es un `enum` cuya `etiqueta()` conserva el texto exacto del original ("Delantero", no "DELANTERO").

## Archivos creados o modificados

```
ejercicio1-refactor-equipo/src/equipo/{Equipo,Jugador,Posicion,ReporteEquipo,Main}.java
ejercicio1-refactor-equipo/verificar.ps1   (Windows PowerShell 5.1; compara bytes)
ejercicio1-refactor-equipo/verificar.sh    (Git Bash / Linux; cmp + diff)
docs/ai-evidencia/s1.md
```
`original/Equipo.java` sin cambios (`git diff --stat -- original` vacío).

## Pruebas ejecutadas

Verificación independiente del orquestador, después del informe de S1, desde `ejercicio1-refactor-equipo`:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\verificar.ps1
& 'C:\Program Files\Git\bin\bash.exe' verificar.sh
# romper a propósito: "Suplente" -> "Reserva" en ReporteEquipo.java (sin BOM), ejecutar ambos, restaurar
```

## Resultados reales

Estado normal:
```
== verificar.ps1
Salida idéntica
exit=0
== verificar.sh
Salida idéntica
exit=0
```

Salida del refactor (`javac` + `java -cp <tmp> equipo.Main`):
```
Equipo A - Titulos: 5 - Total jugadores: 5
Titular: Juan (Delantero)
Titular: Pedro (Portero)
Titular: Luis (Defensa)
Suplente: Mario (Mediocampo)
Suplente: Ana (Delantero)
```

Romper y ver fallar (`"Suplente"` → `"Reserva"`):
```
== roto: verificar.ps1
Las salidas difieren (original vs refactor):

InputObject                  SideIndicator
-----------                  -------------
Reserva: Mario (Mediocampo)  =>
Reserva: Ana (Delantero)     =>
Suplente: Mario (Mediocampo) <=
Suplente: Ana (Delantero)    <=

exit=1
== roto: verificar.sh
Las salidas difieren (original vs refactor):
5,6c5,6
< Suplente: Mario (Mediocampo)
< Suplente: Ana (Delantero)
---
> Reserva: Mario (Mediocampo)
> Reserva: Ana (Delantero)
exit=1
hash restaurado igual: True
== restaurado
Salida idéntica
exit=0
```

Un primer intento de esta prueba falló por un error del orquestador: `Set-Content -Encoding UTF8` de PowerShell 5.1
agrega BOM y `javac` respondió `illegal character: '\ufeff'`. Sirvió para comprobar que ambos scripts salen con
**exit 2** si la compilación falla; el archivo se restauró con hash idéntico (`fallos.md` #8).

## Limitaciones conocidas

- `verificar.sh` se ejecutó en Git Bash de Windows, no en un Linux real (lo cubrirá el CI de D2).
- `Equipo` usa getters `getX()` y el `record Jugador` usa `nombre()`: inconsistencia de estilo menor, sin efecto en la
  salida.
- Sin validación ni inmutabilidad defensiva: es consecuencia de rechazar A9; el motivo va en el AI-LOG.
- El informe de S1 dice que ejecutó su propia prueba de detección; el contador de herramientas del agente no permite
  confirmarlo, por eso la evidencia válida es la del orquestador, arriba.

## Requisitos pendientes

- R1 → **Verificado** con esta evidencia.
- R2 sigue Pendiente: falta el AI-LOG § Ej. 1 con el prompt literal de Rouse, la cadena de delegación, lo aceptado y
  rechazado con su motivo, y la "explicación con mis palabras" (etapa 8, la escribe Rouse).
