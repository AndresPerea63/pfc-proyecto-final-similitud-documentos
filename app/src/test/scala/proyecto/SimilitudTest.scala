package proyecto

import org.scalatest.funsuite.AnyFunSuite
import org.junit.runner.RunWith
import org.scalatestplus.junit.JUnitRunner
import Similitud._

/**
 * Pruebas de contrato de la versión secuencial: una por función, con los
 * valores de los dos ejemplos del enunciado. No se modifican.
 *
 * La rúbrica pide además cinco casos propios por función, distintos de estos y
 * de los ejemplos del enunciado. Van al final de este archivo o en un archivo
 * nuevo de esta misma carpeta; las dos formas valen.
 */
@RunWith(classOf[JUnitRunner])
class SimilitudTest extends AnyFunSuite {

  val eps = 1e-9

  // Ejemplo 1 del enunciado, con las palabras ya normalizadas para que estas
  // pruebas no dependan unas de otras.
  val d0: Documento = ("d0", Vector("el", "gato", "duerme", "en", "el", "sofa"))
  val d1: Documento = ("d1", Vector("el", "gato", "duerme", "en", "la", "alfombra"))
  val d2: Documento = ("d2", Vector("la", "lluvia", "moja", "el", "parque"))
  val c1: Corpus = Vector(d0, d1, d2)

  // Ejemplo 2 del enunciado.
  val e0: Documento = ("e0", Vector("la", "funcion", "recursiva", "termina",
    "cuando", "llega", "al", "caso", "base"))
  val e1: Documento = ("e1", Vector("toda", "funcion", "recursiva", "termina",
    "cuando", "llega", "al", "caso", "base"))
  val e2: Documento = ("e2", Vector("el", "paralelismo", "divide", "el",
    "trabajo", "en", "tareas", "independientes"))
  val e3: Documento = ("e3", Vector("el", "paralelismo", "divide", "el",
    "trabajo", "en", "hilos", "independientes"))
  val c2: Corpus = Vector(e0, e1, e2, e3)

  test("normalizar: baja a minúsculas y parte en palabras") {
    assert(normalizar("El Gato Duerme") == Vector("el", "gato", "duerme"))
  }

  test("fragmentos: son las ventanas consecutivas, en orden") {
    val ts = Vector("a", "b", "c", "d")
    assert(fragmentos(ts, 2) ==
      Vector(Vector("a", "b"), Vector("b", "c"), Vector("c", "d")))
  }

  test("huella: el ejemplo 1 tiene 4, 4 y 3 fragmentos") {
    assert(huella(d0, 3).size == 4)
    assert(huella(d1, 3).size == 4)
    assert(huella(d2, 3).size == 3)
  }

  test("huellas: hay una huella por documento") {
    assert(huellas(c1, 3).length == 3)
  }

  test("jaccard: ejemplo 2, las dos parejas dan 0.75 y 0.5") {
    assert(math.abs(jaccard(huella(e0, 3), huella(e1, 3)) - 0.75) < eps)
    assert(math.abs(jaccard(huella(e2, 3), huella(e3, 3)) - 0.5) < eps)
  }

  test("parejas: hay n (n - 1) / 2") {
    assert(parejas(5).length == 10)
  }

  test("similitudes: el ejemplo 1 da 1/3, 0 y 0") {
    val hs = huellas(c1, 3)
    val ms = similitudes(hs, parejas(3)).map(_._3)
    assert(math.abs(ms(0) - 2.0 / 6.0) < eps && ms(1) == 0.0 && ms(2) == 0.0)
  }

  test("indiceInvertido: el fragmento inicial de d0 está en d0 y en d1") {
    val idx = indiceInvertido(huellas(c1, 3))
    assert(idx(Vector("el", "gato", "duerme")) == Set(0, 1))
  }

  test("parejasCandidatas: en el ejemplo 2 quedan dos de seis") {
    val idx = indiceInvertido(huellas(c2, 3))
    assert(parejasCandidatas(idx) == Vector((0, 1), (2, 3)))
  }

  test("ranking: ordena de mayor a menor y trunca a p") {
    val ms: Vector[Medicion] = Vector((0, 1, 0.4), (0, 2, 0.1), (1, 2, 0.9))
    assert(ranking(ms, 0.0, 10).map(_._3) == Vector(0.9, 0.4, 0.1))
    assert(ranking(ms, 0.0, 2).length == 2)
  }

  test("detectar: el ejemplo 2 reporta (0, 1) con 0.75 y (2, 3) con 0.5") {
    val r = detectarDirecto(c2, 3, 0.3, 5)
    assert(r.map(m => (m._1, m._2)) == Vector((0, 1), (2, 3)))
    assert(math.abs(r(0)._3 - 0.75) < eps && math.abs(r(1)._3 - 0.5) < eps)
  }

  test("detectar: las dos soluciones coinciden en los ejemplos") {
    assert(detectarDirecto(c1, 3, 0.2, 5) == detectarConIndice(c1, 3, 0.2, 5))
    assert(detectarDirecto(c2, 3, 0.3, 5) == detectarConIndice(c2, 3, 0.3, 5))
  }

  // ===========================================================================
  // Pruebas propias de la base secuencial: al menos cinco por función, con
  // valores esperados calculados a mano.
  // ===========================================================================

  // Una huella de fragmentos de una sola palabra, para armar casos pequeños.
  def h(ws: String*): Huella = ws.map(w => Vector(w)).toSet

  // ------------------------------------------------------------- normalizar

  test("normalizar propio: quita signos de puntuación") {
    assert(normalizar("Hola, Mundo!") == Vector("hola", "mundo"))
  }

  test("normalizar propio: espacios repetidos no generan palabras vacías") {
    assert(normalizar("  varios   espacios  ") == Vector("varios", "espacios"))
  }

  test("normalizar propio: la cadena vacía da el vector vacío") {
    assert(normalizar("") == Vector())
  }

  test("normalizar propio: solo signos da el vector vacío") {
    assert(normalizar("...,,,!!!") == Vector())
  }

  test("normalizar propio: conserva letras y dígitos juntos") {
    assert(normalizar("ABC123def") == Vector("abc123def"))
  }

  test("normalizar propio: guion, guion bajo y apóstrofo separan palabras") {
    assert(normalizar("a-b_c") == Vector("a", "b", "c"))
    assert(normalizar("don't-stop") == Vector("don", "t", "stop"))
  }

  // ------------------------------------------------------------- fragmentos

  test("fragmentos propio: con k = 1 cada palabra es un fragmento") {
    assert(fragmentos(Vector("a", "b", "c"), 1) ==
      Vector(Vector("a"), Vector("b"), Vector("c")))
  }

  test("fragmentos propio: con k = t hay un solo fragmento") {
    assert(fragmentos(Vector("a", "b", "c"), 3) ==
      Vector(Vector("a", "b", "c")))
  }

  test("fragmentos propio: con t < k el resultado es vacío") {
    assert(fragmentos(Vector("a", "b"), 3) == Vector())
  }

  test("fragmentos propio: el vector vacío da el vector vacío") {
    assert(fragmentos(Vector(), 2) == Vector())
  }

  test("fragmentos propio: hay t - k + 1 fragmentos, primero y último correctos") {
    val ts = Vector.tabulate(10)(i => "w" + i)
    val fs = fragmentos(ts, 4)
    assert(fs.length == 7)
    assert(fs.head == Vector("w0", "w1", "w2", "w3"))
    assert(fs.last == Vector("w6", "w7", "w8", "w9"))
  }

  test("fragmentos propio: los fragmentos repetidos se conservan") {
    assert(fragmentos(Vector("a", "a", "a"), 2) ==
      Vector(Vector("a", "a"), Vector("a", "a")))
  }

  // ----------------------------------------------------------------- huella

  test("huella propio: un fragmento repetido cuenta una sola vez") {
    assert(huella(("x", Vector("a", "a", "a", "a")), 2) ==
      Set(Vector("a", "a")))
  }

  test("huella propio: un documento más corto que k da huella vacía") {
    assert(huella(("x", Vector("a", "b")), 3) == Set())
  }

  test("huella propio: con k = 1 es el vocabulario del documento") {
    assert(huella(("x", Vector("a", "b", "a", "c")), 1) == h("a", "b", "c"))
  }

  test("huella propio: sin repetidos tiene exactamente t - k + 1 fragmentos") {
    val hu = huella(("x", Vector("a", "b", "c", "d", "e")), 3)
    assert(hu.size == 3)
    assert(hu == Set(Vector("a", "b", "c"), Vector("b", "c", "d"),
      Vector("c", "d", "e")))
  }

  test("huella propio: con repetidos tiene menos de t - k + 1 fragmentos") {
    // a b a b: fragmentos (a,b), (b,a), (a,b)  ->  solo dos distintos
    assert(huella(("x", Vector("a", "b", "a", "b")), 2) ==
      Set(Vector("a", "b"), Vector("b", "a")))
  }

  // ----------------------------------------------------------------- huellas

  test("huellas propio: el corpus vacío da el vector vacío") {
    assert(huellas(Vector(), 3) == Vector())
  }

  test("huellas propio: un solo documento") {
    assert(huellas(Vector(d0), 3) == Vector(huella(d0, 3)))
  }

  test("huellas propio: conserva el orden del corpus") {
    val hs = huellas(Vector(d1, d0), 3)
    assert(hs(0) == huella(d1, 3) && hs(1) == huella(d0, 3))
  }

  test("huellas propio: un documento corto queda en su posición con huella vacía") {
    val c: Corpus = Vector(("a", Vector("x", "y")), d0)
    assert(huellas(c, 3) == Vector(Set(), huella(d0, 3)))
  }

  test("huellas propio: da lo mismo que aplicar huella a cada documento") {
    val c: Corpus = Vector.tabulate(6)(i =>
      ("f" + i, Vector.tabulate(20)(j => "p" + ((i * 5 + j * 3) % 7))))
    assert(huellas(c, 3).length == 6)
    assert(huellas(c, 3) == c.map(d => huella(d, 3)))
  }

  // ----------------------------------------------------------------- jaccard

  test("jaccard propio: huellas iguales dan 1.0") {
    assert(jaccard(h("a", "b", "c"), h("a", "b", "c")) == 1.0)
  }

  test("jaccard propio: huellas disjuntas dan 0.0") {
    assert(jaccard(h("a", "b"), h("c", "d")) == 0.0)
  }

  test("jaccard propio: dos huellas vacías dan 0.0") {
    assert(jaccard(Set(), Set()) == 0.0)
  }

  test("jaccard propio: una vacía y otra no dan 0.0") {
    assert(jaccard(Set(), h("a", "b")) == 0.0)
    assert(jaccard(h("a", "b"), Set()) == 0.0)
  }

  test("jaccard propio: {a,b,c} y {b,c,d} dan 2/4") {
    assert(math.abs(jaccard(h("a", "b", "c"), h("b", "c", "d")) - 0.5) < eps)
  }

  test("jaccard propio: es simétrica") {
    val x = h("a", "b")
    val y = h("b", "c", "d")
    assert(jaccard(x, y) == jaccard(y, x))
    assert(math.abs(jaccard(x, y) - 0.25) < eps)
  }

  test("jaccard propio: un subconjunto da |A| / |B|") {
    assert(math.abs(jaccard(h("a"), h("a", "b", "c", "d")) - 0.25) < eps)
  }

  // ----------------------------------------------------------------- parejas

  test("parejas propio: con n = 0 y n = 1 no hay parejas") {
    assert(parejas(0) == Vector())
    assert(parejas(1) == Vector())
  }

  test("parejas propio: con n = 2 solo está (0, 1)") {
    assert(parejas(2) == Vector((0, 1)))
  }

  test("parejas propio: con n = 4 salen las seis, en orden") {
    assert(parejas(4) ==
      Vector((0, 1), (0, 2), (0, 3), (1, 2), (1, 3), (2, 3)))
  }

  test("parejas propio: todas cumplen i < j, están en rango y no se repiten") {
    val ps = parejas(6)
    assert(ps.length == 15)
    assert(ps.forall { case (i, j) => 0 <= i && i < j && j < 6 })
    assert(ps.distinct.length == ps.length)
  }

  test("parejas propio: la cantidad es n (n - 1) / 2 para n de 0 a 12") {
    assert((0 to 12).forall(n => parejas(n).length == n * (n - 1) / 2))
  }

  // ------------------------------------------------------------- similitudes

  test("similitudes propio: sin parejas no hay mediciones") {
    assert(similitudes(huellas(c1, 3), Vector()) == Vector())
  }

  test("similitudes propio: dos huellas iguales dan 1.0") {
    assert(similitudes(Vector(h("a"), h("a")), parejas(2)) ==
      Vector((0, 1, 1.0)))
  }

  test("similitudes propio: dos huellas vacías dan 0.0") {
    assert(similitudes(Vector(Set(), Set()), parejas(2)) ==
      Vector((0, 1, 0.0)))
  }

  test("similitudes propio: respeta el orden de las parejas que se le pasan") {
    val hs = Vector(h("a", "b"), h("b", "c"), h("a", "b"))
    val ms = similitudes(hs, Vector((0, 2), (0, 1)))
    assert(ms.map(m => (m._1, m._2)) == Vector((0, 2), (0, 1)))
    assert(ms(0)._3 == 1.0)
    assert(math.abs(ms(1)._3 - 1.0 / 3.0) < eps)
  }

  test("similitudes propio: usa las huellas de las posiciones i y j") {
    val hs = Vector(h("a"), h("a", "b"), h("b"))
    val ms = similitudes(hs, Vector((1, 2)))
    assert(ms.length == 1)
    assert(ms(0)._1 == 1 && ms(0)._2 == 2)
    assert(math.abs(ms(0)._3 - 0.5) < eps)
  }

  test("similitudes propio: con todas las parejas devuelve una medición por pareja") {
    val ps = parejas(5)
    val ms = similitudes(Vector.fill(5)(h("a")), ps)
    assert(ms.length == 10)
    assert(ms.map(m => (m._1, m._2)) == ps)
    assert(ms.forall(m => m._3 == 1.0))
  }
}