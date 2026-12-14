## Índice invertido, ranking y soluciones completas

Notación: $`hs = \langle H_0, \dots, H_{n-1} \rangle`$ es el vector de huellas y $`J`$ el índice de Jaccard.

### `indiceInvertido`

Especificación:

```math
I(g) = \{\, i \mid g \in H_i \,\}, \quad \text{definido para } g \in \bigcup_{i<n} H_i
```

El `foldLeft` externo recorre las parejas $`(H_i, i)`$. Sea $`I_m`$ el acumulador tras procesar $`m`$ huellas. Probamos por inducción sobre $`m`$ que $`I_m(g) = \{ i < m \mid g \in H_i \}`$.

- **Caso base** ($`m = 0`$): el acumulador es el mapa vacío y no hay ningún $`i < 0`$.
- **Paso inductivo**: el `foldLeft` interno agrega $`m`$ al conjunto de cada $`g \in H_m`$ y deja igual los demás. Por lo tanto:

```math
I_{m+1}(g) = \begin{cases} I_m(g) \cup \{m\} & \text{si } g \in H_m \\ I_m(g) & \text{si } g \notin H_m \end{cases} = \{\, i < m+1 \mid g \in H_i \,\}
```

Con $`m = n`$ se obtiene $`I`$. Como la unión de conjuntos es asociativa y conmutativa, el orden en que se recorren los fragmentos de una huella no cambia el resultado.

### `parejasCandidatas`

Especificación:

```math
C = \bigcup_{g} \{\, (i,j) \mid i, j \in I(g),\ i < j \,\}
```

El `foldLeft` acumula en un conjunto, para cada entrada del índice, las parejas que produce la expresión `for` con la guarda `i < j`. Toda pareja agregada comparte el fragmento de esa entrada, y toda pareja que comparte algún fragmento $`g`$ se genera al visitar $`I(g)`$. Al acumular en un `Set`, una pareja que comparte varios fragmentos aparece una sola vez. `sorted` solo fija el orden.

### `ranking`

`filter` conserva exactamente las mediciones con $`s \ge \tau`$. `sortBy` las ordena por la clave $`(-s, i, j)`$: mayor similitud primero y empates por posición. Como las parejas son distintas, el orden es total y estricto, así que el resultado no depende del orden de llegada. `take(p)` conserva las primeras $`p`$.

### Propiedad: una pareja no candidata tiene similitud 0

Si $`(i,j) \notin C`$, no existe $`g`$ con $`\{i,j\} \subseteq I(g)`$, es decir, $`H_i \cap H_j = \emptyset`$. Si la unión no es vacía, $`J = 0 / |H_i \cup H_j| = 0`$. Si ambas huellas son vacías, $`J = 0`$ por definición. $`\blacksquare`$

### `detectarDirecto` y `detectarConIndice`

`detectarDirecto` es la composición de `huellas`, `similitudes` sobre todas las parejas y `ranking`, así que calcula el ranking definido en el enunciado, dado que `huellas`, `parejas` y `similitudes` son correctas.

`detectarConIndice` solo cambia las parejas que mide: usa $`C`$. Las parejas omitidas tienen $`J = 0`$, así que para todo $`\tau > 0`$ `ranking` las habría descartado:

```math
\{ m \in M_{todas} \mid s_m \ge \tau \} = \{ m \in M_C \mid s_m \ge \tau \}
```

Como `ranking` no depende del orden de entrada, ambas funciones producen el mismo resultado. Con $`\tau = 0`$ no se garantiza: la solución directa incluye parejas con similitud 0 y la del índice no.

### Casos de prueba

Están en `app/src/test/scala/proyecto/SimilitudParPropiasTest.scala`.

| Función | Casos |
|---|---|
| `indiceInvertido` | sin huellas; un documento; huellas disjuntas; fragmento compartido; huella vacía |
| `parejasCandidatas` | índice vacío; sin compartidos; tres documentos; pareja repetida; orden |
| `ranking` | vacío; umbral inclusivo; empates; nadie alcanza el umbral; truncamiento |
| `detectarDirecto` | idénticos; disjuntos; parcial; orden; umbral 0 |
| `detectarConIndice` | idénticos; disjuntos; corpus vacío o unitario; igual a la directa; copias parciales |
