package io.github.vanoofiahkahi.remindplus

import org.junit.Test
import java.io.File

/** Bandingkan hasil pembaca PDF Kotlin dengan versi web (jalankan dengan -Dpdfdir=…). */
class PdfSchedTest {
    private fun f(m: Int) = String.format("%02d:%02d", m / 60, m % 60)
    @Test fun dump() {
        val dir = System.getProperty("pdfdir") ?: System.getenv("PDFDIR") ?: return
        val out = StringBuilder()
        for ((file, k) in listOf("s.pdf" to "Y9", "n.pdf" to "Y9", "n.pdf" to "Y10", "a.pdf" to "Y9", "s.pdf" to "7A")) {
            val p = File(dir, file); if (!p.exists()) continue
            val r = PdfSched.read(p.readBytes(), k)
            out.append("== $file $k classes=${r.classes} dates=${r.dates.toSortedMap()} exam=${r.exam}\n")
            r.days.toSortedMap().forEach { (d, cs) -> out.append("$d: " + cs.joinToString(" | ") { f(it.a) + "-" + f(it.z) + " " + it.text.take(28) } + "\n") }
        }
        File(dir, "kotlin_out.txt").writeText(out.toString())
    }
}
