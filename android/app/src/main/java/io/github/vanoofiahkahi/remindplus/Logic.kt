package io.github.vanoofiahkahi.remindplus

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* Logika aplikasi, disalin dari js/app.js supaya hasilnya sama persis dengan versi web. */

val S: JSONObject get() = Store.S
val RS: JSONObject get() = S.obj("remind")
fun tasks() = S.arr("tasks").objs().map(::Task)
fun exams() = S.arr("exams").objs().map(::Exam)
fun kasList() = S.arr("kas").objs().map(::Kas)
fun kasPays() = S.arr("kasPay").objs().map(::KasPay)
fun rems() = S.arr("rem").objs().map(::Rem)
fun logs() = S.arr("log").objs().map(::LogE)
fun subjs() = S.arr("subj").objs().map(::Subj)
fun grades() = S.arr("grades").objs().map(::Grade)
fun vacs() = S.arr("vac").objs().map(::Vac)
fun cds() = S.arr("cd").objs().map(::Cd)
fun diffs() = S.arr("diff").objs()
fun levels() = S.arr("levels").objs()
val ttMin: Int get() = max(5, S.i("ttMin", 35))
val balance: Int get() = S.i("balance")
val earned: Int get() = S.i("earned")

/* ---------- Poin & level ---------- */
fun addPoints(p0: Int, what: String, kind: String, extra: JSONObject? = null): String? {
    val p = p0
    if (p == 0) return null
    val before = levelOf(earned).i
    S.put("balance", balance + p)
    if (p > 0) S.put("earned", earned + p)
    val e = JSONObject().put("id", uid()).put("t", nowIso()).put("p", p).put("what", what).put("kind", kind)
    extra?.keys()?.forEach { e.put(it, extra.opt(it)) }
    val l = S.arr("log").unshift(e); l.truncate(1000); S.put("log", l)
    Store.persist()
    val after = levelOf(earned).i
    if (after > before) Store.scope.launch2(2600) { Store.toast(T("Naik level! Sekarang: {0}", tx(levels()[after].s("n")))) }
    return e.s("id")
}
fun undoLog(id: String?) {
    if (id == null) return
    val a = S.arr("log")
    for (i in 0 until a.length()) {
        val l = a.optJSONObject(i) ?: continue
        if (l.s("id") == id) {
            val p = l.i("p"); S.put("balance", balance - p); if (p > 0) S.put("earned", earned - p)
            a.remove(i); return
        }
    }
}
data class Lv(val i: Int, val cur: JSONObject, val next: JSONObject?)
fun levelOf(e: Int): Lv {
    val L = levels().sortedBy { it.i("min") }
    S.put("levels", jarr(L))
    var i = 0
    L.forEachIndexed { k, l -> if (e >= l.i("min")) i = k }
    return Lv(i, L.getOrElse(i) { JSONObject().put("n", "Pemula").put("min", 0) }, L.getOrNull(i + 1))
}

/* ---------- Mode libur ---------- */
fun vacOf(d: String): Vac? = vacs().find { d >= it.from && d <= it.to }
fun vacNow() = vacOf(today())
fun vacGapOk(a: Long, b: Long): Boolean { var d = a + DAY; while (d < b - DAY / 2) { if (vacOf(ymdOf(d)) == null) return false; d += DAY }; return true }

/* ---------- Statistik & streak ---------- */
fun activeDays(): MutableSet<Long> {
    val s = logs().filter { it.p > 0 }.map { sod(isoMs(it.t)) }.toMutableSet()
    S.arr("freeze").strs().forEach { s.add(ymdMs(it)) }
    return s
}
fun streak(): Int {
    val days = activeDays()
    var d = sod(now()); var n = 0; var g = 0
    if (!days.contains(d)) d = sod(d - DAY / 2)
    while (g++ < 4000) { if (days.contains(d)) n++ else if (vacOf(ymdOf(d)) == null) break; d = sod(d - DAY / 2) }
    return n
}
fun bestStreak(): Int {
    val ds = activeDays().sorted(); var best = 0; var run = 0; var prev: Long? = null
    for (d in ds) { run = if (prev != null && (Math.round((d - prev).toDouble() / DAY) == 1L || vacGapOk(prev, d))) run + 1 else 1; best = max(best, run); prev = d }
    return best
}
data class WeekSt(val pts: Int, val tasks: Int)
fun weekStats(): WeekSt {
    val since = now() - 7 * DAY; var pts = 0; var t = 0
    for (l in logs()) { if (isoMs(l.t) < since) break; if (l.p > 0) pts += l.p; if (l.kind == "tugas") t++ }
    return WeekSt(pts, t)
}
const val FREEZE_COST = 50
data class Fz(val st: Int, val frozen: Boolean, val can: Boolean)
fun freezeState(): Fz {
    val td = today(); val act = activeDays(); val st = streak()
    val fr = S.arr("freeze").strs()
    val frozen = fr.contains(td); val activeToday = act.contains(ymdMs(td))
    val recent = fr.count { it > addDays(td, -7) }
    return Fz(st, frozen, st > 0 && !activeToday && !frozen && recent < 2 && vacNow() == null)
}
fun doFreeze() {
    val a = S.arr("freeze"); a.put(today()); while (a.length() > 60) a.remove(0)
    addPoints(-FREEZE_COST, "Pembeku streak", "freeze")
}

/* ---------- Tugas ---------- */
fun dlMs(t: Task): Long? = if (t.dl.isEmpty()) null else localMs(t.dl)
fun taskPoints(t: Task): Int {
    val d = dlMs(t); val late = d != null && d < now()
    return if (!t.done && late && RS.i("latePct") > 0) (t.p * (1 - RS.i("latePct") / 100.0)).roundToInt() else if (t.done) (if (t.got >= 0) t.got else t.p) else t.p
}
fun addTask(n: String, diff: JSONObject, dl: String, hw: Boolean = false) {
    val o = JSONObject().put("id", uid()).put("n", n).put("d", diff.s("n")).put("p", diff.i("p")).put("done", false).put("dl", dl).put("c", now())
    if (hw) o.put("hw", 1)
    S.put("tasks", S.arr("tasks").unshift(o)); Store.persist()
}
fun completeTask(id: String): Int? {
    val t = tasks().find { it.id == id } ?: return null
    if (t.done) return null
    val d = dlMs(t); val late = d != null && now() > d
    var p = t.p; if (late && RS.i("latePct") > 0) p = (p * (1 - RS.i("latePct") / 100.0)).roundToInt()
    t.done = true; t.at = nowIso(); t.late = late; t.got = p
    val logId = addPoints(p, "Tugas: " + t.n + (if (late) " (terlambat)" else ""), "tugas")
    val all = S.arr("tasks").objs()
    val open = all.filter { !it.b("done") }
    val done = all.filter { it.b("done") }.sortedByDescending { it.s("at") }
    S.put("tasks", jarr((open + done).take(400)))
    Store.persist()
    Store.toast(if (late && RS.i("latePct") > 0) T("+{0} poin (dipotong karena terlambat)", p) else T("+{0} poin", p), tx("Batalkan")) {
        tasks().find { it.id == id }?.let { x -> x.done = false; x.o.remove("at"); x.o.remove("late"); x.o.remove("got") }
        undoLog(logId); Store.persist(); Store.toast(tx("Dibatalkan"))
    }
    return p
}

/* ---------- Ujian ---------- */
fun examAt(e: Exam) = atMs(e.tgl, e.jam)
fun examNight(e: Exam): Long = atMs(addDays(e.tgl, -1), RS.s("exam", "19:00"))
fun examDaysLeft(e: Exam) = dayDiff(examAt(e))
fun examCount(e: Exam): String { val n = examDaysLeft(e); return if (n > 0) T("H-{0}", n) else if (n == 0) tx("Hari H") else "" }
fun exLabel(m: String) = if (Regex("^(ujian|exam)\\b", RegexOption.IGNORE_CASE).containsMatchIn(m)) m else T("Ujian {0}", m)
fun addExam(m: String, tgl: String, jam: String, cat: String = ""): Exam {
    val o = JSONObject().put("id", uid()).put("mapel", m).put("tgl", tgl).put("jam", jam).put("catatan", cat).put("done", false).put("studied", false).put("c", now())
    S.arr("exams").put(o); Store.persist(); return Exam(o)
}
fun examStudied(id: String) {
    val e = exams().find { it.id == id } ?: return
    if (e.studied) return
    e.studied = true
    addPoints(RS.i("examBonus", 20), "Bonus belajar sebelum ujian: " + e.mapel, "ujian")
    Store.toast(T("+{0} poin. Semoga lancar ujiannya!", RS.i("examBonus", 20)))
}
fun planSpread(e: Exam) {
    val open = e.topics().filter { !it.done }
    if (open.isEmpty()) return
    val days = mutableListOf<String>(); var d = today(); val last = addDays(e.tgl, -1)
    while (d <= last && days.size < 60) { days.add(d); d = addDays(d, 1) }
    if (days.isEmpty()) days.add(today())
    open.forEachIndexed { i, x -> x.d = days[min(days.size - 1, i * days.size / open.size)] }
}
fun topicToggle(e: Exam, x: Topic) {
    x.done = !x.done
    if (x.done) x.lg = addPoints(5, "Topik ujian: " + x.n + " (" + e.mapel + ")", "ujian") ?: ""
    else { if (x.lg.isNotEmpty()) undoLog(x.lg); x.o.put("lg", JSONObject.NULL) }
    Store.persist()
}
data class TodayTopic(val e: Exam, val x: Topic)
fun todayTopics(): List<TodayTopic> { val td = today(); return exams().filter { !it.done }.flatMap { e -> e.topics().filter { !it.done && it.d.isNotEmpty() && it.d <= td }.map { TodayTopic(e, it) } } }

/* ---------- Jadwal ---------- */
data class Slot(val it: TTItem, val i: Int, val a: Int, val b: Int) { val brk get() = it.isBreak }
fun ttObj(): JSONObject = S.obj("tt")
fun ttDay(d: String): TTDay? = ttObj().optJSONObject(d)?.let(::TTDay)
fun ttHas(d: String) = (ttObj().optJSONObject(d)?.optJSONArray("items")?.length() ?: 0) > 0
fun ttSlots(day: TTDay): List<Slot> {
    var m = toMin(day.start)
    return day.list().mapIndexed { i, it ->
        val len = if (it.isBreak) max(0, it.min) else if (it.min > 0) it.min else max(1, it.n) * ttMin
        val r = Slot(it, i, m, m + len); m += len; r
    }
}
fun slotsOf(d: String): List<Slot> = ttDay(d)?.let { if (it.items.length() > 0) ttSlots(it) else emptyList() } ?: emptyList()
fun subjOf(id: String) = subjs().find { it.id == id }
fun subjName(id: String) = subjOf(id)?.n ?: tx("Mapel dihapus")
fun subjHue(id: String) = subjOf(id)?.h ?: 220
fun ttExams(d: String) = exams().filter { it.tgl == d && !it.done }
fun ttExamFor(d: String, sl: Slot): Exam? {
    if (sl.brk) return null
    val names = slotsOf(d).filter { !it.brk }.map { subjName(it.it.s).lowercase() }
    val me = subjName(sl.it.s).lowercase()
    return ttExams(d).find { e ->
        if (toMin(e.jam) < sl.a || toMin(e.jam) >= sl.b) return@find false
        val n = e.mapel.lowercase()
        n.contains(me) || names.none { it != me && n.contains(it) }
    }
}
fun ttDotKind(d: String) = if (ttExams(d).isNotEmpty()) "ex" else if (vacOf(d) != null) "vac" else if (ttHas(d)) "has" else ""
fun ensureDay(d: String, start: String? = null): TTDay {
    val o = ttObj().optJSONObject(d) ?: JSONObject().put("start", start ?: S.s("ttStart", "07:00")).put("items", JSONArray()).put("c", now()).also { ttObj().put(d, it) }
    return TTDay(o)
}
fun ttTouch(d: String) { ttDay(d)?.c = now(); Store.persist() }
fun stripNotes(items: JSONArray): JSONArray { val a = items.deepCopy(); a.objs().forEach { it.remove("note") }; return a }
fun ttCopyDay(src: String, dst: String) { val s = ttDay(src) ?: return; ttObj().put(dst, JSONObject().put("start", s.start).put("items", stripNotes(s.items)).put("c", now())); Store.persist() }
fun ttPrune(keep: String?) { val lim = ymdOf(now() - 200 * DAY); val o = ttObj(); o.keys().asSequence().toList().forEach { k -> if (k < lim || (!ttHas(k) && k != keep)) o.remove(k) } }

/* ---------- PR setelah pelajaran ---------- */
fun hwPending(): List<Slot> {
    val td = today(); val nm = nowMin()
    if (!ttHas(td) || vacOf(td) != null) return emptyList()
    val asked = S.obj("hwAsk").optJSONArray(td)?.strs() ?: emptyList()
    return slotsOf(td).filter { !it.brk && it.b <= nm && nm - it.b < 600 && !asked.contains("${it.i}:${it.it.s}") }
}
fun hwMark(s: Slot) {
    val td = today(); val h = S.obj("hwAsk")
    h.keys().asSequence().toList().forEach { if (it < addDays(td, -3)) h.remove(it) }
    (h.optJSONArray(td) ?: JSONArray().also { h.put(td, it) }).put("${s.i}:${s.it.s}")
    Store.persist()
}
fun hwDeadline(sid: String): String {
    val td = today()
    for (k in 1..21) { val d = addDays(td, k); val s = slotsOf(d).find { !it.brk && it.it.s == sid }; if (s != null) return d + "T" + rawMin(s.a) }
    return addDays(td, 1) + "T07:00"
}

/* ---------- Uang kas ---------- */
fun kasDue(k: Kas, fromMs: Long, toMs: Long): List<String> {
    val out = mutableListOf<String>()
    var d = ld(ymdOf(max(fromMs, ymdMs(k.start.ifEmpty { today() })))); val end = ld(ymdOf(toMs)); var g = 0
    while (!d.isAfter(end) && g++ < 900) {
        val dw = d.dayOfWeek.value % 7; val dt = d.dayOfMonth; val dim = d.lengthOfMonth()
        if (((k.f == "w" && dw == k.dow) || (k.f == "s" && dw in 1..5) || (k.f == "m" && dt == min(k.dom, dim))) && vacOf(d.toString()) == null) out.add(d.toString())
        d = d.plusDays(1)
    }
    return out
}
fun kasAt(k: Kas, date: String) = atMs(date, k.jam.ifEmpty { "06:30" })
fun kasUnpaid(k: Kas): List<String> { val p = k.paid(); return kasDue(k, now() - 180 * DAY, now()).filter { !p.contains(it) } }
fun kasNext(k: Kas): String? { val p = k.paid(); return kasDue(k, now() + DAY, now() + 40 * DAY).find { !p.contains(it) } }
fun kasSched(k: Kas) = when (k.f) { "w" -> T("Setiap {0}", HARI[k.dow.coerceIn(0, 6)]); "s" -> tx("Setiap hari sekolah (Sen–Jum)"); else -> T("Setiap tanggal {0}", k.dom) }
fun payKas(id: String, all: Boolean) {
    val k = kasList().find { it.id == id } ?: return
    val un = kasUnpaid(k)
    val dates = if (un.isNotEmpty()) (if (all) un else listOf(un[0])) else listOfNotNull(kasNext(k))
    if (dates.isEmpty()) return
    val td = sod(now()); val payIds = mutableListOf<String>(); var bonus = 0
    var pays = S.arr("kasPay")
    dates.forEach { date ->
        val ontime = ymdMs(date) >= td
        k.paidArr.put(date)
        val pid = uid(); payIds.add(pid)
        pays = pays.unshift(JSONObject().put("id", pid).put("kasId", k.id).put("n", k.n).put("date", date).put("amt", k.amt).put("t", nowIso()).put("ontime", ontime))
        if (ontime && k.bonus > 0) bonus += k.bonus
    }
    while (k.paidArr.length() > 400) k.paidArr.remove(0)
    pays.truncate(500); S.put("kasPay", pays)
    val total = dates.size * k.amt
    val logId = if (bonus > 0) addPoints(bonus, "Bayar " + k.n + " tepat waktu (" + rp(total) + ")", "kas") else { Store.persist(); null }
    Store.toast(T("Tercatat lunas {0}", rp(total)) + (if (bonus > 0) " · " + T("+{0} poin", bonus) else ""), tx("Batalkan")) {
        k.paidArr.removeWhere2 { dates.contains(it) }
        S.arr("kasPay").removeWhere { payIds.contains(it.s("id")) }
        undoLog(logId); Store.persist(); Store.toast(tx("Dibatalkan"))
    }
}
fun JSONArray.removeWhere2(f: (String) -> Boolean) { for (i in length() - 1 downTo 0) if (f(optString(i))) remove(i) }

/* ---------- Pengingat non-akademik ---------- */
data class RemCat(val n: String, val sub: String, val ic: String, val tone: String)
val REM_CAT = linkedMapOf(
    "sekolah" to RemCat("Sekolah", "Non-akademik", "backpack", "brand"),
    "pribadi" to RemCat("Pribadi", "Di luar sekolah", "heart", "mint"),
    "acara" to RemCat("Acara sekolah", "Upacara, lomba, rapat", "flag", "warn"))
fun remCat(c: String) = REM_CAT[c] ?: REM_CAT["sekolah"]!!
fun remOcc(r: Rem, fromMs: Long, toMs: Long): List<String> {
    val from = ymdOf(fromMs); val to = ymdOf(toMs)
    if (r.rep == "once") return if (r.date >= from && r.date <= to) listOf(r.date) else emptyList()
    val out = mutableListOf<String>()
    val base = ld(r.date.ifEmpty { r.start.ifEmpty { today() } })
    var startS = maxOf(from, r.start.ifEmpty { from })
    if (r.rep == "monthly" && r.date.isNotEmpty()) startS = maxOf(startS, r.date)
    var d = ld(startS); val end = ld(to); var g = 0; val days = r.days()
    while (!d.isAfter(end) && g++ < 800) {
        val dw = d.dayOfWeek.value % 7; val dt = d.dayOfMonth; val dim = d.lengthOfMonth()
        val ok = r.rep == "daily" || (r.rep == "weekly" && days.contains(dw)) ||
            (r.rep == "monthly" && dt == min(base.dayOfMonth, dim)) ||
            (r.rep == "yearly" && d.month == base.month && dt == min(base.dayOfMonth, dim))
        if (ok && !(r.cat == "sekolah" && vacOf(d.toString()) != null)) out.add(d.toString())
        d = d.plusDays(1)
    }
    return out
}
fun remAt(r: Rem, date: String) = atMs(date, r.jam.ifEmpty { "07:00" })
fun remNext(r: Rem): String? { val dn = r.done(); return remOcc(r, now(), now() + 370 * DAY).find { !dn.contains(it) } }
fun remTimes(r: Rem, date: String): List<Pair<Long, String>> {
    val at = remAt(r, date); val ev = atMs(addDays(date, -1), RS.s("exam", "19:00"))
    return when (r.lead) { "eve" -> listOf(ev to "eve"); "both" -> listOf(ev to "eve", at to "now"); else -> { val m = r.lead.toIntOrNull() ?: 0; listOf(at - m * 60000L to (if (m > 0) "pre" else "now")) } }
}
fun remSched(r: Rem): String {
    val jam = hhmm(r.jam)
    if (r.rep == "once") return (if (r.end.isNotEmpty() && r.end > r.date) fdS(r.date) + " – " + fdS(r.end) else fdS(r.date)) + " · " + jam
    if (r.rep == "daily") return tx("Setiap hari") + " · " + jam
    if (r.rep == "weekly") {
        val ds = r.days().sortedBy { (it + 6) % 7 }
        if (ds.size == 7) return tx("Setiap hari") + " · " + jam
        val t = if (ds == listOf(1, 2, 3, 4, 5)) tx("Sen–Jum") else ds.joinToString(", ") { HARI_S[it] }
        return T("Setiap {0}", t) + " · " + jam
    }
    val b = ld(r.date.ifEmpty { today() })
    if (r.rep == "monthly") return T("Tiap tanggal {0}", b.dayOfMonth) + " · " + jam
    return tx("Tiap") + " " + b.dayOfMonth + " " + b.month.getDisplayName(java.time.format.TextStyle.FULL, I18n.locale) + " · " + jam
}
fun remDone(id: String, date: String) {
    val r = rems().find { it.id == id } ?: return
    if (r.done().contains(date)) return
    r.doneArr.put(date); while (r.doneArr.length() > 300) r.doneArr.remove(0)
    val logId = if (r.pts > 0) addPoints(r.pts, "Pengingat: " + r.t, "ingat") else { Store.persist(); null }
    Store.toast((if (r.pts > 0) T("+{0} poin", r.pts) + " · " else "") + tx("Ditandai selesai"), tx("Batalkan")) {
        r.doneArr.removeWhere2 { it == date }; undoLog(logId); Store.persist(); Store.toast(tx("Dibatalkan"))
    }
}
val LEAD = linkedMapOf("0" to "Tepat waktu", "15" to "15 menit sebelum", "60" to "1 jam sebelum", "eve" to "Malam sebelumnya", "both" to "Malam sebelumnya + tepat waktu")
val REP_N = linkedMapOf("once" to "Sekali", "daily" to "Setiap hari", "weekly" to "Mingguan", "monthly" to "Bulanan", "yearly" to "Tahunan")
data class Tpl(val n: String, val rep: String, val days: List<Int>, val jam: String, val lead: String)
val REM_TPL = mapOf(
    "sekolah" to listOf(Tpl("Bawa baju olahraga", "weekly", listOf(1), "06:00", "eve"), Tpl("Piket kelas", "weekly", listOf(2), "06:30", "eve"), Tpl("Ekskul", "weekly", listOf(5), "14:00", "60"),
        Tpl("Rapat OSIS", "once", listOf(), "13:00", "60"), Tpl("Bawa bekal", "weekly", listOf(1, 2, 3, 4, 5), "06:00", "0"), Tpl("Kembalikan buku perpustakaan", "once", listOf(), "07:00", "eve"),
        Tpl("Kumpulkan surat izin / formulir", "once", listOf(), "07:00", "eve"), Tpl("Pakai seragam batik", "weekly", listOf(4), "05:45", "eve")),
    "pribadi" to listOf(Tpl("Ulang tahun teman", "yearly", listOf(), "08:00", "eve"), Tpl("Les / kursus", "weekly", listOf(3), "16:00", "60"), Tpl("Beli kuota internet", "monthly", listOf(), "19:00", "0"),
        Tpl("Olahraga", "weekly", listOf(6), "07:00", "15"), Tpl("Cuci sepatu", "weekly", listOf(6), "09:00", "0"), Tpl("Rapikan kamar", "weekly", listOf(0), "09:00", "0"),
        Tpl("Telepon keluarga", "weekly", listOf(0), "19:00", "0"), Tpl("Minum air putih", "daily", listOf(), "10:00", "0")),
    "acara" to listOf(Tpl("Upacara bendera", "once", listOf(), "07:00", "eve"), Tpl("Class meeting", "once", listOf(), "07:30", "eve"), Tpl("Pentas seni", "once", listOf(), "08:00", "eve"),
        Tpl("Study tour / field trip", "once", listOf(), "06:30", "eve"), Tpl("Lomba", "once", listOf(), "08:00", "eve"), Tpl("Rapat orang tua", "once", listOf(), "09:00", "eve"),
        Tpl("Pembagian rapor", "once", listOf(), "08:00", "eve"), Tpl("Peringatan hari besar", "once", listOf(), "07:00", "eve"), Tpl("Libur sekolah", "once", listOf(), "07:00", "eve")))

/* ---------- Agenda, hitung mundur, kalender ---------- */
data class Ag(val at: Long, val kind: String, val t: String, val sub: String, val ic: String, val tone: String)
fun homeAgenda(): List<Ag> {
    val n = now(); val out = mutableListOf<Ag>()
    tasks().filter { !it.done && it.dl.isNotEmpty() }.forEach { t -> dlMs(t)?.let { out.add(Ag(it, "tugas", t.n, t.d, "checks", "brand")) } }
    exams().filter { !it.done && examAt(it) > n - 3 * 3_600_000 }.forEach { out.add(Ag(examAt(it), "ujian", T("Ujian {0}", it.mapel), hhmm(it.jam), "cap", "warn")) }
    kasList().forEach { k -> val d = kasUnpaid(k).firstOrNull() ?: kasNext(k); if (d != null && ymdMs(d) - n < 8 * DAY) out.add(Ag(kasAt(k, d), "kas", k.n + " · " + rp(k.amt), "", "wallet", "mint")) }
    rems().forEach { r -> val d = remNext(r); val c = remCat(r.cat); if (d != null && ymdMs(d) - n < 4 * DAY) out.add(Ag(remAt(r, d), "ingat", r.t, "", c.ic, c.tone)) }
    return out.sortedBy { it.at }.take(8)
}
data class CdI(val d: String, val n: String, val ic: String, val h: Int, val go: String, val sub: String = "", val cdId: String = "")
fun cdItems(): List<CdI> {
    val td = today(); val lim = addDays(td, 366); val out = mutableListOf<CdI>()
    exams().filter { !it.done && it.tgl >= td && it.tgl <= lim }.forEach { out.add(CdI(it.tgl, exLabel(it.mapel), "cap", 32, "ujian")) }
    rems().filter { it.cat == "acara" }.forEach { r -> val d = remNext(r); if (d != null && d <= lim) out.add(CdI(d, r.t, "flag", 280, "ingat")) }
    vacs().forEach { v ->
        if (v.from > td && v.from <= lim) out.add(CdI(v.from, v.n, "palm", 160, "vac", tx("mulai")))
        else if (v.from <= td && v.to >= td) out.add(CdI(addDays(v.to, 1), tx("Masuk sekolah lagi"), "backpack", 200, "vac"))
    }
    cds().forEach { c -> if (c.d >= td) out.add(CdI(c.d, c.n, "hourglass", c.h, "cd", cdId = c.id)) }
    return out.sortedBy { it.d }
}
data class CalI(val k: String, val ic: String, val tone: String, val t: String, val sub: String, val go: String, val ref: String = "")
fun calItems(d: String): List<CalI> {
    val out = mutableListOf<CalI>(); val ms = ymdMs(d)
    vacOf(d)?.let { out.add(CalI("vac", "palm", "mint", it.n, tx("Libur"), "atur:libur")) }
    exams().filter { it.tgl == d && !it.done }.sortedBy { toMin(it.jam) }.forEach { out.add(CalI("ex", "cap", "warn", exLabel(it.mapel), hhmm(it.jam) + (if (it.catatan.isNotEmpty()) " · " + it.catatan else ""), "ujian")) }
    rems().forEach { r ->
        if (!(r.cat == "acara" || r.rep == "once")) return@forEach
        if (remOcc(r, ms, ms).isEmpty()) return@forEach
        val c = remCat(r.cat)
        out.add(CalI(if (r.cat == "acara") "ev" else "rem", c.ic, c.tone, r.t, hhmm(r.jam) + " · " + tx(c.n), "ingat"))
    }
    tasks().filter { !it.done && it.dl.take(10) == d }.forEach { out.add(CalI("task", "checks", "brand", it.n, tx("Deadline") + " " + hhmm(it.dl.drop(11).take(5)), "tugas")) }
    kasList().forEach { k -> if (kasDue(k, ms, ms).isNotEmpty() && !k.paid().contains(d)) out.add(CalI("kas", "wallet", "mint", k.n, rp(k.amt), "kas")) }
    cds().filter { it.d == d }.forEach { out.add(CalI("cd", "hourglass", "danger", it.n, tx("Hitung mundur"), "cd", it.id)) }
    return out
}

/* ---------- Ringkasan mingguan ---------- */
data class WeekR(val pts: Int, val tasks: Int, val late: Int, val best: Pair<String, Int>?, val exams: List<Exam>, val act: Int)
fun weekKey(d: String) = weekOf(d)[0]
fun weekReport(monday: String): WeekR {
    val start = ymdMs(monday); val end = start + 7 * DAY
    val L = logs().filter { val t = isoMs(it.t); t in start until end }
    val pts = L.filter { it.p > 0 }.sumOf { it.p }
    val ts = tasks().filter { it.done && it.at.isNotEmpty() && isoMs(it.at) in start until end }
    val days = HashMap<String, Int>(); L.filter { it.p > 0 }.forEach { val k = ymdOf(isoMs(it.t)); days[k] = (days[k] ?: 0) + it.p }
    val best = days.entries.maxByOrNull { it.value }?.let { it.key to it.value }
    val nS = addDays(monday, 7); val nE = addDays(monday, 14)
    return WeekR(pts, ts.size, ts.count { it.late }, best, exams().filter { !it.done && it.tgl >= nS && it.tgl < nE }.sortedBy { examAt(it) }, days.size)
}

/* ---------- Pencapaian ---------- */
data class Ach(val id: String, val e: String, val name: String, val desc: String, val goal: Int, val f: (AchSt) -> Int)
data class AchSt(val tasks: Int, val ontime: Int, val best: Int, val lvl: Int, val earned: Int, val studied: Int, val plan: Boolean, val kas: Int, val ttWeek: Int, val hw: Int, val grade: Boolean, val egg: Boolean)
fun achStats(): AchSt {
    val done = tasks().filter { it.done }
    val wk = HashMap<String, Int>(); ttObj().keys().forEach { d -> if (ttHas(d)) { val k = weekKey(d); wk[k] = (wk[k] ?: 0) + 1 } }
    return AchSt(done.size, done.count { it.dl.isNotEmpty() && !it.late }, bestStreak(), levelOf(earned).i + 1, earned, exams().count { it.studied },
        exams().any { it.topics().size >= 2 && it.topics().all { x -> x.done } }, kasPays().count { it.ontime }, wk.values.maxOrNull() ?: 0,
        tasks().count { it.hw }, grades().any { it.max > 0 && it.v / it.max >= .9 }, S.b("eggFound"))
}
val ACH = listOf(
    Ach("task1", "✅", "Langkah pertama", "Selesaikan 1 tugas", 1) { it.tasks }, Ach("task10", "📝", "Rajin mengerjakan", "Selesaikan 10 tugas", 10) { it.tasks },
    Ach("task50", "🚀", "Mesin tugas", "Selesaikan 50 tugas", 50) { it.tasks }, Ach("ontime10", "⏱️", "Tepat waktu", "10 tugas selesai sebelum deadline", 10) { it.ontime },
    Ach("streak3", "🔥", "Mulai panas", "Streak 3 hari", 3) { it.best }, Ach("streak7", "🌟", "Seminggu penuh", "Streak 7 hari", 7) { it.best },
    Ach("streak30", "👑", "Sebulan konsisten", "Streak 30 hari", 30) { it.best }, Ach("exam1", "🎯", "Siap ujian", "Belajar sebelum ujian", 1) { it.studied },
    Ach("plan", "🗺️", "Rencana tuntas", "Selesaikan semua topik rencana belajar satu ujian", 1) { if (it.plan) 1 else 0 },
    Ach("hw5", "🎒", "Tidak ada PR terlewat", "Catat 5 PR dari jadwal", 5) { it.hw }, Ach("kas5", "💰", "Bendahara teladan", "Bayar kas tepat waktu 5 kali", 5) { it.kas },
    Ach("ttweek", "📅", "Jadwal lengkap", "Isi jadwal 6 hari dalam satu minggu", 6) { it.ttWeek }, Ach("lvl3", "⬆️", "Naik kelas", "Capai level 3", 3) { it.lvl },
    Ach("pts1000", "💎", "Seribu poin", "Kumpulkan 1.000 poin", 1000) { it.earned }, Ach("grade90", "🏆", "Nilai gemilang", "Dapat nilai 90 atau lebih", 1) { if (it.grade) 1 else 0 },
    Ach("egg", "🥚", "Penjelajah", "Temukan rahasia remind+", 1) { if (it.egg) 1 else 0 })
fun achCount() = ACH.count { S.optJSONObject("ach")?.has(it.id) == true }
/** Buka pencapaian baru; kembalikan yang baru terbuka. */
fun achCheck(): List<Ach> {
    val st = achStats(); val got = ACH.filter { it.f(st) >= it.goal }
    val a = S.optJSONObject("ach")
    if (a == null) { val n = JSONObject(); got.forEach { n.put(it.id, nowIso()) }; S.put("ach", n); Store.saveLocal(); return emptyList() }
    val fresh = got.filter { !a.has(it.id) }
    if (fresh.isEmpty()) return emptyList()
    fresh.forEach { a.put(it.id, nowIso()) }; Store.persist()
    return fresh
}

/* ---------- Nilai ---------- */
fun gradeSubj() = subjs().filter { it.g }
fun pct(g: Grade) = if (g.max > 0) g.v / g.max * 100 else 0.0
fun gradeSubjFor(name: String) = gradeSubj().find { name.lowercase().contains(it.n.lowercase()) }

/* ---------- Pengingat terjadwal (dibunyikan oleh AlarmManager) ---------- */
data class Rmd(val id: String, val at: Long, val title: String, val body: String, val soft: Boolean = false)
fun reminderList(): List<Rmd> {
    val L = mutableListOf<Rmd>()
    fun push(c: Long, r: Rmd) { if (c == 0L || r.at >= c) L.add(r) }
    exams().filter { !it.done }.forEach { e -> push(e.c, Rmd("ex-${e.id}-${e.tgl}", examNight(e), T("Belajar malam ini: {0}", e.mapel), T("Ujian {0} besok, {1}. Ayo belajar sekarang!", e.mapel, fdt(examAt(e))))) }
    tasks().filter { !it.done && it.dl.isNotEmpty() }.forEach { t ->
        val d = dlMs(t) ?: return@forEach
        push(t.c, Rmd("dl-${t.id}-${t.dl}", d - RS.i("taskH", 24) * 3_600_000L, T("Deadline mendekat: {0}", t.n), T("Jatuh tempo {0}.", fdt(d))))
        push(t.c, Rmd("due-${t.id}-${t.dl}", d, T("Deadline sekarang: {0}", t.n), tx("Waktunya habis. Selesaikan secepatnya.")))
    }
    val td = today()
    kasList().forEach { k ->
        val p = k.paid()
        kasDue(k, now(), now() + 2 * DAY).filter { !p.contains(it) }.forEach { d ->
            push(k.c, Rmd("kas-${k.id}-$d", kasAt(k, d), if (d == td) T("Bayar {0} hari ini", k.n) else T("Bayar {0}", k.n), rp(k.amt) + " · " + kasSched(k) + "."))
            if (k.h1) push(k.c, Rmd("kas1-${k.id}-$d", atMs(addDays(d, -1), RS.s("exam", "19:00")), T("Besok bayar {0}", k.n), T("Siapkan {0} malam ini.", rp(k.amt))))
        }
    }
    val lead = RS.i("ttLead")
    if (lead > 0) listOf(td, addDays(td, 1)).forEach { d ->
        if (!ttHas(d) || vacOf(d) != null) return@forEach
        val day = ttDay(d)!!
        ttSlots(day).filter { !it.brk }.forEach { s ->
            val sub = subjOf(s.it.s)
            push(max(day.c, RS.l("ttAt")), Rmd("tt-$d-${s.i}-${s.it.s}-${s.a}", ymdMs(d) + (s.a - lead) * 60000L, subjName(s.it.s), T("Mulai {0}", fromMin(s.a)) + (if (sub != null && sub.t.isNotEmpty()) " · " + sub.t else ""), true))
        }
    }
    rems().forEach { r ->
        val dn = r.done()
        remOcc(r, now() - DAY, now() + 2 * DAY).filter { !dn.contains(it) }.forEach { d ->
            remTimes(r, d).forEachIndexed { i, (at, k) ->
                push(r.c, Rmd("rem-${r.id}-$d-$i", at, r.t, (if (k == "eve") tx("Besok") + " " else if (k == "pre") tx("Nanti") + " " else "") + hhmm(r.jam) + " · " + r.note.ifEmpty { tx(remCat(r.cat).n) }, true))
            }
        }
    }
    return L
}

/* ---------- Data widget (dibaca WidgetProvider.java, format sama dengan versi web) ---------- */
fun widgetData(): JSONObject {
    val td = today(); val days = JSONArray()
    for (k in 0..8) {
        val d = addDays(td, k); if (!ttHas(d) || vacOf(d) != null) continue
        val s = JSONArray()
        slotsOf(d).forEach { sl ->
            if (sl.brk) s.put(JSONObject().put("k", "b").put("a", sl.a).put("b", sl.b).put("n", tx(sl.it.l).ifEmpty { tx("Istirahat") }))
            else s.put(JSONObject().put("k", "l").put("a", sl.a).put("b", sl.b).put("n", subjName(sl.it.s)).put("t", subjOf(sl.it.s)?.t ?: "").put("note", sl.it.note)
                .put("c", hslHexStr(subjHue(sl.it.s))).put("x", if (ttExamFor(d, sl) != null) 1 else 0))
        }
        days.put(JSONObject().put("d", d).put("label", fdS(d)).put("s", s))
    }
    val P = "{0}"; val Q = "{1}"
    val L = JSONObject()
        .put("restToday", tx("Sisa jadwal hari ini")).put("lastOne", tx("Tidak ada pelajaran lagi setelah ini")).put("more", T("+{0} lagi", P))
        .put("setLoc", tx("Ketuk untuk atur lokasi cuaca")).put("here", tx("Lokasi saat ini"))
        .put("title", "remind+").put("now", tx("Sekarang")).put("next", tx("Berikutnya")).put("first", tx("Pelajaran pertama")).put("brk", tx("Istirahat"))
        .put("until", T("sampai {0}", P)).put("leftMin", T("sisa {0} menit", P)).put("startsIn", T("Mulai dalam {0}", P)).put("min", T("{0} menit", P)).put("hm", T("{0} jam {1} menit", P, Q))
        .put("leftOne", T("{0} pelajaran lagi hari ini", 1)).put("leftMany", T("{0} pelajaran lagi hari ini", P)).put("lessonsOne", T("{0} pelajaran", 1)).put("lessonsMany", T("{0} pelajaran", P))
        .put("tomorrow", tx("Besok")).put("exam", T("Ujian{0}", "")).put("empty", tx("Isi jadwal pelajaran agar pelajaran berikutnya tampil di sini."))
    WX_L().forEach { (k, v) -> L.put(k, v) }
    return JSONObject().put("v", 1).put("sep", TS).put("lang", I18n.lang).put("days", days).put("L", L)
}
fun WX_L() = linkedMapOf("w_clear" to tx("Cerah"), "w_mostly" to tx("Cerah berawan"), "w_partly" to tx("Berawan sebagian"), "w_cloudy" to tx("Berawan"), "w_fog" to tx("Berkabut"),
    "w_drizzle" to tx("Gerimis"), "w_rain" to tx("Hujan"), "w_heavy" to tx("Hujan lebat"), "w_snow" to tx("Salju"), "w_storm" to tx("Badai petir"))

/** Ringkasan pelajaran untuk Beranda, pratinjau widget & screensaver (sama dengan WidgetLogic.java). */
data class Main(val k: String, val s: Slot, val p: Float? = null, val extra: String = "", val lbl: String = "")
data class WModel(val date: String, val main: Main?, val rest: List<Slot>, val rt: String)
fun wxModel(date: String, nm: Int): WModel {
    fun after(sl: List<Slot>, x: Slot): List<Slot> { val o = sl.drop(sl.indexOf(x) + 1).toMutableList(); while (o.isNotEmpty() && o.last().brk) o.removeAt(o.size - 1); return o }
    val slots = if (ttHas(date) && vacOf(date) == null) slotsOf(date) else emptyList(); val les = slots.filter { !it.brk }
    if (les.isNotEmpty() && nm < les.last().b) {
        val cur = slots.find { nm >= it.a && nm < it.b }; val nextL = les.find { it.a >= (cur?.b ?: nm) }; val rt = tx("Sisa jadwal hari ini")
        if (cur == null && nm < slots[0].a) return WModel(date, Main("first", les[0], extra = T("Mulai dalam {0}", fmtDur(les[0].a - nm))), after(slots, les[0]), rt)
        if (cur != null && cur.brk) return WModel(date, Main("brk", cur), after(slots, cur), rt)
        if (cur != null) return WModel(date, Main("now", cur, (nm - cur.a).toFloat() / (cur.b - cur.a), T("sisa {0} menit", cur.b - nm)), after(slots, cur), rt)
        if (nextL != null) return WModel(date, Main("next", nextL), after(slots, nextL), rt)
    }
    for (k in 1..7) {
        val d = addDays(date, k); if (!ttHas(d) || vacOf(d) != null) continue
        val sl = slotsOf(d); val l2 = sl.filter { !it.brk }; if (l2.isEmpty()) continue
        val lbl = if (k == 1) tx("Besok") else fdS(d)
        return WModel(date, Main("day", l2[0], lbl = lbl), after(sl, l2[0]), lbl)
    }
    return WModel(date, null, emptyList(), "")
}

/* ---------- Teks riwayat dalam bahasa Inggris ---------- */
private val LOGRX = listOf<Pair<Regex, (MatchResult) -> String>>(
    Regex("^Tugas: (.*) \\(terlambat\\)$") to { m -> "Task: ${m.groupValues[1]} (late)" },
    Regex("^Tugas: (.*)$") to { m -> "Task: ${m.groupValues[1]}" },
    Regex("^Belajar (\\d+) menit: (.*)$") to { m -> "Studied ${m.groupValues[1]} min: ${m.groupValues[2]}" },
    Regex("^Belajar (\\d+) menit$") to { m -> "Studied ${m.groupValues[1]} min" },
    Regex("^Bonus belajar sebelum ujian: (.*)$") to { m -> "Pre-exam study bonus: ${m.groupValues[1]}" },
    Regex("^Bayar (.*) tepat waktu \\((.*)\\)$") to { m -> "Paid ${m.groupValues[1]} on time (${m.groupValues[2]})" },
    Regex("^Pengingat: (.*)$") to { m -> "Reminder: ${m.groupValues[1]}" },
    Regex("^Reward: (.*)$") to { m -> "Reward: ${tx(m.groupValues[1])}" },
    Regex("^Koreksi: manual$") to { _ -> "Adjustment: manual" },
    Regex("^Topik ujian: (.*)$") to { m -> "Exam topic: ${m.groupValues[1]}" },
    Regex("^Pembeku streak$") to { _ -> "Streak freeze" },
    Regex("^Koreksi: (.*)$") to { m -> "Adjustment: ${m.groupValues[1]}" })
fun logWhat(w: String): String { if (I18n.lang != "en") return w; for ((r, f) in LOGRX) { val m = r.find(w); if (m != null) return f(m) }; return w }

fun CoroutineScope.launch2(ms: Long, f: () -> Unit) = launch { delay(ms); f() }
