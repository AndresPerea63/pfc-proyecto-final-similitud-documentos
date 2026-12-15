# Informe de Procesos

## Integrantes

| Nombre completo | Código |
|---|---|
| Diego Fernando Perez | 2559956 |
| Andrés David Perea Ríos | 2559770 |
| Santiago Romero Restrepo | 2559949 |

## Funciones base secuenciales

### `normalizar`
No es recursiva. Encadena transformaciones sobre colecciones inmutables: `toLowerCase` convierte los caracteres, `map` reemplaza los no alfanuméricos por espacios, `split` particiona en arreglo y `filter(_.nonEmpty).toVector` descarta vacíos y construye el `Vector[String]`.

### `fragmentos`
Es la única función **recursiva lineal** del proyecto. En cada paso extrae la ventana inicial con `ts.take(k)` y la antepone (`+:`) a la llamada recursiva sobre `ts.tail` hasta que `ts.length < k`.

#### Ejemplo: `fragmentos(Vector("el", "gato", "duerme", "en"), 3)`

| Paso | Llamada en pila | Estado / Retorno |
|---|---|---|
| 1 | `fragmentos([el, gato, duerme, en], 3)` | Pendiente: `[el, gato, duerme] +: ?` |
| 2 | `fragmentos([gato, duerme, en], 3)` | Pendiente: `[gato, duerme, en] +: ?` |
| 3 | `fragmentos([duerme, en], 3)` | Caso base ($`2 < 3`$) $\rightarrow$ `Vector()` |
| 4 | Retorno paso 2 | `Vector([gato, duerme, en])` |
| 5 | Retorno paso 1 | `Vector([el, gato, duerme], [gato, duerme, en])` |

```mermaid
graph TD
    subgraph Expansion ["Expansión de la pila"]
        C1["fragmentos([el, gato, duerme, en], 3)"] --> C2["fragmentos([gato, duerme, en], 3)"]
        C2 --> C3["fragmentos([duerme, en], 3) -> Base: Vector()"]
    end
    subgraph Retorno ["Despliegue y construcción"]
        C3 -.-> R2["Vector([gato, duerme, en])"]
        R2 -.-> R1["Vector([el, gato, duerme], [gato, duerme, en])"]
    end

## Índice invertido y soluciones completas

Estas funciones no son recursivas: usan funciones de alto orden sobre colecciones inmutables.

- `indiceInvertido`: dos `foldLeft` anidados, uno sobre las huellas (con `zipWithIndex`) y otro sobre los fragmentos de cada huella.
- `parejasCandidatas`: un `foldLeft` sobre los conjuntos del índice. La expresión `for` con `yield` se traduce a `docs.flatMap(i => docs.withFilter(j => i < j).map(j => (i, j)))`.
- `ranking`: `filter`, `sortBy` y `take`.
- `detectarDirecto` y `detectarConIndice`: composición de las funciones anteriores.

### Ejemplo

Huellas: $`H_0 = \{a, b\}`$, $`H_1 = \{b, c\}`$, $`H_2 = \{a\}`$.

| Paso | Huella procesada | Acumulador del índice |
|---|---|---|
| 0 | ninguna | vacío |
| 1 | $`H_0`$ | a → {0}, b → {0} |
| 2 | $`H_1`$ | a → {0}, b → {0,1}, c → {1} |
| 3 | $`H_2`$ | a → {0,2}, b → {0,1}, c → {1} |

De `a` sale la pareja (0,2), de `b` la (0,1) y de `c` ninguna. Resultado: `Vector((0,1), (0,2))`. La pareja (1,2) no se compara.

Las similitudes son $`J(H_0,H_1) = 1/3`$ y $`J(H_0,H_2) = 1/2`$. Con $`\tau = 0.2`$ y $`p = 5`$, el ranking es `(0,2,0.5)`, `(0,1,0.333)`.

```mermaid
flowchart TD
    A["huellas(c, k)"] --> B["indiceInvertido(hs)"]
    B --> C["parejasCandidatas(idx): (0,1), (0,2)"]
    C --> D["similitudes(hs, candidatas)"]
    D --> E["ranking(ss, 0.2, 5): (0,2), (0,1)"]
```


