# Registro de fallos y correcciones de la IA

Registro vivo: el orquestador agrega una fila por cada error, suposición falsa o alucinación detectada (propia, de un
subagente o del revisor) y cómo se detectó. Alimenta la sección "¿Dónde falló, alucinó o se equivocó la IA?" del
AI-LOG. Solo hechos verificados, con su evidencia.

| # | Fecha | Etapa | Qué afirmó o supuso la IA | Realidad verificada | Cómo se detectó | Corrección |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 2026-11-28 | 2 | El plan (redactado con asistencia de IA) fijaba "Spring Boot 3.5.x — estable; soporte completo de Java 21". | La línea 3.5 terminó en 3.5.16, publicada el 25-jun-2026; no hay publicaciones posteriores en Maven Central y Spring Initializr solo ofrece 4.0.10, 4.1.3 y 4.2.0. | El orquestador consultó `start.spring.io/metadata/client` y `maven-metadata.xml` de Maven Central antes de fijar versiones. | ADR-01: Spring Boot 4.1.3 + springdoc 3.1.1. Se agregó la §1.1 de DECISIONES.md con los cambios de Boot 4 que los subagentes no deben "recordar" de Boot 3. |
| 2 | 2026-11-28 | 2 | Consulta de versiones con el buscador `search.maven.org` (fuente que suele usar la IA). | El índice devolvía springdoc 2.8.6 y Boot 3.5.3 como últimas versiones: estaba desactualizado por más de un año. `repo.maven.apache.org/.../maven-metadata.xml` daba springdoc 3.2.1 y Boot 4.2.0. | Contraste entre dos fuentes. | Para versiones se usa solo `maven-metadata.xml` del repositorio. |
| 3 | 2026-11-28 | 1 | La extracción de texto del PDF del Módulo IA mostraba `"LuisDefensa"` en el arreglo de titulares. | En la imagen del PDF el valor es `"Luis-Defensa"`, partido en dos líneas por el ancho de la página. Con `"LuisDefensa"`, `split("-")` daría un arreglo de 1 elemento y `p[1]` lanzaría `ArrayIndexOutOfBoundsException`. | Comparación del texto extraído con la imagen de la página. | `original/Equipo.java` usa `"Luis-Defensa"`; se ejecutó y la salida es la esperada (ver `docs/informes/etapa-02.md`). |
