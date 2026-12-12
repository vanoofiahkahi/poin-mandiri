@file:OptIn(ExperimentalLayoutApi::class)

package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Kolom teks dengan saran nama mata pelajaran (seperti data-suggest di web). */
@Composable
fun SuggestField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "", onDone: (() -> Unit)? = null) {
    val p = P
    Column(modifier) {
        Field(label, value, onChange, placeholder = placeholder, onDone = onDone)
        val q = value.trim().lowercase()
        val m = if (q.isEmpty()) emptyList() else subjs().map { it.n }.filter { it.lowercase().contains(q) && it.lowercase() != q }.take(5)
        if (m.isNotEmpty()) FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            m.forEach { n -> Chip(n, "brand", "plus") { onChange(n) } }
        }
    }
}

@Composable
fun ExamsPage() {
    var tab by rememberSaveable { mutableStateOf("ujian") }
    Seg(listOf("ujian" to tx("Ujian"), "nilai" to tx("Nilai")), tab, { tab = it }, Modifier.padding(bottom = 16.dp))
    if (tab == "nilai") GradesView() else ExamList()
}

@Composable
private fun ExamList() {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val nw = live()
    var m by rememberSaveable { mutableStateOf("") }
    var tg by rememberSaveable { mutableStateOf(addDays(today(), 1)) }
    var jm by rememberSaveable { mutableStateOf("07:30") }
    var cat by rememberSaveable { mutableStateOf("") }
    var pick by remember { mutableStateOf(-1) }
    val add = {
        if (m.isNotBlank() && tg.isNotEmpty()) {
            val e = addExam(m.trim(), tg, jm.ifEmpty { "07:00" }, cat.trim())
            Store.toast(if (examNight(e) > now()) T("Ujian ditambah · pengingat {0}", fdt(examNight(e))) else tx("Ujian ditambah"))
            m = ""; cat = ""; pick = -1
        }
    }
    Card {
        H2(tx("Tambah jadwal ujian"))
        Sub(T("remind+ mengingatkan Anda belajar malam sebelumnya, jam {0}. Bonus +{1} poin kalau sudah belajar.", hhmm(RS.s("exam", "19:00")), RS.i("examBonus", 20)))
        FormRow(760, listOf(
            2f to { md -> SuggestField(tx("Mata pelajaran / materi"), m, { m = it }, md, tx("Contoh: Matematika – Trigonometri"), add) },
            1f to { md -> DateField(tx("Tanggal"), tg, { tg = it; pick = -1 }, md) },
            1f to { md -> TimeField(tx("Jam mulai"), jm, { jm = it }, md) }))
        val ls = slotsOf(tg).filter { !it.brk }
        if (ls.isNotEmpty()) FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Faint(tx("Dari jadwal:"), 13)
            ls.forEachIndexed { i, x ->
                val h = subjHue(x.it.s).toFloat(); val on = pick == i
                Row(Modifier.clip(RoundedCornerShape(99.dp)).background(Color.hsl(h, .7f, .55f).copy(alpha = if (on) .32f else .12f))
                    .border(if (on) 1.5.dp else 0.dp, Color.hsl(h, .7f, .55f), RoundedCornerShape(99.dp))
                    .clickable { m = subjName(x.it.s); jm = rawMin(x.a); pick = i }.padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(subjName(x.it.s), 13, FontWeight.Bold, max = 1); Spacer(Modifier.width(5.dp)); Faint(fromMin(x.a), 11)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        FormRow(640, listOf(
            2f to { md -> Field(tx("Catatan (opsional)"), cat, { cat = it }, md, placeholder = tx("Contoh: bab 4–6, bawa kalkulator")) },
            0f to { md -> Btn(tx("Tambah ujian"), add, md, kind = "grad", icon = "plus") }))
    }
    val up = exams().filter { !it.done }.sortedBy { examAt(it) }
    val past = exams().filter { it.done }.sortedByDescending { examAt(it) }.take(20)
    SecTitle(tx("Ujian mendatang"), up.size)
    if (up.isEmpty()) Card { Empty("cap", tx("Belum ada jadwal ujian"), tx("Tambahkan ujian agar remind+ bisa mengingatkan Anda belajar.")) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        up.forEach { e ->
            val at = examAt(e); val nt = examNight(e); val passed = at < nw
            val tp = e.topics()
            Item({ Lead("cap", "warn") }, actions = {
                if (!passed && Native.canAlarm(nt)) Btn(tx("Alarm"), { Native.alarm(ctx, nt, T("Belajar ujian {0}", e.mapel)) }, kind = "alarm", icon = "alarm", small = true)
                if (!passed && nt > nw) Btn(tx("Kalender"), { Native.calendar(ctx, "📚 " + T("Belajar untuk ujian {0}", e.mapel), nt, nt + 2 * 3_600_000L, T("Ujian {0} {1}", e.mapel, fdt(at)) + if (e.catatan.isNotEmpty()) ". " + e.catatan else "") }, kind = "ghost", icon = "cal", small = true)
                if (!passed) Btn(tx("Rencana"), { openPlan(e.id) }, kind = "soft", icon = "book", small = true)
                if (!e.studied && !passed) Btn(tx("Sudah belajar"), { examStudied(e.id) }, kind = "mint", icon = "check", small = true)
                if (passed) Btn(tx("Selesai"), { e.done = true; Store.persist() }, kind = "mint", icon = "check", small = true)
                IconBtn("cal", { JadSt.date.value = e.tgl; Nav.go("jadwal") })
                IconBtn("trash", { scope.launch { if (ask("Hapus jadwal ujian?", "Pengingat untuk ujian ini juga dihapus.", "Hapus", "danger")) { S.arr("exams").removeWhere { it.s("id") == e.id }; Store.persist() } } }, danger = true)
            }) {
                Txt(e.mapel, 16, FontWeight.Bold)
                Faint(fd(at) + " · " + hhmm(e.jam) + if (e.catatan.isNotEmpty()) " · " + e.catatan else "", 13, Modifier.padding(top = 2.dp))
                Meta {
                    if (!passed && examCount(e).isNotEmpty()) Chip(examCount(e), "warn")
                    if (tp.isNotEmpty()) Chip(T("{0}/{1} topik", tp.count { it.done }, tp.size), if (tp.all { it.done }) "mint" else "", "book")
                    if (passed) Chip(tx("Sudah lewat")) else DueChip(at)
                    if (e.studied) Chip(tx("Sudah belajar"), "mint", "check") else Chip(T("Belajar {0}", fdt(nt)), "", "bell")
                }
            }
        }
    }
    if (past.isNotEmpty()) {
        SecTitle(tx("Selesai"))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            past.forEach { e ->
                Item({ Lead("check", "mint") }, done = true, trailing = {
                    if (e.studied) Chip(tx("Belajar ✓"), "mint")
                    val sj = gradeSubjFor(e.mapel)
                    if (sj != null) Btn(tx("Isi nilai"), { openGrade(sj.id, e.mapel, e.tgl) }, kind = "ghost", icon = "trophy", small = true)
                    IconBtn("trash", { scope.launch { if (ask("Hapus jadwal ujian?", "Pengingat untuk ujian ini juga dihapus.", "Hapus", "danger")) { S.arr("exams").removeWhere { it.s("id") == e.id }; Store.persist() } } }, danger = true)
                }) { Txt(e.mapel, 15, FontWeight.Bold); Faint(fd(examAt(e)), 13) }
            }
        }
    }
}

/* ---------- Rencana belajar per ujian ---------- */
fun openPlan(id: String) {
    Pop.open { close ->
        val p = P
        live()
        val e = exams().find { it.id == id } ?: run { close(); return@open }
        var nt by remember { mutableStateOf("") }
        val addT = {
            if (nt.isNotBlank()) { e.topicsArr.put(JSONObject().put("id", uid()).put("n", nt.trim()).put("d", "").put("done", false)); planSpread(e); Store.persist(); nt = "" }
        }
        val t = e.topics(); val dn = t.count { it.done }
        Modal(T("Rencana belajar: {0}", e.mapel), close, wide = true, actions = { Btn(tx("Selesai"), close, kind = "grad") }) {
            FormRow(520, listOf(
                2f to { md -> Field(tx("Topik / bab"), nt, { nt = it }, md, placeholder = tx("Contoh: Bab 3 – Sel"), onDone = addT) },
                0f to { md -> Btn(tx("Tambah"), addT, md, kind = "soft", icon = "plus") }))
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Chip(examCount(e).ifEmpty { fd(examAt(e)) }, "warn", "cap"); Spacer(Modifier.width(10.dp)); Faint(T("{0}/{1} topik selesai", dn, t.size), 13)
            }
            if (t.isNotEmpty()) Bar(dn.toFloat() / t.size, Modifier.padding(vertical = 12.dp))
            if (t.isEmpty()) Faint(tx("Tulis bab atau materi yang perlu dipelajari, lalu remind+ membaginya ke hari-hari sebelum ujian."), 14, Modifier.padding(top = 12.dp))
            t.forEachIndexed { i, x ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Check(x.done, { topicToggle(e, x); if (x.done) Store.toast(T("+{0} poin", 5)) })
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(x.n, 15, FontWeight.Bold, if (x.done) p.text3 else p.text)
                        Faint(if (x.d.isNotEmpty()) fdS(x.d) else tx("Belum dijadwalkan"), 13)
                    }
                    IconBtn("x", { e.topicsArr.remove(i); planSpread(e); Store.persist() }, danger = true)
                }
            }
            Btn(tx("Bagi ulang ke hari-hari"), { planSpread(e); Store.persist(); Store.toast(tx("Topik dibagi ulang")) }, Modifier.padding(top = 12.dp), kind = "ghost", icon = "refresh", small = true)
        }
    }
}

/* ---------- Nilai ---------- */
fun openGrade(sid: String? = null, name: String = "", date: String = "") {
    val subs = gradeSubj()
    if (subs.isEmpty()) { Store.toast(tx("Aktifkan nilai di mata pelajaran dulu")); return }
    Pop.open { close ->
        var s by remember { mutableStateOf(sid ?: subs[0].id) }
        var n by remember { mutableStateOf(name) }
        var v by remember { mutableStateOf("") }
        var mx by remember { mutableStateOf("100") }
        var d by remember { mutableStateOf(date.ifEmpty { today() }) }
        Modal(tx("Tambah nilai"), close, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Simpan"), {
                val vv = v.replace(',', '.').toDoubleOrNull(); val mm = mx.replace(',', '.').toDoubleOrNull() ?: 0.0
                if (vv != null && mm > 0) {
                    S.arr("grades").put(JSONObject().put("id", uid()).put("s", s).put("n", n.trim().ifEmpty { tx("Penilaian") }).put("v", vv).put("max", mm).put("d", d))
                    Store.persist(); close(); Store.toast(tx("Nilai disimpan"))
                }
            }, kind = "grad")
        }) {
            SelectField(tx("Mata pelajaran"), subs.map { it.id to it.n }, s, { s = it }, Modifier.padding(bottom = 14.dp))
            Field(tx("Nama penilaian"), n, { n = it }, Modifier.padding(bottom = 14.dp), placeholder = tx("Contoh: Ulangan Bab 3"))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                Field(tx("Nilai yang didapat"), v, { v = it }, Modifier.weight(1f), placeholder = "85", number = true)
                Field(tx("Nilai maksimal"), mx, { mx = it }, Modifier.weight(1f), number = true)
            }
            DateField(tx("Tanggal"), d, { d = it })
        }
    }
}

@Composable
fun Spark(vals: List<Double>, color: Color, modifier: Modifier = Modifier) {
    if (vals.size < 2) return
    Canvas(modifier.width(120.dp).height(34.dp)) {
        val mn = minOf(vals.min(), 60.0); val mx = maxOf(vals.max(), 100.0); val k = (mx - mn).takeIf { it != 0.0 } ?: 1.0
        val path = Path()
        vals.forEachIndexed { i, v ->
            val o = Offset((i.toFloat() / (vals.size - 1)) * size.width, (size.height - 3.dp.toPx() - ((v - mn) / k).toFloat() * (size.height - 6.dp.toPx())))
            if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
        }
        drawPath(path, color, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun GradesView() {
    val p = P
    live()
    val subs = gradeSubj()
    if (subs.isEmpty()) {
        Card {
            Empty("trophy", tx("Pelacak nilai belum aktif"), tx("Pilih mata pelajaran yang nilainya ingin kamu catat. Mapel lain tidak ikut tampil."))
            Btn(tx("Pilih mata pelajaran"), { openSubjects() }, Modifier.align(Alignment.CenterHorizontally), kind = "grad", icon = "book", small = true)
        }
        return
    }
    val G = grades()
    val all = G.filter { g -> subs.any { it.id == g.s } }
    val avg = if (all.isNotEmpty()) all.sumOf { pct(it) } / all.size else 0.0
    Card {
        CardHead(tx("Nilai"), if (all.isNotEmpty()) T("Rata-rata semua: {0}", String.format(I18n.locale, "%.1f", avg)) else tx("Belum ada nilai")) {
            IconBtn("book", { openSubjects() }); Btn(tx("Nilai"), { openGrade() }, kind = "grad", icon = "plus", small = true)
        }
    }
    Spacer(Modifier.height(14.dp))
    BoxWithConstraints {
        val cols = if (maxWidth >= 980.dp) 3 else if (maxWidth >= 620.dp) 2 else 1
        Grid(cols, 14.dp, content = subs.map { s -> @Composable { md: Modifier ->
            val g = G.filter { it.s == s.id }.sortedBy { it.d }
            val a = if (g.isNotEmpty()) g.sumOf { pct(it) } / g.size else null
            val trend = if (g.size >= 2) pct(g.last()) - pct(g[g.size - 2]) else 0.0
            val col = Color.hsl(s.h.toFloat(), .72f, if (p.dark) .66f else .45f)
            Card(md) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Txt(s.n, 15, FontWeight.Bold, max = 2); Faint(T("{0} nilai", g.size), 12) }
                    Column(horizontalAlignment = Alignment.End) {
                        Txt(a?.let { String.format(I18n.locale, "%.1f", it) } ?: "–", 26, FontWeight.ExtraBold, col)
                        if (g.size >= 2) Txt((if (trend >= 0) "▲ " else "▼ ") + String.format(I18n.locale, "%.1f", kotlin.math.abs(trend)), 12, FontWeight.Bold, if (trend >= 0) p.mint else p.danger)
                    }
                }
                Spark(g.takeLast(10).map { pct(it) }, col, Modifier.padding(vertical = 8.dp))
                if (g.isEmpty()) Faint(tx("Belum ada nilai"), 13)
                g.takeLast(5).reversed().forEach { x ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Txt(x.n, 14, FontWeight.SemiBold, max = 1); Faint(fdShort(x.d), 11) }
                        Txt(fmt(x.v), 15, FontWeight.ExtraBold); Faint("/" + fmt(x.max), 12); Spacer(Modifier.width(8.dp))
                        IconBtn("x", {
                            val arr = S.arr("grades"); val i = arr.objs().indexOfFirst { it.s("id") == x.id }
                            if (i >= 0) { val old = arr.getJSONObject(i); arr.remove(i); Store.persist()
                                Store.toast(tx("Nilai dihapus"), tx("Batalkan")) { S.put("grades", S.arr("grades").insert(i, old)); Store.persist() } }
                        }, danger = true)
                    }
                }
                Btn(tx("Tambah nilai"), { openGrade(s.id) }, Modifier.padding(top = 10.dp), kind = "ghost", icon = "plus", small = true)
            }
        } })
    }
}
