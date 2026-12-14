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


