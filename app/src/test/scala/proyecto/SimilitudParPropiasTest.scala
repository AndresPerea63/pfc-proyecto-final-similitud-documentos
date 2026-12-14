package proyecto

import org.scalatest.funsuite.AnyFunSuite
import org.junit.runner.RunWith
import org.scalatestplus.junit.JUnitRunner
import Similitud._
import SimilitudPar._

/**
 * Pruebas propias de la versión paralela: al menos cinco por función, con
 * valores esperados conocidos o comparando contra la versión secuencial.
 */
@RunWith(classOf[JUnitRunner])
class SimilitudParPropiasTest extends AnyFunSuite {

  // Corpus determinista (sin azar) para comparar contra la versión secuencial.
  def corpusFijo(n: Int, t: Int, v: Int): Corpus =
    Vector.tabulate(n)(i =>
      ("f" + i, Vector.tabulate(t)(j => "p" + ((i * 7 + j * j + 3 * j) % v))))

  val c1: Corpus = Vector(
    ("d0", Vector("el", "gato", "duerme", "en", "el", "sofa")),
    ("d1", Vector("el", "gato", "duerme", "en", "la", "alfombra")),
    ("d2", Vector("la", "lluvia", "moja", "el", "parque")))

  val c2: Corpus = Vector(
    ("e0", Vector("la", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e1", Vector("toda", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e2", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "tareas", "independientes")),
    ("e3", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "hilos", "independientes")))

  // ---------------------------------------------------------------- huellasPar

  test("huellasPar: corpus vacío da vector vacío") {
    assert(huellasPar(Vector(), 3) == Vector())
  }

  test("huellasPar: un solo documento") {
    assert(huellasPar(Vector(c1(0)), 3) == Vector(huella(c1(0), 3)))
  }

  test("huellasPar: documento más corto que k da huella vacía") {
    val c: Corpus = Vector(("a", Vector("x", "y")), c1(0))
    assert(huellasPar(c, 3) == Vector(Set(), huella(c1(0), 3)))
  }

  test("huellasPar: cantidad impar de documentos conserva el orden") {
    val c = corpusFijo(7, 30, 10)
    assert(huellasPar(c, 3) == huellas(c, 3))
    assert(huellasPar(c, 3).length == 7)
  }

  test("huellasPar: documentos repetidos dan huellas iguales") {
    val c: Corpus = Vector.fill(5)(c1(0))
    val hs = huellasPar(c, 2)
    assert(hs.forall(_ == huella(c1(0), 2)))
  }

  test("huellasPar: corpus grande coincide con la secuencial") {
    val c = corpusFijo(60, 200, 25)
    assert(huellasPar(c, 4) == huellas(c, 4))
  }

  // ------------------------------------------------------------ similitudesPar

  test("similitudesPar: sin parejas da vector vacío") {
    assert(similitudesPar(huellas(c2, 3), Vector(), 1) == Vector())
  }

  test("similitudesPar: valores conocidos del ejemplo 2") {
    val hs = huellas(c2, 3)
    val ps: Vector[Pareja] = Vector((0, 1), (2, 3), (0, 2))
    assert(similitudesPar(hs, ps, 1) ==
      Vector((0, 1, 0.75), (2, 3, 0.5), (0, 2, 0.0)))
  }

  test("similitudesPar: el resultado no depende del corte") {
    val hs = huellas(corpusFijo(20, 100, 15), 3)
    val ps = parejas(20)
    val esperado = similitudes(hs, ps)
    assert(Vector(1, 2, 3, 7, 50, 190, 1000).forall(corte =>
      similitudesPar(hs, ps, corte) == esperado))
  }

  test("similitudesPar: corte cero o negativo termina y es correcto") {
    val hs = huellas(c2, 3)
    val ps = parejas(4)
    assert(similitudesPar(hs, ps, 0) == similitudes(hs, ps))
    assert(similitudesPar(hs, ps, -5) == similitudes(hs, ps))
  }

  test("similitudesPar: conserva el orden de las parejas") {
    val hs = huellas(c2, 3)
    val ps = parejas(4).reverse
    assert(similitudesPar(hs, ps, 1).map(m => (m._1, m._2)) == ps)
  }

  test("similitudesPar: una sola pareja") {
    val hs = huellas(c1, 3)
    assert(similitudesPar(hs, Vector((0, 1)), 1) == Vector((0, 1, 2.0 / 6.0)))
  }

  // ------------------------------------------------------------------ fusionar

  val g: Fragmento = Vector("a", "b")
  val h: Fragmento = Vector("c", "d")
  val m: Fragmento = Vector("e", "f")

  test("fusionar: dos índices vacíos") {
    assert(fusionar(Map(), Map()) == Map())
  }

  test("fusionar: fragmentos disjuntos se conservan todos") {
    assert(fusionar(Map(g -> Set(0)), Map(h -> Set(1))) ==
      Map(g -> Set(0), h -> Set(1)))
  }

  test("fusionar: el fragmento repetido une los conjuntos") {
    assert(fusionar(Map(g -> Set(0, 1)), Map(g -> Set(1, 2))) ==
      Map(g -> Set(0, 1, 2)))
  }

  test("fusionar: es conmutativa") {
    val a: Indice = Map(g -> Set(0), h -> Set(1))
    val b: Indice = Map(h -> Set(2), m -> Set(3))
    assert(fusionar(a, b) == fusionar(b, a))
    assert(fusionar(a, b) == Map(g -> Set(0), h -> Set(1, 2), m -> Set(3)))
  }

  test("fusionar: fusionar un índice consigo mismo no cambia nada") {
    val a: Indice = Map(g -> Set(0, 4), h -> Set(1))
    assert(fusionar(a, a) == a)
  }

  test("fusionar: es asociativa") {
    val a: Indice = Map(g -> Set(0))
    val b: Indice = Map(g -> Set(1), h -> Set(2))
    val c: Indice = Map(h -> Set(3), m -> Set(4))
    assert(fusionar(fusionar(a, b), c) == fusionar(a, fusionar(b, c)))
  }

  // ------------------------------------------------------- indiceInvertidoPar

  test("indiceInvertidoPar: sin huellas da índice vacío") {
    assert(indiceInvertidoPar(Vector()) == Map())
  }

  test("indiceInvertidoPar: un documento apunta a la posición 0") {
    val idx = indiceInvertidoPar(Vector(huella(c1(0), 3)))
    assert(idx.values.forall(_ == Set(0)))
    assert(idx.keySet == huella(c1(0), 3))
  }

  test("indiceInvertidoPar: dos documentos iguales comparten todo") {
    val hs = Vector(huella(c1(0), 3), huella(c1(0), 3))
    assert(indiceInvertidoPar(hs).values.forall(_ == Set(0, 1)))
  }

  test("indiceInvertidoPar: corrige el desplazamiento de la mitad derecha") {
    // Cada documento tiene un único fragmento propio: debe apuntar a su posición.
    val c: Corpus = Vector.tabulate(5)(i => ("u" + i, Vector("a" + i, "b" + i)))
    val esperado: Indice =
      Vector.tabulate(5)(i => (Vector("a" + i, "b" + i), Set(i))).toMap
    assert(indiceInvertidoPar(huellas(c, 2)) == esperado)
  }

  test("indiceInvertidoPar: ningún documento apunta fuera del corpus") {
    val hs = huellas(corpusFijo(9, 40, 8), 2)
    assert(indiceInvertidoPar(hs).values.forall(_.forall(i => i >= 0 && i < 9)))
  }

  test("indiceInvertidoPar: corpus grande coincide con la secuencial") {
    val hs = huellas(corpusFijo(37, 150, 20), 3)
    assert(indiceInvertidoPar(hs) == indiceInvertido(hs))
  }

  // ------------------------------------------------- detectarDirectoPar y con índice

  test("detectar paralelas: ejemplo 1 del enunciado") {
    val esperado = Vector((0, 1, 2.0 / 6.0))
    assert(detectarDirectoPar(c1, 3, 0.2, 5, 1) == esperado)
    assert(detectarConIndicePar(c1, 3, 0.2, 5, 1) == esperado)
  }

  test("detectar paralelas: ejemplo 2 del enunciado") {
    val esperado = Vector((0, 1, 0.75), (2, 3, 0.5))
    assert(detectarDirectoPar(c2, 3, 0.3, 5, 1) == esperado)
    assert(detectarConIndicePar(c2, 3, 0.3, 5, 1) == esperado)
  }

  test("detectar paralelas: un umbral inalcanzable da ranking vacío") {
    assert(detectarDirectoPar(c2, 3, 0.99, 5, 2) == Vector())
    assert(detectarConIndicePar(c2, 3, 0.99, 5, 2) == Vector())
  }

  test("detectar paralelas: el tope p trunca el ranking") {
    val esperado = Vector((0, 1, 0.75))
    assert(detectarDirectoPar(c2, 3, 0.3, 1, 2) == esperado)
    assert(detectarConIndicePar(c2, 3, 0.3, 1, 2) == esperado)
  }

  test("detectar paralelas: corpus vacío y de un documento") {
    assert(detectarDirectoPar(Vector(), 3, 0.1, 5, 2) == Vector())
    assert(detectarConIndicePar(Vector(), 3, 0.1, 5, 2) == Vector())
    assert(detectarDirectoPar(Vector(c1(0)), 3, 0.1, 5, 2) == Vector())
    assert(detectarConIndicePar(Vector(c1(0)), 3, 0.1, 5, 2) == Vector())
  }

  test("detectar paralelas: las copias parciales quedan en el ranking") {
    // Vocabulario grande y k = 4: las parejas al azar no comparten fragmentos,
    // así que solo las tres copias (i, 20 + i) superan el umbral.
    val c = corpusConCopias(20, 300, 400, 3, 0.9)
    val esperado = Set((0, 20), (1, 21), (2, 22))
    val rd = detectarDirectoPar(c, 4, 0.3, 10, 16)
    val ri = detectarConIndicePar(c, 4, 0.3, 10, 16)
    assert(rd.map(x => (x._1, x._2)).toSet == esperado)
    assert(ri.map(x => (x._1, x._2)).toSet == esperado)
  }

  test("detectar paralelas: las cuatro versiones coinciden en un corpus grande") {
    val c = corpusFijo(40, 120, 20)
    val directo = detectarDirecto(c, 3, 0.05, 15)
    assert(detectarConIndice(c, 3, 0.05, 15) == directo)
    assert(Vector(1, 10, 100, 5000).forall(corte =>
      detectarDirectoPar(c, 3, 0.05, 15, corte) == directo &&
        detectarConIndicePar(c, 3, 0.05, 15, corte) == directo))
  }


  // ------------------------------------- índice, ranking y soluciones completas

  val eps = 1e-9

  // Fragmentos y huellas armados a mano.
  val fa: Fragmento = Vector("a")
  val fb: Fragmento = Vector("b")
  val fc: Fragmento = Vector("c")

  // Con k = 2: J(x, y) = 1, J(x, z) = 0.2, J(x, w) = 0
  val x: Documento = ("x", Vector("u", "v", "w", "x"))
  val y: Documento = ("y", Vector("u", "v", "w", "x"))
  val z: Documento = ("z", Vector("u", "v", "y", "z"))
  val w: Documento = ("w", Vector("m", "n"))

  def posiciones(r: Vector[Medicion]): Vector[Pareja] = r.map(m => (m._1, m._2))

  // --- indiceInvertido ---

  test("indiceInvertido: sin huellas da índice vacío") {
    assert(indiceInvertido(Vector()) == Map.empty[Fragmento, Set[Int]])
  }

  test("indiceInvertido: un documento apunta a la posición 0") {
    assert(indiceInvertido(Vector(Set(fa, fb))) == Map(fa -> Set(0), fb -> Set(0)))
  }

  test("indiceInvertido: huellas disjuntas no mezclan documentos") {
    assert(indiceInvertido(Vector(Set(fa), Set(fb))) ==
      Map(fa -> Set(0), fb -> Set(1)))
  }

  test("indiceInvertido: un fragmento compartido junta las posiciones") {
    assert(indiceInvertido(Vector(Set(fa), Set(fb), Set(fa))) ==
      Map(fa -> Set(0, 2), fb -> Set(1)))
  }

  test("indiceInvertido: una huella vacía no corre las posiciones") {
    assert(indiceInvertido(Vector(Set[Fragmento](), Set(fa))) == Map(fa -> Set(1)))
  }

  // --- parejasCandidatas ---

  test("parejasCandidatas: índice vacío") {
    assert(parejasCandidatas(Map()) == Vector())
  }

  test("parejasCandidatas: sin fragmentos compartidos no hay parejas") {
    assert(parejasCandidatas(Map(fa -> Set(0), fb -> Set(1))) == Vector())
  }

  test("parejasCandidatas: tres documentos dan tres parejas con i < j") {
    assert(parejasCandidatas(Map(fa -> Set(2, 0, 1))) ==
      Vector((0, 1), (0, 2), (1, 2)))
  }

  test("parejasCandidatas: una pareja repetida aparece una vez") {
    assert(parejasCandidatas(Map(fa -> Set(0, 1), fb -> Set(0, 1))) ==
      Vector((0, 1)))
  }

  test("parejasCandidatas: la salida queda ordenada") {
    assert(parejasCandidatas(Map(fa -> Set(3, 4), fb -> Set(0, 2), fc -> Set(1, 2))) ==
      Vector((0, 2), (1, 2), (3, 4)))
  }

  // --- ranking ---

  test("ranking: sin mediciones") {
    assert(ranking(Vector(), 0.5, 3) == Vector())
  }

  test("ranking: el umbral es inclusivo") {
    assert(ranking(Vector((0, 1, 0.5), (0, 2, 0.49)), 0.5, 3) ==
      Vector((0, 1, 0.5)))
  }

  test("ranking: los empates se rompen por posición") {
    val ms = Vector((1, 2, 0.5), (0, 3, 0.5), (0, 1, 0.5))
    assert(posiciones(ranking(ms, 0.0, 3)) == Vector((0, 1), (0, 3), (1, 2)))
  }

  test("ranking: si nadie alcanza el umbral queda vacío") {
    assert(ranking(Vector((0, 1, 0.2)), 0.9, 3) == Vector())
  }

  test("ranking: trunca después de ordenar") {
    assert(ranking(Vector((0, 1, 0.1), (0, 2, 0.8)), 0.0, 1) ==
      Vector((0, 2, 0.8)))
  }

  // --- detectarDirecto ---

  test("detectarDirecto: documentos idénticos dan 1.0") {
    assert(detectarDirecto(Vector(x, y), 2, 0.1, 5) == Vector((0, 1, 1.0)))
  }

  test("detectarDirecto: documentos sin nada en común") {
    assert(detectarDirecto(Vector(x, w), 2, 0.1, 5) == Vector())
  }

  test("detectarDirecto: coincidencia parcial de 1 sobre 5") {
    val r = detectarDirecto(Vector(x, z), 2, 0.1, 5)
    assert(posiciones(r) == Vector((0, 1)) && math.abs(r.head._3 - 0.2) < eps)
  }

  test("detectarDirecto: ordena por similitud y luego por posición") {
    assert(posiciones(detectarDirecto(Vector(x, z, y), 2, 0.1, 5)) ==
      Vector((0, 2), (0, 1), (1, 2)))
  }

  test("detectarDirecto: con umbral 0 incluye parejas de similitud 0") {
    assert(detectarDirecto(Vector(x, w), 2, 0.0, 5) == Vector((0, 1, 0.0)))
  }

  // --- detectarConIndice ---

  test("detectarConIndice: documentos idénticos dan 1.0") {
    assert(detectarConIndice(Vector(x, y), 2, 0.1, 5) == Vector((0, 1, 1.0)))
  }

  test("detectarConIndice: sin nada en común no hay candidatas") {
    assert(detectarConIndice(Vector(x, w), 2, 0.1, 5) == Vector())
  }

  test("detectarConIndice: corpus vacío y de un documento") {
    assert(detectarConIndice(Vector(), 2, 0.1, 5) == Vector())
    assert(detectarConIndice(Vector(x), 2, 0.1, 5) == Vector())
  }

  test("detectarConIndice: coincide con la directa") {
    val c = Vector(x, z, y, w)
    assert(detectarConIndice(c, 2, 0.1, 5) == detectarDirecto(c, 2, 0.1, 5))
  }

  test("detectarConIndice: las copias parciales quedan de primeras") {
    val c = corpusConCopias(10, 200, 1000, 2, 0.8)
    assert(posiciones(detectarConIndice(c, 3, 0.3, 2)).toSet ==
      Set((0, 10), (1, 11)))
  }
}
