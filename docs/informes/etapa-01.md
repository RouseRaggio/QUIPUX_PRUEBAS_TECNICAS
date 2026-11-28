# Etapa 01 — Análisis de requisitos

## Qué se implementó

Matriz de trazabilidad con 23 requisitos obligatorios (R1–R23) y 5 diferenciadores (D1–D5), todos en **Pendiente**.
Cada fila cita su fuente (PDF y sección), la implementación prevista y la verificación prevista. Al final, una tabla de
cobertura por fuente muestra que cada punto de los PDFs tiene al menos una fila.

Diferencias respecto del plan:
- **R23 (nueva):** la prueba teórica (`Teorica-Staff-III.pdf`, 16 preguntas) no tenía fila. Se agregó para que no
  quede un requisito huérfano; la implementación es `TEORICA.md`, escrita a mano por Rouse.
- La fuente "Correo" no está en el repositorio. Sus 6 entregables se tomaron del plan y coinciden con los entregables
  1–5 del Módulo IA más el repositorio de la prueba Java. Queda anotado en la matriz.

Hallazgos del análisis de los PDFs (se trasladan a DECISIONES.md en la etapa 2):
- Errata en el JSON del PDF de la prueba Java: `"artista": """album": ""` → se interpreta como dos campos.
- El ejemplo JSON trae todos los campos de canción vacíos (`""`): validar `titulo` como obligatorio haría que el ejemplo
  literal devuelva 400 → pregunta P1 para G1.
- La extracción de texto del PDF del Módulo IA muestra `"LuisDefensa"`; la imagen muestra `"Luis-Defensa"`
  (`fallos.md` #3).

## Archivos creados o modificados

- `docs/TRAZABILIDAD.md` (nuevo)
- `docs/enunciado/` con los 4 PDFs (copiados de la carpeta de descargas; `Prueba Java III (2).pdf` se renombró a
  `Prueba-Java-III.pdf`)

## Pruebas ejecutadas

No aplica (etapa documental). La revisión de la matriz contra los PDFs la hace el revisor en G1.

## Resultados reales

Ver `docs/informes/etapa-02.md`, sección "Revisión G1".

## Limitaciones conocidas

- El correo de la convocatoria no está disponible en el repositorio; si añade algún requisito distinto a los del plan,
  la matriz debe actualizarse.

## Requisitos pendientes

R1–R23 y D1–D5 (todos).
