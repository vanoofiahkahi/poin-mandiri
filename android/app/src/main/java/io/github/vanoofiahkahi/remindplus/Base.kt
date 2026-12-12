package io.github.vanoofiahkahi.remindplus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.reflect.KProperty

/* ================= Bahasa ================= */
/** Teks sumber berbahasa Indonesia; kamus Inggris diekspor dari js/i18n.js (assets/i18n_en.json). */
object I18n {
    var lang = "id"; private set
    private var en: JSONObject = JSONObject()
    val locale: Locale get() = if (lang == "en") Locale.UK else Locale("id", "ID")

    fun init(c: Context) {
        lang = if (c.getSharedPreferences("remind", Context.MODE_PRIVATE).getString("lang", "id") == "en") "en" else "id"
        if (lang == "en") load(c)
    }

    fun set(c: Context, l: String) {
        lang = if (l == "en") "en" else "id"
        c.getSharedPreferences("remind", Context.MODE_PRIVATE).edit().putString("lang", lang).apply()
        if (lang == "en") load(c)
    }

    private fun load(c: Context) {
        if (en.length() > 0) return
        try { en = JSONObject(c.assets.open("i18n_en.json").bufferedReader().use { it.readText() }) } catch (_: Exception) {}
        EXTRA_EN.forEach { (k, v) -> if (!en.has(k)) en.put(k, v) }
    }

    fun tx(s: String): String {
        if (lang != "en" || s.isEmpty()) return s
        return when (val v = en.opt(s)) { is String -> v; is JSONObject -> v.optString("other", s); else -> s }
    }

    /** Kunci memakai {0}, {1}, … seperti T`…` di aplikasi web. */
    fun t(key: String, args: Array<out Any?>): String {
        var tpl = key
        if (lang == "en") {
            when (val v = en.opt(key)) {
                is String -> tpl = v
                is JSONObject -> {
                    tpl = v.optString("other", key)
                    val one = v.optJSONObject("one")
                    if (one != null) for (k in one.keys()) {
                        val i = k.toIntOrNull() ?: continue
                        val a = args.getOrNull(i)
                        if (a is Number && a.toDouble() == 1.0) { tpl = one.optString(k, tpl); break }
                    }
                }
            }
        }
        var out = tpl
        args.forEachIndexed { i, a -> out = out.replace("{$i}", a?.toString() ?: "") }
        return out
    }
}

fun tx(s: String) = I18n.tx(s)
fun T(key: String, vararg args: Any?) = I18n.t(key, args)

/** Teks khusus aplikasi native yang belum ada di kamus web. */
val EXTRA_EN = mapOf(
    "Memindahkan data dari versi sebelumnya…" to "Moving data from the previous version…",
    "Pindai QR" to "Scan QR", "Tempel link" to "Paste link",
    "Buka link jadwal dari WhatsApp/browser dengan \"Bagikan → remind+\", atau tempel link-nya di sini." to "Open a timetable link from WhatsApp/the browser with \"Share → remind+\", or paste it here.",
    "Link bukan jadwal remind+" to "Not a remind+ timetable link",
    "Pilih file PDF jadwal" to "Choose the timetable PDF",
    "Notifikasi diblokir. Izinkan dari Pengaturan tablet." to "Notifications are blocked. Allow them in tablet Settings.",
    "Buka pengaturan" to "Open settings",
    "Alarm tepat waktu" to "Exact alarms",
    "Izinkan remind+ memasang alarm tepat waktu agar pengingat tidak telat." to "Allow remind+ to set exact alarms so reminders aren't late.",
    "Pengaturan screensaver" to "Screensaver settings",
    "Aplikasi Android native · build {0}" to "Native Android app · build {0}",
    "Masuk dengan Google dibuka di browser. Setelah selesai kamu kembali ke remind+." to "Google sign-in opens in the browser. You'll come back to remind+ when it's done.",
    "Geser untuk mengatur posisi, cubit untuk zoom" to "Drag to position, pinch to zoom",
    "Tidak ada aplikasi kalender" to "No calendar app found",
    "Tidak ada aplikasi jam" to "No clock app found"
)

/* ================= Waktu ================= */
const val DAY = 86_400_000L
val ZONE: ZoneId get() = ZoneId.systemDefault()
fun now() = System.currentTimeMillis()
fun p2(n: Int) = n.toString().padStart(2, '0')
fun ymd(d: LocalDate): String = d.toString()
fun ymdOf(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZONE).toLocalDate().toString()
fun today(): String = LocalDate.now(ZONE).toString()
fun ld(s: String): LocalDate = try { LocalDate.parse(s.take(10)) } catch (_: Exception) { LocalDate.now(ZONE) }
fun ymdMs(s: String): Long = ld(s).atStartOfDay(ZONE).toInstant().toEpochMilli()
fun addDays(s: String, n: Int): String = ld(s).plusDays(n.toLong()).toString()
fun sod(ms: Long): Long = Instant.ofEpochMilli(ms).atZone(ZONE).toLocalDate().atStartOfDay(ZONE).toInstant().toEpochMilli()
fun dayDiff(ms: Long): Int = Math.round((sod(ms) - sod(now())).toDouble() / DAY).toInt()
fun dow(s: String): Int = ld(s).dayOfWeek.value % 7 // 0 = Minggu, seperti Date.getDay()
fun nowMin(): Int { val t = LocalTime.now(ZONE); return t.hour * 60 + t.minute }
fun toMin(s: String?): Int { val p = (s ?: "07:00").split(":"); return (p.getOrNull(0)?.trim()?.toIntOrNull() ?: 0) * 60 + (p.getOrNull(1)?.trim()?.take(2)?.toIntOrNull() ?: 0) }
fun rawMin(m: Int) = p2(Math.floorMod(m / 60, 24)) + ":" + p2(Math.floorMod(m, 60))
val TS: String get() = if (I18n.lang == "en") ":" else "."
fun hhmm(v: String?) = if (I18n.lang == "en") (v ?: "") else (v ?: "").replace(":", ".")
fun fromMin(m: Int) = hhmm(rawMin(m))
/** "2026-11-23T07:30" (waktu lokal) → milidetik */
fun localMs(s: String): Long? = try { LocalDateTime.parse(if (s.length == 16) s else s.take(16)).atZone(ZONE).toInstant().toEpochMilli() } catch (_: Exception) { null }
fun atMs(date: String, hm: String?): Long = ld(date).atTime(toMin(hm) / 60 % 24, toMin(hm) % 60).atZone(ZONE).toInstant().toEpochMilli()
fun weekOf(date: String): List<String> { val d = ld(date); val mon = d.minusDays(((d.dayOfWeek.value + 6) % 7).toLong()); return (0 until 6).map { mon.plusDays(it.toLong()).toString() } }
fun ttDefaultDate(): String { val d = LocalDate.now(ZONE); return (if (d.dayOfWeek.value == 7) d.plusDays(1) else d).toString() }
fun nowIso(): String = Instant.now().toString()
fun isoMs(s: String?): Long = try { Instant.parse(s).toEpochMilli() } catch (_: Exception) { try { LocalDateTime.parse(s!!.take(19)).atZone(ZONE).toInstant().toEpochMilli() } catch (_: Exception) { 0L } }

private fun lz(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZONE)
/** Senin, 23 November */
fun fd(ms: Long): String { val z = lz(ms); return z.dayOfWeek.getDisplayName(TextStyle.FULL, I18n.locale).replaceFirstChar { it.titlecase(I18n.locale) } + ", " + z.dayOfMonth + " " + z.month.getDisplayName(TextStyle.FULL, I18n.locale) }
fun fdS(date: String) = fd(ymdMs(date))
/** Sen, 23 Nov 07.30 */
fun fdt(ms: Long): String { val z = lz(ms); return z.dayOfWeek.getDisplayName(TextStyle.SHORT, I18n.locale).trimEnd('.') + ", " + z.dayOfMonth + " " + z.month.getDisplayName(TextStyle.SHORT, I18n.locale).trimEnd('.') + " " + p2(z.hour) + TS + p2(z.minute) }
/** 23 Nov */
fun fdShort(date: String): String { val d = ld(date); return d.dayOfMonth.toString() + " " + d.month.getDisplayName(TextStyle.SHORT, I18n.locale).trimEnd('.') }
fun fdLong(date: String): String { val d = ld(date); return d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", I18n.locale)).replaceFirstChar { it.titlecase(I18n.locale) } }
fun monthYear(date: String): String { val d = ld(date); return d.month.getDisplayName(TextStyle.FULL_STANDALONE, I18n.locale).replaceFirstChar { it.titlecase(I18n.locale) } + " " + d.year }
fun timeShort(ms: Long): String { val z = lz(ms); return p2(z.hour) + TS + p2(z.minute) }
fun dateTimeMed(ms: Long): String { val z = lz(ms); return z.dayOfMonth.toString() + " " + z.month.getDisplayName(TextStyle.SHORT, I18n.locale).trimEnd('.') + " " + z.year + " " + p2(z.hour) + TS + p2(z.minute) }
val HARI_S: List<String> get() = if (I18n.lang == "en") listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat") else listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
val HARI: List<String> get() = if (I18n.lang == "en") listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday") else listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
fun greeting(): String { val h = LocalTime.now(ZONE).hour; return tx(if (h < 11) "Selamat pagi" else if (h < 15) "Selamat siang" else if (h < 18) "Selamat sore" else "Selamat malam") }
fun fmtDur(m: Int) = if (m >= 60) T("{0} jam {1} menit", m / 60, m % 60) else T("{0} menit", m)

/* ================= Angka ================= */
fun fmt(n: Number): String = java.text.NumberFormat.getIntegerInstance(I18n.locale).format(Math.round(n.toDouble()))
fun rp(n: Number) = "Rp" + fmt(n)
fun uid(): String = java.lang.Long.toString((Math.random() * 2.8e12).toLong(), 36).padStart(8, '0').take(8) + java.lang.Long.toString(now(), 36)

/* ================= JSON ================= */
fun JSONObject.s(k: String, d: String = ""): String = if (!has(k) || isNull(k)) d else optString(k, d)
fun JSONObject.i(k: String, d: Int = 0): Int = if (!has(k) || isNull(k)) d else when (val v = opt(k)) { is Number -> v.toInt(); is String -> v.toDoubleOrNull()?.toInt() ?: d; else -> d }
fun JSONObject.l(k: String, d: Long = 0): Long = if (!has(k) || isNull(k)) d else when (val v = opt(k)) { is Number -> v.toLong(); is String -> v.toDoubleOrNull()?.toLong() ?: d; else -> d }
fun JSONObject.dbl(k: String, d: Double = 0.0): Double = if (!has(k) || isNull(k)) d else when (val v = opt(k)) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull() ?: d; else -> d }
fun JSONObject.b(k: String): Boolean = when (val v = opt(k)) { is Boolean -> v; is Number -> v.toInt() != 0; is String -> v == "true" || v == "1"; else -> false }
fun JSONObject.arr(k: String): JSONArray { val a = optJSONArray(k); if (a != null) return a; val n = JSONArray(); put(k, n); return n }
fun JSONObject.obj(k: String): JSONObject { val a = optJSONObject(k); if (a != null) return a; val n = JSONObject(); put(k, n); return n }
fun JSONArray.objs(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }
fun JSONArray.strs(): List<String> = (0 until length()).mapNotNull { if (isNull(it)) null else opt(it)?.toString() }
fun JSONArray.ints(): List<Int> = (0 until length()).mapNotNull { (opt(it) as? Number)?.toInt() ?: opt(it)?.toString()?.toIntOrNull() }
fun jarr(items: Iterable<Any?>): JSONArray { val a = JSONArray(); items.forEach { a.put(it) }; return a }
fun JSONArray.removeWhere(f: (JSONObject) -> Boolean) { for (i in length() - 1 downTo 0) { val o = optJSONObject(i); if (o != null && f(o)) remove(i) } }
fun JSONArray.unshift(v: Any): JSONArray { val n = JSONArray(); n.put(v); for (i in 0 until length()) n.put(opt(i)); return n }
fun JSONArray.insert(at: Int, v: Any): JSONArray { val n = JSONArray(); for (i in 0 until length()) { if (i == at) n.put(v); n.put(opt(i)) }; if (at >= length()) n.put(v); return n }
fun JSONArray.truncate(max: Int) { while (length() > max) remove(length() - 1) }
fun JSONObject.deepCopy(): JSONObject = JSONObject(toString())
fun JSONArray.deepCopy(): JSONArray = JSONArray(toString())

/** Bungkus objek JSON dengan properti bertipe — data tetap 100% sama dengan versi web (field tak dikenal ikut tersimpan). */
abstract class J(val o: JSONObject) {
    protected fun str(k: String, d: String = "") = Prop({ it.s(k, d) }, { o, v -> o.put(k, v) })
    protected fun int(k: String, d: Int = 0) = Prop({ it.i(k, d) }, { o, v -> o.put(k, v) })
    protected fun long(k: String, d: Long = 0) = Prop({ it.l(k, d) }, { o, v -> o.put(k, v) })
    protected fun bool(k: String) = Prop({ it.b(k) }, { o, v -> o.put(k, v) })
    protected fun dbl(k: String, d: Double = 0.0) = Prop({ it.dbl(k, d) }, { o, v -> o.put(k, v) })
    class Prop<V>(val g: (JSONObject) -> V, val st: (JSONObject, V) -> Unit) {
        operator fun getValue(t: J, p: KProperty<*>): V = g(t.o)
        operator fun setValue(t: J, p: KProperty<*>, v: V) = st(t.o, v)
    }
    val id: String get() = o.s("id")
    override fun equals(other: Any?) = other is J && other.o === o
    override fun hashCode() = System.identityHashCode(o)
}

fun hslHex(h: Int, sat: Int = 72, light: Int = 58): Long {
    val s = sat / 100.0; val l = light / 100.0
    fun f(n: Int): Double { val k = (n + h / 30.0) % 12; val a = s * minOf(l, 1 - l); return l - a * maxOf(-1.0, minOf(k - 3, minOf(9 - k, 1.0))) }
    val r = (f(0) * 255).roundToLong(); val g = (f(8) * 255).roundToLong(); val b = (f(4) * 255).roundToLong()
    return 0xFF000000L or (r shl 16) or (g shl 8) or b
}
fun hslHexStr(h: Int) = "#" + String.format("%06x", hslHex(h) and 0xFFFFFF)
@Suppress("unused") fun floorDiv(a: Double) = floor(a)
