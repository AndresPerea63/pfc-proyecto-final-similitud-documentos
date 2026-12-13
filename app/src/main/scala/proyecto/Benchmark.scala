package proyecto

import org.scalameter._
import org.scalameter.picklers.Implicits._
import Similitud._
import SimilitudPar._

/**
 * Mediciones del informe de paralelización. Se corre con
 * `./gradlew run --args="bench"` y escribe las tablas en Markdown.
 */
object Benchmark {

  val k0 = 4
  val t0 = 500
  val v0 = 40
  val umbral = 0.05
  val tope = 20
  val corte0 = 128

  // Promedio de 7 corridas después de calentar la JVM.
  def ms(f: => Any): Double = {
    val medidas = (config(
      KeyValue(Key.exec.benchRuns -> 7),
      KeyValue(Key.verbose -> false)) withWarmer new Warmer.Default measure {
      f
    })
    medidas.value
  }

  def f1(x: Double): String = "%.1f".formatLocal(java.util.Locale.ROOT, x)

  def aceleracion(seq: Double, par: Double): String =
    f1((seq - par) / seq * 100)

  def fila(celdas: Seq[String]): Unit =
    println(celdas.mkString("| ", " | ", " |"))

  def tablaSupervivencia(): Unit = {
    println("\n### Fracción de parejas que sobreviven al índice (n = 100, t = 500)\n")
    fila(Seq("v", "k", "Totales", "Candidatas", "Supervivencia (%)"))
    fila(Seq("---", "---", "---", "---", "---"))
    for {
      v <- Seq(20, 40, 80)
      k <- Seq(2, 3, 4, 5)
    } yield {
      val c = corpusAlAzar(100, t0, v)
      val total = parejas(c.length).length
      val cand = parejasCandidatas(indiceInvertido(huellas(c, k))).length
      fila(Seq(v.toString, k.toString, total.toString, cand.toString,
        f1(cand * 100.0 / total)))
    }
  }

  def tablasPrincipales(): Unit = {
    val ns = Seq(50, 100, 200, 400)
    val corpus = ns.map(n => (n, corpusAlAzar(n, t0, v0)))

    println("\n### Tabla 1: directo secuencial contra paralelo\n")
    fila(Seq("Docs n", "Secuencial (ms)", "Paralela (ms)", "Aceleración (%)"))
    fila(Seq("---", "---", "---", "---"))
    corpus.map { case (n, c) =>
      val s = ms(detectarDirecto(c, k0, umbral, tope))
      val p = ms(detectarDirectoPar(c, k0, umbral, tope, corte0))
      fila(Seq(n.toString, f1(s), f1(p), aceleracion(s, p)))
    }

    println("\n### Tabla 2: directo contra índice, ambos secuenciales\n")
    fila(Seq("Docs n", "Parejas totales", "Candidatas", "Directo (ms)",
      "Con índice (ms)"))
    fila(Seq("---", "---", "---", "---", "---"))
    corpus.map { case (n, c) =>
      val cand = parejasCandidatas(indiceInvertido(huellas(c, k0))).length
      val d = ms(detectarDirecto(c, k0, umbral, tope))
      val i = ms(detectarConIndice(c, k0, umbral, tope))
      fila(Seq(n.toString, parejas(n).length.toString, cand.toString,
        f1(d), f1(i)))
    }

    println("\n### Tabla 3: con índice, secuencial contra paralela\n")
    fila(Seq("Docs n", "Con índice (ms)", "Con índice paralela (ms)",
      "Aceleración (%)"))
    fila(Seq("---", "---", "---", "---"))
    corpus.map { case (n, c) =>
      val s = ms(detectarConIndice(c, k0, umbral, tope))
      val p = ms(detectarConIndicePar(c, k0, umbral, tope, corte0))
      fila(Seq(n.toString, f1(s), f1(p), aceleracion(s, p)))
    }
  }

  def tablasPorEtapa(): Unit = {
    println("\n### Tiempo por función, secuencial contra paralela (n = 400)\n")
    val c = corpusAlAzar(400, t0, v0)
    val hs = huellas(c, k0)
    val ps = parejas(c.length)
    fila(Seq("Función", "Secuencial (ms)", "Paralela (ms)"))
    fila(Seq("---", "---", "---"))
    fila(Seq("huellas", f1(ms(huellas(c, k0))), f1(ms(huellasPar(c, k0)))))
    fila(Seq("similitudes (todas)", f1(ms(similitudes(hs, ps))),
      f1(ms(similitudesPar(hs, ps, corte0)))))
    fila(Seq("indiceInvertido", f1(ms(indiceInvertido(hs))),
      f1(ms(indiceInvertidoPar(hs)))))
  }

  // Para la ley de Amdahl: cuánto pesa cada etapa de detectarConIndice.
  def etapasConIndice(): Unit = {
    println("\n### Etapas de detectarConIndice, secuencial (n = 400)\n")
    val c = corpusAlAzar(400, t0, v0)
    val hs = huellas(c, k0)
    val idx = indiceInvertido(hs)
    val cand = parejasCandidatas(idx)
    val ss = similitudes(hs, cand)
    val e = Seq(
      ("huellas", ms(huellas(c, k0))),
      ("indiceInvertido", ms(indiceInvertido(hs))),
      ("parejasCandidatas", ms(parejasCandidatas(idx))),
      ("similitudes (candidatas)", ms(similitudes(hs, cand))),
      ("ranking", ms(ranking(ss, umbral, tope))))
    val total = e.map(_._2).sum
    fila(Seq("Etapa", "Tiempo (ms)", "Fracción (%)"))
    fila(Seq("---", "---", "---"))
    e.map { case (nombre, t) =>
      fila(Seq(nombre, f1(t), f1(t * 100 / total)))
    }
    println(s"\nSuma de las etapas: ${f1(total)} ms")
  }

  def curvaCorte(): Unit = {
    println("\n### Curva del corte (n = 200, solución directa paralela)\n")
    val c = corpusAlAzar(200, t0, v0)
    val s = ms(detectarDirecto(c, k0, umbral, tope))
    println(s"Secuencial: ${f1(s)} ms\n")
    fila(Seq("Corte", "Paralela (ms)", "Aceleración (%)"))
    fila(Seq("---", "---", "---"))
    Seq(8, 32, 128, 512, 2048, 8192).map { corte =>
      val p = ms(detectarDirectoPar(c, k0, umbral, tope, corte))
      fila(Seq(corte.toString, f1(p), aceleracion(s, p)))
    }
  }

  def main(args: Array[String]): Unit = {
    println(s"Núcleos: ${Runtime.getRuntime.availableProcessors()}")
    println(s"JVM: ${System.getProperty("java.version")}")
    println(s"Parámetros: t = $t0, v = $v0, k = $k0, umbral = $umbral, corte = $corte0")
    tablaSupervivencia()
    tablasPrincipales()
    tablasPorEtapa()
    etapasConIndice()
    curvaCorte()
  }
}
