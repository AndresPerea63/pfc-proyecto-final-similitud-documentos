package proyecto

import common._
import Similitud._

/**
 * Detección de similitud entre documentos — versión paralela.
 *
 * Hay paralelismo de datos donde cada documento se resume por separado, y
 * paralelismo de tareas, dividir y vencer, donde se reparten las parejas por
 * comparar, que es donde está el grueso del trabajo.
 *
 * Cada versión paralela da exactamente lo mismo que su versión secuencial:
 * al partir un vector en dos mitades y concatenar los resultados en el mismo
 * orden, el orden de salida no cambia.
 */
object SimilitudPar {

  /** Resume las dos mitades del corpus en paralelo. */
  def huellasPar(c: Corpus, k: Int): Vector[Huella] = {
    if (c.length <= 1) huellas(c, k)
    else {
      val (izq, der) = c.splitAt(c.length / 2)
      val (hi, hd) = parallel(huellas(izq, k), huellas(der, k))
      hi ++ hd
    }
  }

  /**
   * Dividir y vencer sobre el vector de parejas: por debajo de `corte` se
   * resuelve secuencialmente, y por encima se parte en dos mitades que se
   * calculan en paralelo. El orden de las mediciones es el de `ps`.
   */
  def similitudesPar(hs: Vector[Huella], ps: Vector[Pareja],
                     corte: Int): Vector[Medicion] = {
    if (ps.length < corte || ps.length <= 1) similitudes(hs, ps)
    else {
      val (izq, der) = ps.splitAt(ps.length / 2)
      val (ri, rd) = parallel(
        similitudesPar(hs, izq, corte),
        similitudesPar(hs, der, corte))
      ri ++ rd
    }
  }

  /**
   * Une dos índices. Cuando un fragmento está en los dos, el conjunto
   * resultante es la unión de los dos conjuntos de documentos.
   */
  def fusionar(i1: Indice, i2: Indice): Indice =
    i2.foldLeft(i1) { case (acc, (fragmento, docs)) =>
      acc.updated(fragmento, acc.getOrElse(fragmento, Set.empty[Int]) ++ docs)
    }

  /**
   * Construye el índice de cada mitad en paralelo y los fusiona.
   *
   * La mitad derecha se indexa sobre un vector que empieza en cero, así que
   * sus documentos se desplazan `mitad` posiciones antes de fusionar.
   */
  def indiceInvertidoPar(hs: Vector[Huella]): Indice = {
    if (hs.length <= 1) indiceInvertido(hs)
    else {
      val mitad = hs.length / 2
      val (izq, der) = hs.splitAt(mitad)
      val (i1, i2) = parallel(indiceInvertido(izq), indiceInvertido(der))
      val i2Desplazado = i2.map { case (fragmento, docs) =>
        (fragmento, docs.map(_ + mitad))
      }
      fusionar(i1, i2Desplazado)
    }
  }

  /** La solución directa, con las huellas y las comparaciones en paralelo. */
  def detectarDirectoPar(c: Corpus, k: Int, umbral: Double, p: Int,
                         corte: Int): Vector[Medicion] = {
    val hs = huellasPar(c, k)
    val ss = similitudesPar(hs, parejas(c.length), corte)
    ranking(ss, umbral, p)
  }

  /** La solución con índice, con las tres etapas en paralelo. */
  def detectarConIndicePar(c: Corpus, k: Int, umbral: Double, p: Int,
                           corte: Int): Vector[Medicion] = {
    val hs = huellasPar(c, k)
    val idx = indiceInvertidoPar(hs)
    // parejasCandidatas y ranking quedan secuenciales: es la fracción que
    // limita la aceleración según la ley de Amdahl.
    val candidatas = parejasCandidatas(idx)
    val ss = similitudesPar(hs, candidatas, corte)
    ranking(ss, umbral, p)
  }
}
