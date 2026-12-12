package io.github.vanoofiahkahi.remindplus

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.zip.Inflater
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pembaca PDF jadwal sekolah, berjalan di perangkat (port dari js/pdfsched.js — hasilnya harus sama persis).
 * Membaca teks (huruf CID + ToUnicode), posisi tiap potongan teks, dan garis tabel, lalu menyusun blok jam untuk satu kelas.
 */
object PdfSched {
    class Run(var x: Double, var x2: Double, val y: Double, var t: String, val fs: Double, var join: Boolean = false)
    class Page(val runs: List<Run>, val rects: List<DoubleArray>)
    class Cell(val a: Int, val z: Int, val text: String)
    class Result(val days: Map<Int, List<Cell>>, val dates: Map<Int, String>, val exam: Boolean, val classes: List<String>)
    private class Font(val map: Map<Int, String>, val widths: Map<Int, Double>, val dw: Double, val two: Boolean)

    private fun inflate(b: ByteArray): ByteArray {
        for (nowrap in listOf(false, true)) {
            try {
                val inf = Inflater(nowrap); inf.setInput(b)
                val out = ByteArrayOutputStream(); val buf = ByteArray(65536)
                var guard = 0
                while (!inf.finished() && guard++ < 100000) {
                    val n = inf.inflate(buf)
                    if (n == 0) { if (inf.needsInput() || inf.needsDictionary()) break }
                    out.write(buf, 0, n)
                }
                inf.end()
                if (out.size() > 0) return out.toByteArray()
            } catch (_: Exception) {}
        }
        throw Exception("Bagian PDF tidak bisa dibuka")
    }

    private class Doc(val u8: ByteArray) {
        val src = String(u8, Charsets.ISO_8859_1)
        val objs = HashMap<Int, IntArray>() // n → [at, end]
        val pages = mutableListOf<Int>()
        private val fontCache = HashMap<Int, Font>()
        init {
            if (!Regex("^%PDF-").containsMatchIn(src.take(1024).replace(Regex("^[^%]*"), ""))) throw Exception("File ini bukan PDF")
            Regex("(\\d+)\\s+0\\s+obj\\b").findAll(src).forEach { m ->
                val at = m.range.last + 1; val end = src.indexOf("endobj", at)
                if (end > 0) objs[m.groupValues[1].toInt()] = intArrayOf(at, end)
            }
            val trailer = Regex("trailer[\\s\\S]*$").find(src)?.value ?: ""
            val root = ref(trailer, "Root") ?: objs.keys.find { Regex("/Type\\s*/Catalog").containsMatchIn(dict(it)) }
            if (root != null) walk(ref(dict(root), "Pages"))
        }
        fun dict(n: Int?): String { val o = objs[n ?: -1] ?: return ""; return src.substring(o[0], o[1]) }
        fun ref(s: String, key: String): Int? = Regex("/$key\\s+(\\d+)\\s+0\\s+R").find(s)?.groupValues?.get(1)?.toInt()
        private fun walk(n: Int?) {
            if (n == null) return
            val b = dict(n)
            if (Regex("/Type\\s*/Pages\\b").containsMatchIn(b)) Regex("/Kids\\s*\\[([^\\]]*)\\]").find(b)?.let { k -> Regex("(\\d+)\\s+0\\s+R").findAll(k.groupValues[1]).forEach { walk(it.groupValues[1].toInt()) } }
            else if (Regex("/Type\\s*/Page\\b").containsMatchIn(b)) pages.add(n)
        }
        fun stream(n: Int): String {
            val o = objs[n] ?: return ""
            val body = src.substring(o[0], o[1])
            val sIdx = body.indexOf("stream"); if (sIdx < 0) return ""
            var a = o[0] + sIdx + 6; if (src.getOrNull(a) == '\r') a++; if (src.getOrNull(a) == '\n') a++
            var b = src.indexOf("endstream", a); while (b > a && (src[b - 1] == '\n' || src[b - 1] == '\r')) b--
            var data = u8.copyOfRange(a, max(a, b))
            val head = body.substring(0, sIdx)
            if (head.contains("/FlateDecode")) data = inflate(data) else if (head.contains("/Filter")) throw Exception("Format kompresi PDF ini belum didukung")
            return String(data, Charsets.ISO_8859_1)
        }
        fun font(n: Int): Font {
            fontCache[n]?.let { return it }
            val b = dict(n)
            val map = HashMap<Int, String>()
            ref(b, "ToUnicode")?.let { tu ->
                val t = stream(tu)
                fun hex(h: String): String { val sb = StringBuilder(); var i = 0; while (i + 4 <= h.length) { sb.append(h.substring(i, i + 4).toInt(16).toChar()); i += 4 }; return sb.toString() }
                Regex("beginbfchar([\\s\\S]*?)endbfchar").findAll(t).forEach { blk -> Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>").findAll(blk.value).forEach { r -> map[r.groupValues[1].toInt(16)] = hex(r.groupValues[2].padStart(4, '0')) } }
                Regex("beginbfrange([\\s\\S]*?)endbfrange").findAll(t).forEach { blk -> Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>").findAll(blk.value).forEach { r ->
                    val a = r.groupValues[1].toInt(16); val z = r.groupValues[2].toInt(16); val s = r.groupValues[3].toInt(16)
                    var k = a; while (k <= z && k - a < 5000) { map[k] = (s + k - a).toChar().toString(); k++ } } }
            }
            val widths = HashMap<Int, Double>(); var dw = 1000.0
            var dd = Regex("/DescendantFonts\\s*\\[([\\s\\S]*?)\\]\\s*(/|>>)").find(b)?.groupValues?.get(1) ?: ""
            Regex("^\\s*(\\d+)\\s+0\\s+R").find(dd)?.let { dd = dict(it.groupValues[1].toInt()) }
            Regex("/DW\\s+(\\d+)").find(dd)?.let { dw = it.groupValues[1].toDouble() }
            val wref = Regex("/W\\s+(\\d+)\\s+0\\s+R").find(dd); val winl = Regex("/W\\s*\\[([\\s\\S]*?)\\]\\s*(/|>>)").find(dd)
            val wsrc = if (wref != null) dict(wref.groupValues[1].toInt()).replace(Regex("^[^\\[]*\\["), "").replace(Regex("\\][^\\]]*$"), "") else winl?.groupValues?.get(1)
            if (wsrc != null) {
                val toks = Regex("\\[|\\]|-?\\d*\\.?\\d+").findAll(wsrc).map { it.value }.toList(); var i = 0
                while (i < toks.size) {
                    val c1 = toks[i++].toDoubleOrNull()?.toInt() ?: break
                    if (toks.getOrNull(i) == "[") { i++; var c = c1; while (i < toks.size && toks[i] != "]") widths[c++] = toks[i++].toDouble(); i++ }
                    else { val c2 = toks.getOrNull(i++)?.toDoubleOrNull()?.toInt() ?: break; val w = toks.getOrNull(i++)?.toDoubleOrNull() ?: break; var c = c1; while (c <= c2 && c - c1 < 5000) { widths[c] = w; c++ } }
                }
            }
            return Font(map, widths, dw, Regex("Identity-H|Type0").containsMatchIn(b)).also { fontCache[n] = it }
        }
    }

    private val TOK = Regex("\\[(?:<[^>]*>|\\((?:\\\\.|[^\\\\)])*\\)|[^\\]])*\\]|<[0-9A-Fa-f\\s]*>|\\((?:\\\\.|[^\\\\)])*\\)|/[^\\s/\\[\\]<>()]+|-?\\d*\\.?\\d+|[A-Za-z'\"*]+")
    private val TJPART = Regex("<[^>]*>|\\((?:\\\\.|[^\\\\)])*\\)|-?\\d*\\.?\\d+")

    private fun readPage(doc: Doc, pn: Int): Page {
        val pb = doc.dict(pn)
        var contents = listOf<Int>()
        val cArr = Regex("/Contents\\s*\\[([^\\]]*)\\]").find(pb); val cOne = Regex("/Contents\\s+(\\d+)\\s+0\\s+R").find(pb)
        val refs = { s: String -> Regex("(\\d+)\\s+0\\s+R").findAll(s).map { it.groupValues[1].toInt() }.toList() }
        if (cArr != null) contents = refs(cArr.groupValues[1])
        else if (cOne != null) {
            val arr = Regex("^\\s*\\[([^\\]]*)\\]\\s*$").find(doc.dict(cOne.groupValues[1].toInt()))
            contents = if (arr != null) refs(arr.groupValues[1]) else listOf(cOne.groupValues[1].toInt())
        }
        var res = pb; Regex("/Resources\\s+(\\d+)\\s+0\\s+R").find(pb)?.let { res = doc.dict(it.groupValues[1].toInt()) }
        val fonts = HashMap<String, Font>()
        Regex("/Font\\s*<<([\\s\\S]*?)>>").find(res)?.let { fd -> Regex("/([^\\s/]+)\\s+(\\d+)\\s+0\\s+R").findAll(fd.groupValues[1]).forEach { fonts[it.groupValues[1]] = doc.font(it.groupValues[2].toInt()) } }
        val t = StringBuilder(); for (c in contents) t.append(doc.stream(c)).append('\n')
        val toks = TOK.findAll(t).map { it.value }.toList()
        val runs = mutableListOf<Run>(); val rects = mutableListOf<DoubleArray>()
        val mbR = Regex("/MediaBox\\s*\\[\\s*(-?[\\d.]+)\\s+(-?[\\d.]+)\\s+(-?[\\d.]+)\\s+(-?[\\d.]+)")
        val mb = mbR.find(pb) ?: mbR.find(doc.dict(doc.ref(pb, "Parent")))
        val PH = mb?.groupValues?.get(4)?.toDouble() ?: 792.0; val K = 0.75
        fun mul(m: DoubleArray, n: DoubleArray) = doubleArrayOf(m[0] * n[0] + m[1] * n[2], m[0] * n[1] + m[1] * n[3], m[2] * n[0] + m[3] * n[2], m[2] * n[1] + m[3] * n[3], m[4] * n[0] + m[5] * n[2] + n[4], m[4] * n[1] + m[5] * n[3] + n[5])
        fun pt(m: DoubleArray, x: Double, y: Double) = doubleArrayOf((x * m[0] + y * m[2] + m[4]) / K, (PH - (x * m[1] + y * m[3] + m[5])) / K)
        var ctm = doubleArrayOf(1.0, 0.0, 0.0, 1.0, 0.0, 0.0); val gstack = ArrayDeque<DoubleArray>()
        var st = mutableListOf<String>(); var sub = mutableListOf<DoubleArray>(); var cur = mutableListOf<List<DoubleArray>>()
        var f: Font? = null; var fs = 10.0; var tm = doubleArrayOf(1.0, 0.0, 0.0, 1.0, 0.0, 0.0); var lm = tm; var lastShow: Run? = null
        fun flushPath(fill: Boolean, stroke: Boolean) {
            if (sub.isNotEmpty()) { cur.add(sub); sub = mutableListOf() }
            if (stroke) cur.forEach { sp -> for (i in 1 until sp.size) { val a = pt(ctm, sp[i - 1][0], sp[i - 1][1]); val b = pt(ctm, sp[i][0], sp[i][1]); rects.add(doubleArrayOf(min(a[0], b[0]), min(a[1], b[1]), max(a[0], b[0]), max(a[1], b[1]))) } }
            if (fill) cur.forEach { sp -> val ps = sp.map { pt(ctm, it[0], it[1]) }; rects.add(doubleArrayOf(ps.minOf { it[0] }, ps.minOf { it[1] }, ps.maxOf { it[0] }, ps.maxOf { it[1] })) }
            cur = mutableListOf()
        }
        fun show(items: List<Any>) {
            val font = f ?: Font(emptyMap(), emptyMap(), 1000.0, true)
            val M = mul(tm, ctm); val efs = fs * hypot(M[2], M[3]) / K
            var x = 0.0; var segX = 0.0; val seg = StringBuilder()
            fun end() {
                if (seg.isBlank()) return
                val a = pt(M, segX, 0.0); val b = pt(M, x, 0.0)
                val r = Run(min(a[0], b[0]), max(a[0], b[0]), a[1], seg.toString(), efs)
                val L = if (lastShow != null && runs.lastOrNull() === lastShow) lastShow else null
                if (L != null && abs(L.y - r.y) < 0.3 * efs && r.x >= L.x2 - 0.3 * efs && r.x - L.x2 < 0.8 * efs) r.join = true
                runs.add(r); lastShow = r
            }
            for (it in items) {
                if (it is Double) { val d = -it / 1000 * fs; if (it < -800) { end(); x += d; segX = x; seg.setLength(0) } else x += d; continue }
                val s = it as String
                if (s.startsWith("<")) {
                    val h = s.substring(1, s.length - 1).replace(Regex("\\s+"), ""); val step = if (font.two) 4 else 2
                    var i = 0
                    while (i + step <= h.length) { val code = h.substring(i, i + step).toIntOrNull(16) ?: 0; seg.append(font.map[code] ?: code.toChar().toString()); x += (font.widths[code] ?: font.dw) / 1000 * fs; i += step }
                } else if (s.startsWith("(")) {
                    val str = s.substring(1, s.length - 1).replace(Regex("\\\\([\\\\()])"), "$1")
                    for (ch in str) { val code = ch.code; seg.append(font.map[code] ?: ch.toString()); x += (font.widths[code] ?: 500.0) / 1000 * fs }
                }
            }
            if (seg.isNotBlank()) end()
            tm = doubleArrayOf(tm[0], tm[1], tm[2], tm[3], x * tm[0] + tm[4], x * tm[1] + tm[5])
        }
        for (tk in toks) {
            val c0 = tk[0]
            if (c0 == '[' || c0 == '<' || c0 == '(' || c0 == '/' || c0 == '-' || c0 == '.' || c0.isDigit()) { st.add(tk); continue }
            fun n(i: Int) = st.getOrNull(st.size - i)?.toDoubleOrNull() ?: 0.0
            when (tk) {
                "q" -> gstack.addLast(ctm)
                "Q" -> if (gstack.isNotEmpty()) ctm = gstack.removeLast()
                "cm" -> ctm = mul(doubleArrayOf(n(6), n(5), n(4), n(3), n(2), n(1)), ctm)
                "m" -> { if (sub.isNotEmpty()) cur.add(sub); sub = mutableListOf(doubleArrayOf(n(2), n(1))) }
                "l" -> sub.add(doubleArrayOf(n(2), n(1)))
                "re" -> { val x = n(4); val y = n(3); val w = n(2); val h = n(1); if (sub.isNotEmpty()) cur.add(sub); cur.add(listOf(doubleArrayOf(x, y), doubleArrayOf(x + w, y + h))); sub = mutableListOf() }
                "h" -> if (sub.isNotEmpty()) { cur.add(sub); sub = mutableListOf() }
                "f", "f*", "F", "B", "B*" -> flushPath(true, false)
                "S", "s" -> flushPath(false, true)
                "n" -> flushPath(false, false)
                "BT" -> { tm = doubleArrayOf(1.0, 0.0, 0.0, 1.0, 0.0, 0.0); lm = tm }
                "Tf" -> { f = fonts[(st.getOrNull(st.size - 2) ?: "").drop(1)]; fs = abs(n(1)).takeIf { it > 0 } ?: fs }
                "Tm" -> { tm = doubleArrayOf(n(6), n(5), n(4), n(3), n(2), n(1)); lm = tm }
                "Td", "TD" -> { lm = mul(doubleArrayOf(1.0, 0.0, 0.0, 1.0, n(2), n(1)), lm); tm = lm }
                "TJ" -> { val a = st.lastOrNull() ?: "[]"; show(TJPART.findAll(a.substring(1, max(1, a.length - 1))).map { p -> if (p.value.startsWith("<") || p.value.startsWith("(")) p.value else p.value.toDouble() }.toList()) }
                "Tj", "'" -> show(listOf(st.lastOrNull() ?: ""))
            }
            st = mutableListOf()
        }
        val vl = rects.filter { it[2] - it[0] < 1.6 && it[3] - it[1] > 1 }
        val out = mutableListOf<Run>()
        for (r in runs) {
            val L = out.lastOrNull()
            if (r.join && L != null && vl.none { q -> q[0] >= L.x2 - 0.25 * r.fs && q[2] <= r.x + 0.25 * r.fs && q[1] < r.y && q[3] > r.y - 0.5 * r.fs }) {
                L.t += (if (r.x - L.x2 > 0.12 * r.fs && !L.t.endsWith(" ") && !L.t.last().isWhitespace()) " " else "") + r.t; L.x2 = r.x2
            } else { r.join = false; out.add(r) }
        }
        return Page(out, rects)
    }

    /* ---------- susun jadwal satu kelas ---------- */
    private val DAYS = listOf("monday|senin", "tuesday|selasa", "wednesday|rabu", "thursday|kamis", "friday|jumat|jum'at", "saturday|sabtu").map { Regex("^($it)\\b", RegexOption.IGNORE_CASE) }
    private fun isDay(t: String) = DAYS.any { it.containsMatchIn(t) } && (t.length <= 9 || Regex("^[a-z']+\\s*,", RegexOption.IGNORE_CASE).containsMatchIn(t))
    private val MON = listOf("jan", "feb", "mar", "apr", "ma[yi]", "jun", "jul", "a[uv]g", "sep", "o[ck]t", "nov", "de[cs]")
    private fun dateOf(t: String): String? {
        val m = Regex("(\\d{1,2})\\s+([a-z]+)\\s+(\\d{4})", RegexOption.IGNORE_CASE).find(t) ?: return null
        val mi = MON.indexOfFirst { Regex("^$it", RegexOption.IGNORE_CASE).containsMatchIn(m.groupValues[2]) }; if (mi < 0) return null
        return m.groupValues[3] + "-" + p2(mi + 1) + "-" + p2(m.groupValues[1].toInt())
    }
    private fun canon(t: String) = t.uppercase().replace(Regex("^YEAR\\s*(\\d{1,2})$"), "Y$1")
    private val TIME = Regex("^(\\d{1,2})[.:](\\d{2})\\s*[-–]\\s*(\\d{1,2})[.:](\\d{2})$")
    private fun norm(s: String) = s.replace(Regex("\\s+"), " ").trim()
    private fun cx(r: Run) = (r.x + r.x2) / 2
    private class TRow(val y: Double, val a: Int, val z: Int)

    private fun schedule(pages: List<Page>, kelas: String): Result {
        val want = norm(kelas).uppercase().replace(Regex("^YEAR\\s*"), "Y")
        val days = HashMap<Int, List<Cell>>(); val dates = HashMap<Int, String>(); val classes = LinkedHashSet<String>()
        for (pg in pages) {
            val runs = pg.runs.map { Run(it.x, it.x2, it.y, norm(it.t), it.fs) }.filter { it.t.isNotEmpty() }
            val subs = runs.filter { Regex("^\\d{1,2}[A-Z]$").matches(it.t) }.map { it.t.replace(Regex("\\D"), "") }.toSet()
            runs.forEach { r ->
                if (Regex("^(Y\\d{1,2}|\\d{1,2}[A-Z])$").matches(r.t)) classes.add(r.t)
                else if (Regex("^year\\s*\\d{1,2}$", RegexOption.IGNORE_CASE).matches(r.t) && !subs.contains(r.t.replace(Regex("\\D"), ""))) classes.add(canon(r.t))
            }
            var heads = runs.filter { it.t.uppercase() == want }
            if (heads.isEmpty()) heads = runs.filter { canon(it.t) == want }
            heads = heads.sortedBy { it.y }
            heads.forEachIndexed { hi, H ->
                val dayRun = runs.filter { it.y < H.y && H.y - it.y < 80 && isDay(it.t) }.minByOrNull { (H.y - it.y) + abs(cx(it) - cx(H)) / 20 } ?: return@forEachIndexed
                val di = DAYS.indexOfFirst { it.containsMatchIn(dayRun.t) }
                val row = runs.filter { abs(it.y - H.y) < 3 && it !== H }
                val L = row.filter { it.x2 <= H.x + 1 }.maxByOrNull { it.x2 }
                val R = row.filter { it.x >= H.x2 - 1 }.minByOrNull { it.x }
                var colL = L?.let { it.x2 + 1 } ?: (H.x - 60); val colR = R?.let { it.x - 1 } ?: (H.x2 + 60)
                val mid = cx(H)
                val yEnd = heads.getOrNull(hi + 1)?.let { it.y - 20 } ?: Double.POSITIVE_INFINITY
                val tAll = runs.filter { TIME.matches(it.t) && it.y > H.y && it.y < yEnd && cx(it) < mid }
                val tx0 = tAll.maxOfOrNull { cx(it) } ?: Double.NEGATIVE_INFINITY
                val tCol = tAll.filter { abs(cx(it) - tx0) < max(6.0, it.fs * 2) }
                if (tCol.isNotEmpty()) colL = max(colL, tCol.maxOf { it.x2 } + 1)
                val times = tCol.map { val m = TIME.find(it.t)!!.groupValues; TRow(it.y, m[1].toInt() * 60 + m[2].toInt(), m[3].toInt() * 60 + m[4].toInt()) }.sortedBy { it.y }
                val tr = mutableListOf<TRow>(); times.forEach { t -> if (tr.isEmpty() || t.y - tr.last().y > 2) tr.add(t) }
                if (tr.isEmpty()) return@forEachIndexed
                val lines = pg.rects.filter { q -> q[3] - q[1] < 1.6 && q[2] - q[0] > 8 && q[0] < mid && q[2] > mid && q[1] > H.y && q[1] < yEnd }.map { (it[1] + it[3]) / 2 }.sorted()
                val bl = mutableListOf<Double>(); lines.forEach { y -> if (bl.isEmpty() || y - bl.last() > 1.5) bl.add(y) }
                if (bl.isEmpty() || bl[0] > tr[0].y - 1) bl.add(0, min(H.y + 1, tr[0].y - 1))
                val lastY = tr.last().y + 6
                if (bl.isEmpty() || bl.last() < lastY) bl.add(lastY)
                val vlines = pg.rects.filter { it[2] - it[0] < 1.6 && it[3] - it[1] > 3 }
                val vx = vlines.filter { it[1] < (if (yEnd.isFinite()) yEnd else 1e9) && it[3] > tr[0].y - 6 }.map { (it[0] + it[2]) / 2 }
                val vL = vx.filter { it < mid - 2 }.maxOrNull() ?: Double.NEGATIVE_INFINITY
                val vR = vx.filter { it > mid + 2 }.minOrNull() ?: Double.POSITIVE_INFINITY
                val cL = if (vL.isFinite() && vL > colL - 12) vL else colL
                val cR = if (vR.isFinite() && vR < colR + 40) vR else colR
                fun textIn(y0: Double, y1: Double) = runs.filter { it.y > y0 && it.y <= y1 + 0.5 && cx(it) > cL && cx(it) < cR && !TIME.matches(it.t) && it !== H }
                    .sortedWith(compareBy<Run> { it.y }.thenBy { it.x }).joinToString(" ") { it.t }
                fun blocked(xa: Double, xb: Double, y: Double) = vlines.any { it[0] > min(xa, xb) && it[2] < max(xa, xb) && it[1] < y && it[3] > y - 3 }
                fun mergedText(y0: Double, y1: Double) = runs.filter { it.y > y0 && it.y <= y1 + 0.5 && (cx(it) <= cL || cx(it) >= cR) && !TIME.matches(it.t) && !Regex("^\\d{1,2}$").matches(it.t) && !blocked(mid, cx(it), it.y) }
                    .sortedWith(compareBy<Run> { it.y }.thenBy { it.x }).joinToString(" ") { it.t }
                val cells = mutableListOf<Cell>()
                for (i in 0 until bl.size - 1) {
                    val y0 = bl[i]; val y1 = bl[i + 1]
                    val rows = tr.filter { it.y > y0 && it.y <= y1 + 0.5 }
                    if (rows.isEmpty()) continue
                    cells.add(Cell(rows.first().a, rows.last().z, norm(textIn(y0, y1).ifEmpty { mergedText(y0, y1) })))
                }
                if (cells.isNotEmpty()) { days[di] = cells; dateOf(dayRun.t)?.let { dates[di] = it } }
            }
        }
        val ex = Regex("\\b(assessment|asas|asts|ujian|exams?|examination|sumatif|PAS|PAT|UTS|UAS|STS|SAS)\\b", RegexOption.IGNORE_CASE)
        val exam = pages.any { pg -> pg.runs.any { ex.containsMatchIn(it.t) && it.t.length < 90 } }
        return Result(days, dates, exam, classes.sortedWith { a, b -> natCmp(a, b) })
    }
    fun natCmp(a: String, b: String): Int {
        val ra = Regex("(\\d+)|(\\D+)").findAll(a).map { it.value }.toList(); val rb = Regex("(\\d+)|(\\D+)").findAll(b).map { it.value }.toList()
        for (i in 0 until min(ra.size, rb.size)) {
            val x = ra[i]; val y = rb[i]
            val c = if (x[0].isDigit() && y[0].isDigit()) x.toLong().compareTo(y.toLong()) else x.compareTo(y, true)
            if (c != 0) return c
        }
        return ra.size - rb.size
    }

    fun read(bytes: ByteArray, kelas: String): Result {
        val doc = Doc(bytes)
        if (doc.pages.isEmpty()) throw Exception("PDF tidak berisi halaman")
        return schedule(doc.pages.map { readPage(doc, it) }, kelas)
    }
}

/* ================= Hasil baca → data impor (sama dengan pdfToData di web) ================= */
fun subjKey(s: String) = s.lowercase().replace(Regex("[^a-z0-9]"), "")
fun lev(a: String, b: String): Int {
    if (abs(a.length - b.length) > 3) return 9
    val d = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) d[i][0] = i; for (j in 0..b.length) d[0][j] = j
    for (i in 1..a.length) for (j in 1..b.length) d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
    return d[a.length][b.length]
}
fun matchSubj(name: String): Subj? {
    val k = subjKey(name); if (k.isEmpty()) return null
    val all = subjs()
    return all.find { subjKey(it.n) == k } ?: (if (k.length >= 7) all.find { lev(subjKey(it.n), k) <= 2 } else null)
}

fun pdfToData(res: PdfSched.Result, kelas: String, wk: Int, weeks: Int): JSONObject {
    val BRK = Regex("\\b(break|istirahat|lunch|makan|dzuhur|zuhur|prayer|sholat|shalat)\\b", RegexOption.IGNORE_CASE)
    val ACT = Regex("\\b(ceremony|assembly|exercise|activity|upacara|senam|chat ?time|preparation|persiapan|registrasi|registration)\\b", RegexOption.IGNORE_CASE)
    val sj = mutableListOf<JSONArray>(); val idx = HashMap<String, Int>()
    val nSubj = subjs().size
    fun si(n: String, t: String, ex: Subj?): Int {
        val k = subjKey(n)
        val have = idx[k]
        if (have == null) { idx[k] = sj.size; sj.add(jarr(listOf(n, if (ex != null && ex.t.isNotEmpty()) ex.t else t, ex?.h ?: ((nSubj + sj.size) * 47 % 360)))); return sj.size - 1 }
        if (t.isNotEmpty() && sj[have].optString(1).isEmpty()) sj[have].put(1, t)
        return have
    }
    fun label(s: String) = if (s.length > 40) s.take(39).trim() + "…" else s
    val pattern = HashMap<Int, Pair<String, MutableList<JSONArray>>>(); val starts = HashMap<Int, MutableList<Pair<Int, Int>>>()
    val tm = ttMin
    for ((di, cells) in res.days) {
        val st = mutableListOf<Pair<Int, Int>>().also { starts[di] = it }
        if (cells.isEmpty()) continue
        val items = mutableListOf<JSONArray>(); var cur = cells[0].a
        fun stretch(gap: Int) {
            val last = items.lastOrNull()
            if (last == null) { items.add(jarr(listOf(-1, gap, ""))); return }
            if (last.getInt(0) == -1) { last.put(1, last.getInt(1) + gap); return }
            val mins = (if (last.length() > 2) last.getInt(2) else last.getInt(1) * tm) + gap; val n = max(1, (mins.toDouble() / tm).roundToInt())
            while (last.length() > 2) last.remove(2)
            last.put(1, n); if (mins != n * tm) last.put(2, mins)
        }
        for (c in cells) {
            if (c.z <= cur) continue
            if (c.a > cur) stretch(c.a - cur)
            val a = max(c.a, cur); val dur = c.z - a; val text = c.text.trim()
            val m = Regex("^(.*?)\\s*\\(([^()]*)\\)\\s*$").find(text)
            val name = (m?.groupValues?.get(1) ?: text).trim(); val teacher = m?.groupValues?.get(2)?.trim() ?: ""
            val ex = matchSubj(name)
            if (text.isNotEmpty() && (ex != null || (!BRK.containsMatchIn(text) && !ACT.containsMatchIn(text)))) {
                val id = si(ex?.n ?: name.take(80), teacher.take(120), ex)
                val n = max(1, (dur.toDouble() / tm).roundToInt()); val odd = dur != n * tm
                val last = items.lastOrNull()
                if (!(last != null && last.getInt(0) == id)) st.add(id to a)
                if (last != null && last.getInt(0) == id) {
                    val lm = if (last.length() > 2) last.getInt(2) else last.getInt(1) * tm
                    val hadMin = last.length() > 2
                    last.put(1, last.getInt(1) + n)
                    if (odd || hadMin) last.put(2, lm + dur)
                } else items.add(if (odd) jarr(listOf(id, n, dur)) else jarr(listOf(id, n)))
            } else if (text.isEmpty()) stretch(dur)
            else {
                val last = items.lastOrNull()
                if (last != null && last.getInt(0) == -1 && last.optString(2) == label(text)) last.put(1, last.getInt(1) + dur)
                else items.add(jarr(listOf(-1, dur, label(text))))
            }
            cur = c.z
        }
        pattern[di] = rawMin(cells[0].a) to items
    }
    val d = JSONArray(); val e = JSONArray()
    val dated = pattern.isNotEmpty() && pattern.keys.all { Regex("^\\d{4}-\\d\\d-\\d\\d$").matches(res.dates[it] ?: "") }
    if (dated) {
        pattern.keys.sortedBy { res.dates[it] }.forEach { di ->
            val date = res.dates[di]!!
            d.put(jarr(listOf(date, pattern[di]!!.first, jarr(pattern[di]!!.second))))
            if (res.exam) starts[di]?.forEach { (id, a) -> e.put(jarr(listOf(sj[id].getString(0), date, rawMin(a)))) }
        }
    } else {
        val first = weekOf(addDays(weekOf(ttDefaultDate())[0], wk * 7))[0]
        for (w in 0 until weeks) weekOf(addDays(first, w * 7)).forEachIndexed { di, date -> pattern[di]?.let { d.put(jarr(listOf(date, it.first, jarr(it.second.map { x -> JSONArray(x.toString()) })))) } }
    }
    return JSONObject().put("v", 1).put("by", "PDF · $kelas").put("m", tm).put("s", jarr(sj)).put("d", d).put("e", e).put("dated", dated)
        .put("title", tx(if (res.exam && dated) "Hasil baca jadwal ujian" else "Hasil baca PDF"))
}

/* ================= Google Gemini (format PDF lain, kunci API milik pengguna) ================= */
class GeminiErr(msg: String, val retry: Boolean) : Exception(msg)
object Gemini {
    private val MODELS = listOf("gemini-flash-latest", "gemini-flash-lite-latest")
    private val HARI_EN = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    private fun call(model: String, key: String, body: JSONObject, ms: Int): JSONObject {
        val h = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection
        try {
            h.requestMethod = "POST"; h.connectTimeout = 15000; h.readTimeout = ms; h.doOutput = true
            h.setRequestProperty("Content-Type", "application/json"); h.setRequestProperty("x-goog-api-key", key)
            h.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = h.responseCode
            val j = try { JSONObject((if (code in 200..299) h.inputStream else h.errorStream).bufferedReader().use { it.readText() }) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) {
                val msg = j.optJSONObject("error")?.s("message") ?: ""
                if (code == 400 && Regex("api key", RegexOption.IGNORE_CASE).containsMatchIn(msg)) throw GeminiErr("Kunci Gemini ditolak. Periksa lagi kuncinya.", false)
                if (code == 429) throw GeminiErr("Kuota Gemini habis atau terlalu banyak permintaan. Tunggu sebentar lalu coba lagi.", true)
                if (code >= 500) throw GeminiErr("Server Gemini sedang sibuk. Coba lagi sebentar lagi.", true)
                throw GeminiErr("Gemini error $code" + if (msg.isNotEmpty()) ": $msg" else "", false)
            }
            val c = j.optJSONArray("candidates")?.optJSONObject(0)
            val text = c?.optJSONObject("content")?.optJSONArray("parts")?.objs()?.filter { !it.b("thought") && it.s("text").isNotEmpty() }?.joinToString("") { it.s("text") } ?: ""
            if (text.isEmpty()) throw GeminiErr(if (j.optJSONObject("promptFeedback")?.has("blockReason") == true || Regex("SAFETY|BLOCK|PROHIBITED").containsMatchIn(c?.s("finishReason") ?: "")) "Gemini menolak membaca PDF ini." else "Gemini tidak memberi jawaban. Coba lagi.", true)
            return try { JSONObject(text) } catch (_: Exception) { throw GeminiErr("Jawaban Gemini tidak lengkap. Coba lagi.", true) }
        } catch (e: SocketTimeoutException) { throw GeminiErr("Gemini terlalu lama menjawab (server Google sedang sibuk). Coba lagi sebentar lagi.", true)
        } catch (e: java.io.IOException) { throw GeminiErr("Tidak bisa terhubung ke Gemini. Periksa internet.", true)
        } finally { h.disconnect() }
    }
    suspend fun readSchedule(bytes: ByteArray, kelas: String, key: String): PdfSched.Result = withContext(Dispatchers.IO) {
        fun S_(type: String, extra: JSONObject = JSONObject()) = extra.put("type", type)
        val prompt = """This PDF is a school timetable. Extract the weekly timetable for the class "$kelas".
- "classes": every class/group name that has its own timetable in the PDF (e.g. Y7, Y8, 9A), written exactly as in the PDF.
- "found": true if a timetable for "$kelas" (or an obvious match, e.g. "Year 9" for "Y9") exists.
- "days": for each school day of that class, every time slot in order from first to last, including breaks, lunch, assembly and other non-lesson blocks.
- For each slot give start and end in 24-hour HH:MM, the subject or activity name exactly as written, and the teacher if shown (else empty).
- If one block spans several consecutive time rows (a merged cell), return it once with the first start and the END OF THE LAST ROW it covers. Most lessons span two rows.
- Slots must follow each other with no gaps: each slot starts exactly when the previous one ends.
- Do not invent slots. If "found" is false, return an empty "days" list."""
        val slot = S_("OBJECT", JSONObject().put("required", jarr(listOf("start", "end", "subject"))).put("properties", JSONObject().put("start", S_("STRING")).put("end", S_("STRING")).put("subject", S_("STRING")).put("teacher", S_("STRING"))))
        val day = S_("OBJECT", JSONObject().put("required", jarr(listOf("day", "slots"))).put("properties", JSONObject().put("day", S_("STRING", JSONObject().put("enum", jarr(HARI_EN)))).put("slots", S_("ARRAY", JSONObject().put("items", slot)))))
        val schema = S_("OBJECT", JSONObject().put("required", jarr(listOf("classes", "found", "days"))).put("properties", JSONObject()
            .put("classes", S_("ARRAY", JSONObject().put("items", S_("STRING")))).put("found", S_("BOOLEAN")).put("days", S_("ARRAY", JSONObject().put("items", day)))))
        val body = JSONObject().put("contents", jarr(listOf(JSONObject().put("role", "user").put("parts", jarr(listOf(
            JSONObject().put("inlineData", JSONObject().put("mimeType", "application/pdf").put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))),
            JSONObject().put("text", prompt)))))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("responseSchema", schema))
        var out: JSONObject? = null; var last: GeminiErr? = null
        for ((i, m) in MODELS.withIndex()) {
            if (out != null) break
            try { out = call(m, key, body, if (i > 0) 90000 else 40000) } catch (e: GeminiErr) { last = e; if (!e.retry) throw e }
        }
        val o = out ?: throw (last ?: GeminiErr("Gemini tidak memberi jawaban. Coba lagi.", true))
        fun hm(t: String): Int? { val m = Regex("^(\\d{1,2})[:.](\\d{2})").find(t.trim()) ?: return null; val h = m.groupValues[1].toInt(); val mi = m.groupValues[2].toInt(); return if (h < 24 && mi < 60) h * 60 + mi else null }
        val days = HashMap<Int, List<PdfSched.Cell>>()
        if (o.opt("found") != false) o.optJSONArray("days")?.objs()?.forEach { d ->
            val di = HARI_EN.indexOf(d.s("day")); if (di < 0) return@forEach
            val cells = (d.optJSONArray("slots") ?: JSONArray()).objs().mapNotNull { s ->
                val a = hm(s.s("start")); val z = hm(s.s("end")); val sub = s.s("subject").trim(); val t = s.s("teacher").trim()
                if (a != null && z != null && z > a) PdfSched.Cell(a, z, if (t.isNotEmpty()) "$sub ($t)" else sub) else null
            }
            if (cells.isNotEmpty()) days[di] = ((days[di] ?: emptyList()) + cells).sortedBy { it.a }
        }
        val classes = (o.optJSONArray("classes") ?: JSONArray()).strs().map { it.trim() }.filter { it.isNotEmpty() }.distinct().sortedWith { a, b -> PdfSched.natCmp(a, b) }
        PdfSched.Result(days, emptyMap(), false, classes)
    }
}
