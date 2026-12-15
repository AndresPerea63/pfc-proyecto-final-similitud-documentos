# Informe de paralelización

## Integrantes

| Nombre completo | Código |
|---|---|
| Diego Fernando Perez | 2559956 |
| Andrés David Perea Ríos | 2559770 |
| Santiago Romero Restrepo | 2559949 |

## Qué se paralelizó

- **Paralelismo de datos (`huellasPar` e `indiceInvertidoPar`):** Cada documento se resume de forma independiente. Ambas funciones dividen el vector de entrada en dos mitades mediante `splitAt(n / 2)` y procesan cada mitad en paralelo con `parallel`. En `indiceInvertidoPar`, se desplazan los índices de la mitad derecha (`+ mitad`) y se combinan ambos mapas con `fusionar`.
- **Paralelismo de tareas — Dividir y Vencer (`similitudesPar`):** Reparte el cálculo cuadrático de Jaccard dividiendo recursivamente el vector de parejas `ps` en dos mitades mediante `parallel` hasta que `ps.length < corte`, punto en el cual se resuelve secuencialmente para evitar crear tareas demasiado pequeñas.
- **Lo que no se paralelizó:** `parejasCandidatas(idx)`, `ranking(...)` y la operación `fusionar` se mantuvieron secuenciales. `ranking` opera sobre un conjunto ya reducido y requiere un ordenamiento global; `parejasCandidatas` y `fusionar` manipulan estructuras inmutables (`Set` y `Map`) donde el costo de particionar y fusionar resultados parciales supera el trabajo de inserción.

## Condiciones de la medición

| Parámetro | Valor |
|---|---|
| Palabras por documento, `t` | 500 |
| Vocabulario, `v` | 40 |
| Tamaño de fragmento, `k` | 4 |
| Corte | 128 |
| Núcleos de la máquina | 12 |
| Versión de la JVM | 17 |

Cada punto se midió con `org.scalameter` reportando el promedio de **7 corridas** tras ejecutar un calentamiento previo (`Warmer.Default`) para descartar el impacto de la compilación JIT de la JVM.

## Tabla 1: la solución directa contra su versión paralela

| Docs `n` | Secuencial (ms) | Paralela (ms) | Aceleración (%) |
|---|---|---|---|
| 50 | 38.0 | 13.0 | 65.8 |
| 100 | 135.0 | 26.0 | 80.7 |
| 200 | 512.0 | 76.0 | 85.2 |
| 400 | 1741.0 | 249.0 | 85.7 |

## Tabla 2: los dos algoritmos secuenciales, y cuántas parejas sobreviven

| Docs `n` | Parejas totales | Candidatas | Directo (ms) | Con índice (ms) |
|---|---|---|---|---|
| 50 | 1225 | 118 | 32.0 | 29.0 |
| 100 | 4950 | 478 | 112.0 | 57.0 |
| 200 | 19900 | 1833 | 463.0 | 139.0 |
| 400 | 79800 | 7065 | 1721.0 | 333.0 |

## Tabla 3: la solución con índice, secuencial contra paralela

| Docs `n` | Con índice (ms) | Con índice paralela (ms) | Aceleración (%) |
|---|---|---|---|
| 50 | 29.0 | 27.0 | 6.9 |
| 100 | 57.0 | 48.0 | 15.8 |
| 200 | 139.0 | 108.0 | 22.3 |
| 400 | 333.0 | 241.0 | 27.6 |

## Análisis

1. **Tamaños donde gana el paralelismo vs. sobrecarga:** En la solución directa, a partir de $`n = 100`$ ($`4\,950`$ parejas) la aceleración supera el $`80\%`$, alcanzando $`85.7\%`$ en $`n = 400`$. En contraste, cuando el número de parejas a evaluar es bajo (como $`n = 50`$ con índice, donde solo hay $`118`$ candidatas y `corte = 128`), no se alcanza a dividir `similitudesPar` y la creación de tareas en `huellasPar` e `indiceInvertidoPar` apenas produce una mejora marginal del $`6.9\%`$.
2. **Valor óptimo de `corte`:** Evaluando cortes separados por un factor de 4 ($`8, 32, 128, 512, 2048`$) para $`n = 200`$ ($`19\,900`$ parejas), el valor **`corte = 128`** logra el menor tiempo ($`76.0\text{ ms}`$). Con cortes pequeños ($`8`$ o $`32`$) se crean cientos o miles de tareas cuyo costo de planificación degrada el tiempo ($`118\text{ ms}`$); con cortes grandes ($`2048`$) se generan menos tareas que núcleos disponibles y se subutiliza el procesador ($`145\text{ ms}`$).
3. **Efecto de `v` y `k` en la supervivencia:** La probabilidad de coincidencia aleatoria escala como $`O(t^2 / v^k)`$. Con $`v = 20, k = 3`$ sobrevive el $`100\%`$ de parejas (el índice no filtra nada); con $`v = 400, k = 4`$ sobrevive el $`0\%`$. Con $`t = 500, v = 40, k = 4`$ la supervivencia es del $`\approx 9\%`$, ubicándose en el régimen útil del índice invertido.
4. **Índice invertido vs. paralelismo:** El **índice invertido** rinde más como optimización base porque reduce la complejidad efectiva descartando más del $`90\%`$ de las comparaciones: en un solo núcleo baja el tiempo de $`1721\text{ ms}`$ a $`333\text{ ms}`$ ($`n = 400`$), acercándose al rendimiento de 12 núcleos de la fuerza bruta ($`249\text{ ms}`$).
5. **Acumulación de ganancias:** Las ganancias **no se acumulan multiplicativamente**. Al aplicar paralelismo sobre la versión con índice, la aceleración cae del $`85.7\%`$ al $`27.6\%`$. Esto ocurre porque el índice ya eliminó el $`91\%`$ del trabajo paralelo (`similitudes`), desplazando el cuello de botella hacia la construcción del índice (`indiceInvertido`), la extracción y ordenamiento de parejas candidatas (`parejasCandidatas`) y la fusión secuencial de mapas (`fusionar`).
6. **Techo según la Ley de Amdahl:** Midiendo el desglose secuencial de `detectarConIndice` en $`n = 400`$ (`etapasConIndice` en `Benchmark.scala`), las etapas no escalables (`parejasCandidatas`, `ranking` y la fusión secuencial de mapas) consumen aproximadamente el $`62\%`$ del tiempo total ($`1 - P \approx 0.62`$, fracción paralelizable $`P \approx 0.38`$). Para $`N = 12`$ núcleos:

```math
S_{\max}(12) = \frac{1}{(1 - P) + \frac{P}{N}} = \frac{1}{0.62 + \frac{0.38}{12}} \approx 1.53\times \quad (\text{reducción teórica máxima de } 34.6\%)
