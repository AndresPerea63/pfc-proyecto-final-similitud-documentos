# Conclusiones

## Integrantes

| Nombre completo | Código |
|---|---|
| Diego Fernando Perez | 2559956 |
| Andrés David Perea Ríos | 2559770 |
| Santiago Romero Restrepo | 2559949 |

Antes de ejecutar las mediciones esperábamos que combinar el índice invertido con la paralelización multiplicaría ambas ganancias y redujera el tiempo de ejecución en casi un orden de magnitud adicional. Sin embargo, los benchmarks mostraron que una vez el índice poda más del $`90\%`$ de las comparaciones cuadráticas, el paralelismo aporta una mejora moderada ($`\approx 27\%`$), ya que el costo dominante se traslada a la construcción de mapas inmutables y al ordenamiento secuencial de las parejas candidatas, tal como lo predice la Ley de Amdahl.

Si volviéramos a diseñar la solución, cambiaríamos la estrategia de paralelización de la fase de indexación y extracción de candidatos: en lugar de dividir el corpus únicamente en dos mitades en `indiceInvertidoPar` y ejecutar `parejasCandidatas` de forma totalmente secuencial, implementaríamos un esquema *Map-Reduce* paralelo por bloques de documentos seguido de una reducción en árbol de los mapas parciales, y paralelizaríamos la generación de pares sobre las entradas del índice invertido.

El límite actual de esta arquitectura se encuentra alrededor de los $`n = 5\,000`$ a $`10\,000`$ documentos en memoria de un solo nodo: aunque el índice evita comparar pares disjuntos, si el vocabulario tiene alta intersección o documentos muy extensos, el mapa invertido y el conjunto de `parejasCandidatas` crecen cuadráticamente en memoria RAM. Para escalar más allá de ese punto sería necesario reemplazar la comparación exacta de conjuntos por técnicas probabilísticas de reducción de dimensionalidad como **MinHash** y **Locality-Sensitive Hashing (LSH)**, evitando materializar todas las parejas candidatas en memoria.
