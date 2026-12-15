# Conclusiones

## Integrantes

| Nombre completo | Código |
|---|---|
| Diego Fernando Perez | 2559956 |
| Andrés David Perea Ríos | 2559770 |
| Santiago Romero Restrepo | 2559949 |

Antes de medir esperábamos que el índice y el paralelismo se multiplicaran: si el primero daba unas 5 veces y el segundo unas 2, la solución con ambos debía rondar las 12. Con $`n = 400`$ dio 6.6 veces. El motivo es que el índice descarta justo las comparaciones que escalaban bien entre núcleos, y lo que queda (construir el índice y extraer las parejas candidatas) escala poco. Lo que más nos sorprendió es que paralelizar puede empeorar: `indiceInvertidoPar` tardó más que la secuencial (364.6 ms contra 226.5 ms), y con corpus pequeños la solución con índice paralela salió un 20 % más lenta. Aprendimos a medir cada etapa antes de repartirla.

Si volviéramos a empezar, no dividiríamos la construcción del índice en dos mitades para fusionar después: hoy empeora una etapa que pesa el 23 % del tiempo, lo comprobamos después: con el índice secuencial dentro de la solución paralela medimos 1.5 veces respecto de la secuencial, contra 1.13 a 1.16 veces de la versión actual. Lo que lo explica es que, tras construir las dos mitades en paralelo, el desplazamiento y la fusión de los mapas corren en un solo hilo y cuestan más de lo ahorrado. Tampoco dejaríamos `parejasCandidatas` secuencial, porque es el 15 % del tiempo.

El límite está en que el índice no cambia el orden de crecimiento: la fracción de parejas que sobrevive se mantuvo en cerca del 9 % para todos los $`n`$ medidos, así que las candidatas siguen creciendo con $`n^2`$. Extrapolando, con $`n = 10\,000`$ habría unos 4.4 millones de candidatas, y a los 70 µs por pareja que medimos serían del orden de cinco minutos solo en comparar, sin contar la memoria del índice, que no medimos. Para llegar más lejos habría que dejar de comparar todas las parejas candidatas, por ejemplo exigiendo que compartan varios fragmentos o usando firmas aproximadas como MinHash.

Quedaron sin resolver tres cosas: no medimos corpus de más de 400 documentos, todo se midió en una sola portátil de 4 núcleos, y usamos solo corpus aleatorios, así que no sabemos qué fracción sobreviviría al índice en texto real, donde las frases se repiten mucho más.
