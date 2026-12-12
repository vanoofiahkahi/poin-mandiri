package io.github.vanoofiahkahi.remindplus

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.abs

/* ================= Bagikan jadwal: link #tt=… (format sama dengan versi web) ================= */
object TtShare {
    const val BASE = "https://vanoofiahkahi.github.io/poin-mandiri/"
    private fun b64e(b: ByteArray) = Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    private fun b64d(s: String) = Base64.decode(s, Base64.URL_SAFE or Base64.NO_WRAP)
    private fun deflate(b: ByteArray): ByteArray { val d = Deflater(9, true); d.setInput(b); d.finish(); val o = ByteArrayOutputStream(); val buf = ByteArray(8192); while (!d.finished()) o.write(buf, 0, d.deflate(buf)); d.end(); return o.toByteArray() }
    private fun inflate(b: ByteArray): ByteArray { val i = Inflater(true); i.setInput(b); val o = ByteArrayOutputStream(); val buf = ByteArray(8192); var g = 0; while (!i.finished() && g++ < 100000) { val n = i.inflate(buf); if (n == 0 && (i.needsInput() || i.needsDictionary())) break; o.write(buf, 0, n) }; i.end(); return o.toByteArray() }

    data class Packed(val url: String, val nd: Int, val ne: Int)
    fun pack(days: List<String>, withEx: Boolean, by: String): Packed {
        val sj = JSONArray(); val idx = HashMap<String, Int>()
        fun si(id: String): Int = idx.getOrPut(id) { val s = subjOf(id); sj.put(jarr(listOf(s?.n ?: tx("Mapel dihapus"), s?.t ?: "", s?.h ?: 220))); sj.length() - 1 }
        val d = JSONArray()
        days.filter { ttHas(it) }.forEach { k ->
            val day = ttDay(k)!!
            d.put(jarr(listOf(k, day.start, jarr(day.list().map { x -> if (x.isBreak) jarr(listOf(-1, x.min, x.l)) else if (x.min > 0) jarr(listOf(si(x.s), x.n, x.min)) else jarr(listOf(si(x.s), x.n)) }))))
        }
        val e = JSONArray(); if (withEx) exams().filter { !it.done && days.contains(it.tgl) }.forEach { e.put(jarr(listOf(it.mapel, it.tgl, it.jam))) }
        val json = JSONObject().put("v", 1).put("by", by).put("m", ttMin).put("s", sj).put("d", d).put("e", e).toString()
        return Packed(BASE + "#tt=1" + b64e(deflate(json.toByteArray())), d.length(), e.length())
    }
    fun payloadOf(txt: String?): String? = Regex("#tt=([01][A-Za-z0-9_-]+)").find(txt ?: "")?.groupValues?.get(1)
    fun unpack(p: String): JSONObject {
        val raw = b64d(p.substring(1))
        val o = JSONObject(String(if (p[0] == '1') inflate(raw) else raw, Charsets.UTF_8))
        if (o.i("v") != 1 || o.optJSONArray("d") == null || o.optJSONArray("s") == null) throw Exception("bad")
        return o
    }

    /* ---------- Terima jadwal (link/QR/PDF) ---------- */
    class Plan(val o: JSONObject, val days: List<JSONArray>, val exs: List<JSONArray>, val newEx: List<JSONArray>, val clash: Int)
    private fun isD(s: String) = Regex("^\\d{4}-\\d\\d-\\d\\d$").matches(s)
    fun plan(o: JSONObject): Plan {
        val days = (o.optJSONArray("d") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { a.optJSONArray(it) } }.filter { isD(it.optString(0)) && it.optJSONArray(2) != null }.sortedBy { it.optString(0) }
        val exs = (o.optJSONArray("e") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { a.optJSONArray(it) } }.filter { it.optString(0).isNotEmpty() && isD(it.optString(1)) }
        val have = exams()
        val newEx = exs.filter { x -> have.none { it.tgl == x.optString(1) && it.mapel.lowercase() == x.optString(0).lowercase() } }
        return Plan(o, days, exs, newEx, days.count { ttHas(it.optString(0)) })
    }
    fun sname(o: JSONObject, i: Int) = o.optJSONArray("s")?.optJSONArray(i)?.optString(0) ?: tx("Mapel")
    /** Terapkan; kembalikan (hari, ujian) yang masuk. */
    fun apply(p: Plan, overwrite: Boolean, addEx: Boolean): Pair<Int, Int> {
        val o = p.o; val map = HashMap<Int, String>()
        fun sid(i: Int): String = map.getOrPut(i) {
            val a = o.optJSONArray("s")?.optJSONArray(i)
            val n = a?.optString(0) ?: tx("Mapel"); val t = a?.optString(1) ?: ""; val h = a?.optInt(2, 220) ?: 220
            var s = subjs().find { it.n.trim().lowercase() == n.trim().lowercase() }
            if (s == null) { val so = JSONObject().put("id", uid()).put("n", n.take(80)).put("t", t.take(120)).put("h", Math.floorMod(h, 360)); S.arr("subj").put(so); s = Subj(so) }
            else if (s.t.isEmpty() && t.isNotEmpty()) s.t = t.take(120)
            s.id
        }
        var nd = 0
        p.days.forEach { d ->
            val date = d.optString(0)
            if (ttHas(date) && !overwrite) return@forEach
            val start = d.optString(1).let { if (Regex("^\\d\\d:\\d\\d$").matches(it)) it else S.s("ttStart", "07:00") }
            val items = JSONArray()
            val src = d.optJSONArray(2) ?: JSONArray()
            for (k in 0 until src.length()) {
                val x = src.optJSONArray(k) ?: continue
                if (x.optInt(0) < 0) items.put(JSONObject().put("k", "b").put("min", x.optInt(1).coerceIn(0, 240)).put("l", x.optString(2).take(40)))
                else {
                    val it = JSONObject().put("s", sid(x.optInt(0))).put("n", x.optInt(1, 1).coerceIn(1, 12))
                    if (x.length() > 2 && x.optInt(2) > 0) it.put("min", x.optInt(2).coerceIn(5, 240))
                    items.put(it)
                }
            }
            ttObj().put(date, JSONObject().put("start", start).put("c", now()).put("items", items)); nd++
        }
        var ne = 0
        if (addEx) p.newEx.forEach { x ->
            val jm = x.optString(2).let { if (Regex("^\\d\\d:\\d\\d$").matches(it)) it else "07:00" }
            S.arr("exams").put(JSONObject().put("id", uid()).put("mapel", x.optString(0).take(80)).put("tgl", x.optString(1)).put("jam", jm)
                .put("catatan", if (o.s("by").isNotEmpty()) T("Dari {0}", o.s("by")) else "").put("done", false).put("studied", false).put("c", now())); ne++
        }
        Store.persist()
        return nd to ne
    }
}

/* ================= QR code (mode byte, koreksi L/M, versi 1–40) — port dari js/qr.js ================= */
object QR {
    private val CW = mapOf('L' to intArrayOf(0, 7, 10, 15, 20, 26, 18, 20, 24, 30, 18, 20, 24, 26, 30, 22, 24, 28, 30, 28, 28, 28, 28, 30, 30, 26, 28, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30),
        'M' to intArrayOf(0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26, 30, 22, 22, 24, 24, 28, 28, 26, 26, 26, 26, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28))
    private val NB = mapOf('L' to intArrayOf(0, 1, 1, 1, 1, 1, 2, 2, 2, 2, 4, 4, 4, 4, 4, 6, 6, 6, 6, 7, 8, 8, 9, 9, 10, 12, 12, 12, 13, 14, 15, 16, 17, 18, 19, 19, 20, 21, 22, 24, 25),
        'M' to intArrayOf(0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5, 5, 8, 9, 9, 10, 10, 11, 13, 14, 16, 17, 17, 18, 20, 21, 23, 25, 26, 28, 29, 31, 33, 35, 37, 38, 40, 43, 45, 47, 49))
    private val BITS = mapOf('L' to 1, 'M' to 0)
    private fun rawModules(v: Int): Int { var r = (16 * v + 128) * v + 64; if (v >= 2) { val na = v / 7 + 2; r -= (25 * na - 10) * na - 55; if (v >= 7) r -= 36 }; return r }
    private fun dataCw(v: Int, e: Char) = rawModules(v) / 8 - CW[e]!![v] * NB[e]!![v]
    private fun gmul(x: Int, y: Int): Int { var z = 0; for (i in 7 downTo 0) { z = (z shl 1) xor ((z ushr 7) * 0x11D); z = z xor (((y ushr i) and 1) * x) }; return z and 0xFF }
    private fun rsDivisor(deg: Int): IntArray { val r = IntArray(deg); r[deg - 1] = 1; var root = 1; for (i in 0 until deg) { for (j in 0 until deg) { r[j] = gmul(r[j], root); if (j + 1 < deg) r[j] = r[j] xor r[j + 1] }; root = gmul(root, 2) }; return r }
    private fun rsRemainder(data: List<Int>, div: IntArray): List<Int> {
        val r = ArrayDeque(List(div.size) { 0 })
        for (b in data) { val f = b xor r.removeFirst(); r.addLast(0); div.forEachIndexed { i, c -> r[i] = r[i] xor gmul(c, f) } }
        return r.toList()
    }
    class Code(val size: Int, private val m: Array<BooleanArray>) { fun get(x: Int, y: Int) = m[y][x] }

    fun make(text: String, ecl: Char = 'L'): Code {
        val e = if (CW.containsKey(ecl)) ecl else 'M'; val bytes = text.toByteArray(Charsets.UTF_8)
        var ver = 0
        for (v in 1..40) { val need = 4 + (if (v < 10) 8 else 16) + bytes.size * 8; if (need <= dataCw(v, e) * 8) { ver = v; break } }
        if (ver == 0) throw Exception("Data terlalu panjang untuk QR")
        val bits = ArrayList<Int>()
        fun put(v: Int, len: Int) { for (i in len - 1 downTo 0) bits.add((v ushr i) and 1) }
        put(4, 4); put(bytes.size, if (ver < 10) 8 else 16); bytes.forEach { put(it.toInt() and 0xFF, 8) }
        val cap = dataCw(ver, e) * 8
        put(0, minOf(4, cap - bits.size)); put(0, (8 - bits.size % 8) % 8)
        var pad = 0xEC; while (bits.size < cap) { put(pad, 8); pad = pad xor 0xEC xor 0x11 }
        val data = ArrayList<Int>(); var i0 = 0
        while (i0 < bits.size) { var b = 0; for (j in 0 until 8) b = (b shl 1) or bits[i0 + j]; data.add(b); i0 += 8 }
        val nb = NB[e]!![ver]; val ecLen = CW[e]!![ver]; val raw = rawModules(ver) / 8
        val nShort = nb - raw % nb; val shortLen = raw / nb; val div = rsDivisor(ecLen); val blocks = ArrayList<MutableList<Int>>()
        var k0 = 0
        for (i in 0 until nb) {
            val d = data.subList(k0, k0 + shortLen - ecLen + (if (i < nShort) 0 else 1)).toMutableList(); k0 += d.size
            val ec = rsRemainder(d, div)
            if (i < nShort) d.add(0)
            blocks.add((d + ec).toMutableList())
        }
        val all = ArrayList<Int>()
        for (i in 0 until blocks[0].size) blocks.forEachIndexed { j, b -> if (i != shortLen - ecLen || j >= nShort) all.add(b[i]) }
        val n = ver * 4 + 17
        val M = Array(n) { BooleanArray(n) }; val F = Array(n) { BooleanArray(n) }
        fun set(x: Int, y: Int, d: Boolean) { M[y][x] = d; F[y][x] = true }
        for (i in 0 until n) { set(6, i, i % 2 == 0); set(i, 6, i % 2 == 0) }
        fun finder(cx: Int, cy: Int) { for (dy in -4..4) for (dx in -4..4) { val x = cx + dx; val y = cy + dy; val d = maxOf(abs(dx), abs(dy)); if (x in 0 until n && y in 0 until n) set(x, y, d != 2 && d != 4) } }
        finder(3, 3); finder(n - 4, 3); finder(3, n - 4)
        if (ver > 1) {
            val na = ver / 7 + 2; val step = if (ver == 32) 26 else Math.ceil((ver * 4 + 4).toDouble() / (na * 2 - 2)).toInt() * 2
            val pos = mutableListOf(6); var p = n - 7; while (pos.size < na) { pos.add(1, p); p -= step }
            pos.forEachIndexed { i, a -> pos.forEachIndexed { j, b ->
                if ((i == 0 && j == 0) || (i == 0 && j == na - 1) || (i == na - 1 && j == 0)) return@forEachIndexed
                for (dy in -2..2) for (dx in -2..2) set(a + dx, b + dy, maxOf(abs(dx), abs(dy)) != 1)
            } }
        }
        fun format(mask: Int) {
            val d = (BITS[e]!! shl 3) or mask; var r = d
            for (i in 0 until 10) r = (r shl 1) xor ((r ushr 9) * 0x537)
            val b = ((d shl 10) or r) xor 0x5412; fun bit(i: Int) = ((b ushr i) and 1) == 1
            for (i in 0..5) set(8, i, bit(i))
            set(8, 7, bit(6)); set(8, 8, bit(7)); set(7, 8, bit(8))
            for (i in 9 until 15) set(14 - i, 8, bit(i))
            for (i in 0 until 8) set(n - 1 - i, 8, bit(i))
            for (i in 8 until 15) set(8, n - 15 + i, bit(i))
            set(8, n - 8, true)
        }
        format(0)
        if (ver >= 7) {
            var r = ver; for (i in 0 until 12) r = (r shl 1) xor ((r ushr 11) * 0x1F25)
            val b = (ver shl 12) or r
            for (i in 0 until 18) { val bit = ((b ushr i) and 1) == 1; val a = n - 11 + i % 3; val c = i / 3; set(a, c, bit); set(c, a, bit) }
        }
        var k = 0; var right = n - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (v in 0 until n) for (j in 0 until 2) {
                val x = right - j; val up = ((right + 1) and 2) == 0; val y = if (up) n - 1 - v else v
                if (!F[y][x] && k < all.size * 8) { M[y][x] = ((all[k ushr 3] ushr (7 - (k and 7))) and 1) == 1; k++ }
            }
            right -= 2
        }
        val masks: List<(Int, Int) -> Boolean> = listOf({ x, y -> (x + y) % 2 == 0 }, { _, y -> y % 2 == 0 }, { x, _ -> x % 3 == 0 }, { x, y -> (x + y) % 3 == 0 },
            { x, y -> (x / 3 + y / 2) % 2 == 0 }, { x, y -> x * y % 2 + x * y % 3 == 0 }, { x, y -> (x * y % 2 + x * y % 3) % 2 == 0 }, { x, y -> ((x + y) % 2 + x * y % 3) % 2 == 0 })
        fun applyMask(m: Int) { for (y in 0 until n) for (x in 0 until n) if (!F[y][x] && masks[m](x, y)) M[y][x] = !M[y][x] }
        fun penalty(): Int {
            var p = 0; var dark = 0
            fun line(get: (Int) -> Boolean) {
                var run = 1
                for (i in 1..n) { if (i < n && get(i) == get(i - 1)) run++ else { if (run >= 5) p += run - 2; run = 1 } }
                for (i in 0 until n - 6) {
                    if (get(i) && !get(i + 1) && get(i + 2) && get(i + 3) && get(i + 4) && !get(i + 5) && get(i + 6)) {
                        val before = i >= 4 && !get(i - 1) && !get(i - 2) && !get(i - 3) && !get(i - 4)
                        val after = i + 10 < n && !get(i + 7) && !get(i + 8) && !get(i + 9) && !get(i + 10)
                        if (before || after) p += 40
                    }
                }
            }
            for (y in 0 until n) line { x -> M[y][x] }
            for (x in 0 until n) line { y -> M[y][x] }
            for (y in 0 until n - 1) for (x in 0 until n - 1) { val c = M[y][x]; if (c == M[y][x + 1] && c == M[y + 1][x] && c == M[y + 1][x + 1]) p += 3 }
            for (y in 0 until n) for (x in 0 until n) if (M[y][x]) dark++
            p += abs(dark * 20 - n * n * 10) / (n * n) * 10
            return p
        }
        var best = 0; var bestP = Int.MAX_VALUE
        for (m in 0 until 8) { applyMask(m); format(m); val p = penalty(); if (p < bestP) { bestP = p; best = m }; applyMask(m) }
        applyMask(best); format(best)
        return Code(n, M)
    }
}
