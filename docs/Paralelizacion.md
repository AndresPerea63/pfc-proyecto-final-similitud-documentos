# Informe de paralelización

## Integrantes

| Nombre completo | Código |
|---|---|
| Diego Fernando Perez | 2559956 |
| Andrés David Perea Ríos | 2559770 |
| Santiago Romero Restrepo | 2559949 |

## Qué se paralelizó

**Paralelismo de datos**, donde cada documento se resume por separado:

- `huellasPar`: parte el corpus en dos mitades con `splitAt(n / 2)` y calcula la huella de cada mitad en paralelo con `parallel`.
- `indiceInvertidoPar`: parte el vector de huellas en dos mitades y construye el índice de cada una en paralelo. La mitad derecha tiene posiciones desplazadas en `mitad`, que se corrigen antes de combinar los dos mapas con `fusionar`, que une los conjuntos cuando un fragmento está en ambos.

**Paralelismo de tareas**, donde el trabajo se parte en dos y se vuelve a partir hasta el corte:

- `similitudesPar`: divide el vector de parejas en dos mitades que se calculan en paralelo y se concatenan. Cuando quedan menos de `corte` parejas, se resuelve de forma secuencial para no crear tareas diminutas.

**Soluciones completas:**

- `detectarDirectoPar` combina `huellasPar` y `similitudesPar` sobre todas las parejas.
- `detectarConIndicePar` usa `huellasPar`, `indiceInvertidoPar` y `similitudesPar` sobre las parejas candidatas.

**Lo que no se paralelizó:**

- `parejasCandidatas`: acumula en un solo `Set`, y repartirlo exigiría fusionar conjuntos parciales de parejas.
- `ranking`: necesita un orden global sobre un conjunto ya reducido, y su tiempo medido es cercano a 0.
- La fusión de mapas dentro de `fusionar` y el desplazamiento de la mitad derecha en `indiceInvertidoPar`, que corren en un solo hilo.
- La generación de las parejas con `parejas(n)`.

## Condiciones de la medición

| Parámetro | Valor |
|---|---|
| Palabras por documento, `t` | 500 |
| Vocabulario, `v` | 40 |
| Tamaño de fragmento, `k` | 4 |
| Corte | 128 (en la curva del corte se varía) |
| Núcleos de la máquina | 4 (HP Laptop 14-ck0xxx) |
| Versión de la JVM | 17.0.21.1 |

Cada punto se midió con `org.scalameter` y se reporta el **promedio de 7 corridas**, después de un calentamiento de la JVM (`Warmer.Default`) para no incluir la compilación JIT. Además, el umbral es 0.05 y el tope 20. La aceleración se calcula como $`(T_{sec} - T_{par}) / T_{sec} \cdot 100`$. Las tablas son la salida de `./gradlew run --args="bench"`.

## Tabla 1: la solución directa contra su versión paralela

| Docs `n` | Secuencial (ms) | Paralela (ms) | Aceleración (%) |
|---|---|---|---|
| 50 | 114.8 | 47.8 | 58.4 |
| 100 | 372.8 | 164.1 | 56.0 |
| 200 | 1508.2 | 688.5 | 54.3 |
| 400 | 5773.0 | 2619.9 | 54.6 |

## Tabla 2: los dos algoritmos secuenciales, y cuántas parejas sobreviven

| Docs `n` | Parejas totales | Candidatas | Directo (ms) | Con índice (ms) |
|---|---|---|---|---|
| 50 | 1225 | 99 | 96.4 | 72.2 |
| 100 | 4950 | 431 | 374.9 | 155.8 |
| 200 | 19900 | 1753 | 1472.1 | 387.1 |
| 400 | 79800 | 7100 | 5806.7 | 1027.7 |

## Tabla 3: la solución con índice, secuencial contra paralela

| Docs `n` | Con índice (ms) | Con índice paralela (ms) | Aceleración (%) |
|---|---|---|---|
| 50 | 60.9 | 73.0 | -19.9 |
| 100 | 147.2 | 177.9 | -20.9 |
| 200 | 381.2 | 360.9 | 5.3 |
| 400 | 1024.0 | 871.0 | 14.9 |

## Análisis

**1. Dónde gana el paralelismo y dónde no.** En la solución directa el paralelismo ayuda en todos los tamaños: la aceleración está entre 54 % y 58 %, de 2.2 a 2.4 veces más rápido en 4 núcleos, una eficiencia cercana al 55 %. Con el índice la historia cambia: para $`n = 50`$ y $`n = 100`$ la versión paralela es **más lenta** (−19.9 % y −20.9 %), porque queda poco trabajo (99 y 431 candidatas) y el costo de crear tareas y fusionar mapas pesa más que lo que se reparte. Solo desde $`n = 200`$ gana (5.3 %), y llega a 14.9 % en $`n = 400`$. Todas las mediciones usan $`t = 500`$; no variamos $`t`$.

**2. Valor de `corte`.** Se midió con $`n = 200`$ en la solución directa paralela. Secuencial: 1456.4 ms. El número de tareas es el de hojas de la división recursiva de las 19 900 parejas.

| Corte | Tareas | Paralela (ms) | Aceleración (%) |
|---|---|---|---|
| 8 | 4096 | 690.4 | 52.6 |
| 32 | 1024 | 678.2 | 53.4 |
| 128 | 256 | 646.8 | 55.6 |
| 512 | 64 | 667.6 | 54.2 |
| 2048 | 16 | 709.5 | 51.3 |
| 8192 | 4 | 631.0 | 56.7 |

La curva es casi plana: todos los valores quedan entre 631 y 710 ms. El mejor medido fue 8192 (631.0 ms, 4 tareas, una por núcleo) y el segundo 128 (646.8 ms), a solo 2.5 % de diferencia, dentro del ruido de una portátil. Los extremos pierden poco: con corte 8 hay 4096 tareas y la pérdida es de cerca del 9 %, y con 2048 quedan 16 tareas y el reparto es algo menos parejo. La curva es plana porque comparar una pareja cuesta unos 70 µs (entre 67 y 73 µs según la tabla), mucho más que crear una tarea. Concluimos que cualquier corte entre 128 y 8192 es razonable en nuestra máquina; usamos 128 por ser el valor del enunciado y estar a menos del 3 % del mejor.

**3. Efecto de `v` y `k`.** Con $`n = 100`$ y $`t = 500`$:

| `v` | `k` | Totales | Candidatas | Supervivencia (%) |
|---|---|---|---|---|
| 20 | 2 | 4950 | 4950 | 100.0 |
| 20 | 3 | 4950 | 4950 | 100.0 |
| 20 | 4 | 4950 | 3784 | 76.4 |
| 20 | 5 | 4950 | 330 | 6.7 |
| 40 | 2 | 4950 | 4950 | 100.0 |
| 40 | 3 | 4950 | 4839 | 97.8 |
| 40 | 4 | 4950 | 433 | 8.7 |
| 40 | 5 | 4950 | 12 | 0.2 |
| 80 | 2 | 4950 | 4950 | 100.0 |
| 80 | 3 | 4950 | 1881 | 38.0 |
| 80 | 4 | 4950 | 29 | 0.6 |
| 80 | 5 | 4950 | 1 | 0.0 |

La probabilidad de que dos documentos compartan un fragmento es del orden de $`t^2 / v^k`$, y la tabla lo confirma: al subir `k` o `v` las candidatas caen. Con $`v = 20`$ y $`k \le 3`$ sobreviven todas y el índice no filtra nada; con $`v = 80`$ y $`k = 5`$ sobrevive una sola pareja y no hay nada que comparar. Con $`v = 40`$ y $`k = 4`$ sobrevive el 8.7 %, dentro del régimen de trabajo (entre 5 % y 80 %), y la fracción se mantiene entre 8.1 % y 8.9 % al crecer $`n`$ (Tabla 2).

**4. Índice contra paralelismo.** El índice rinde más. Para $`n = 400`$, el índice secuencial pasa de 5806.7 ms a 1027.7 ms (5.65 veces más rápido), mientras que paralelizar la solución directa con 4 núcleos lo deja en 2619.9 ms (2.20 veces). La solución con índice **secuencial** es 2.5 veces más rápida que la directa **paralela**. Además, la ventaja del índice crece con $`n`$ (1.34, 2.41, 3.80 y 5.65 veces), porque las parejas totales crecen con $`n^2`$ y las candidatas lo hacen en una proporción fija.

**5. ¿Se acumulan las ganancias?** No. Si fueran independientes, esperaríamos cerca de $`5.65 \times 2.20 \approx 12.4`$ veces respecto de la directa secuencial; lo medido es $`5773.0 / 871.0 \approx 6.6`$ veces. Respecto del índice solo, el paralelismo aporta apenas 1.18 veces (14.9 %), frente a 2.20 veces en la solución directa. El trabajo no desapareció, sino que cambió de lugar: el índice eliminó cerca del 91 % de las comparaciones, que era justo la parte que escalaba bien. Con $`n = 400`$ el tiempo por función fue:

| Función | Secuencial (ms) | Paralela (ms) |
|---|---|---|
| `huellas` | 92.5 | 66.7 |
| `similitudes` (todas las parejas) | 5337.6 | 2439.7 |
| `indiceInvertido` | 226.5 | 364.6 |

Una vez aplicado el índice, `similitudes` pasa a ser el 51 % del tiempo, y el resto es construir huellas e índice (34 %) y extraer las parejas candidatas (15 %). Esta última y `ranking` no se reparten entre núcleos. Además, `indiceInvertidoPar` es **más lenta** que la secuencial (364.6 ms contra 226.5 ms). Para saber por qué, medimos por separado sus partes ($`n = 400`$, dos corridas aparte de las tablas principales):

| Parte | Corrida 1 (ms) | Corrida 2 (ms) |
|---|---|---|
| `indiceInvertido` completo (secuencial) | 227.3 | 196.3 |
| `indiceInvertido`, mitad izquierda | 93.0 | 91.9 |
| `indiceInvertido`, mitad derecha | 118.5 | 104.8 |
| desplazar la mitad derecha | 59.9 | 74.1 |
| `fusionar` | 141.1 | 138.8 |
| `indiceInvertidoPar` completo | 304.6 | 374.8 |

Las dos mitades se construyen en paralelo y se ahorran unos 90 a 110 ms, pero después el desplazamiento (60 a 74 ms) y la fusión (139 a 141 ms) corren en un solo hilo y juntos cuestan más de lo ahorrado. Por eso `indiceInvertidoPar` (305 a 375 ms) es más lenta que la secuencial (196 a 227 ms).

También comprobamos qué pasaría si la solución con índice paralela usara el índice secuencial ($`n = 400`$, dos corridas):

| Variante | Corrida 1 (ms) | Corrida 2 (ms) |
|---|---|---|
| `detectarConIndice` (secuencial) | 920.0 | 895.6 |
| `detectarConIndicePar` (la actual) | 796.0 | 790.5 |
| paralela con índice secuencial | 605.9 | 595.3 |

Esa variante es 1.5 veces más rápida que la secuencial, contra 1.13 a 1.16 veces de la actual, y produce el mismo ranking. Estas corridas son aparte de las tablas principales, por eso los tiempos secuenciales difieren de los de la Tabla 3; lo que importa son las proporciones. No cambiamos la implementación entregada para no tener que repetir todas las mediciones.

Otra razón de que las etapas paralelas no aprovechen los 4 núcleos es que `huellasPar` e `indiceInvertidoPar` parten el trabajo una sola vez en dos mitades, así que crean como máximo 2 tareas.

(Algunas mediciones se hicieron con una funcion temporal fuera del repo)

**6. Ley de Amdahl.** La fracción secuencial se midió, no se supuso: sale de la tabla de etapas de `detectarConIndice` (secuencial, $`n = 400`$), que imprime la función `etapasConIndice` de `Benchmark.scala`:

| Etapa | Tiempo (ms) | Fracción (%) |
|---|---|---|
| `huellas` | 105.2 | 10.8 |
| `indiceInvertido` | 225.4 | 23.1 |
| `parejasCandidatas` | 146.4 | 15.0 |
| `similitudes` (candidatas) | 498.2 | 51.1 |
| `ranking` | 0.0 | 0.0 |

Con $`P`$ la fracción que se paraleliza y $`N = 4`$ núcleos:

```math
S_{\max}(N) = \frac{1}{(1 - P) + \frac{P}{N}}, \qquad S_{\infty} = \frac{1}{1 - P}
```

El diseño paraleliza `huellas`, `indiceInvertido` y `similitudes`, es decir, $`P = 0.108 + 0.231 + 0.511 = 0.850`$, lo que da $`S_{\max}(4) \approx 2.76`$ y un techo de $`S_\infty \approx 6.7`$. Pero `indiceInvertidoPar` no acelera nada en la práctica; si solo contamos las etapas que sí aceleran (`huellas` y `similitudes`), $`P = 0.619`$, así que:

```math
S_{\max}(4) = \frac{1}{0.381 + \frac{0.619}{4}} \approx 1.87, \qquad S_{\infty} \approx 2.62
```

Lo medido en $`n = 400`$ fue $`1024.0 / 871.0 \approx 1.18`$, por debajo de ese techo de 1.87. La diferencia viene de que las etapas paralelas no escalan de forma ideal: `huellas` acelera 1.39 veces, `similitudes` 2.19 veces (no 4) e `indiceInvertido` 0.62 veces (valores de la tabla por función). Si aplicamos esas aceleraciones medidas a cada etapa, la predicción es

```math
\frac{975.3}{105.2/1.39 + 225.4/0.62 + 146.4 + 498.2/2.19} \approx 1.20
```

que es del mismo orden que el 1.18 observado; como las etapas se midieron en corridas distintas, no esperamos una coincidencia exacta. Concluimos que el límite de nuestra implementación no es solo la parte secuencial de Amdahl, sino también que `indiceInvertidoPar` empeora una etapa que pesa el 23 % del total.

**Limitaciones.** Las mediciones se hicieron en una sola portátil de 4 núcleos, con 7 corridas por punto, por lo que diferencias de pocos puntos porcentuales (como las de la curva del corte) no son concluyentes. Los tiempos con $`n \le 100`$ son cortos y más sensibles al ruido.
