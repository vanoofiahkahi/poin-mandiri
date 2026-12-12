@file:OptIn(ExperimentalLayoutApi::class)

package io.github.vanoofiahkahi.remindplus.ui

import android.Manifest
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.launch

/* ================= Beranda ================= */
val HOME_TABS = listOf(Triple("utama", "Utama", "home"), Triple("kalender", "Kalender", "cal"), Triple("agenda", "Agenda", "bell"), Triple("statistik", "Statistik", "spark"))

@Composable
fun HomeTabs() {
    val t = live()
    val nAg = homeAgenda().count { it.at - t < 3 * DAY }
    val p = P
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2).border(1.dp, p.line, RoundedCornerShape(16.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        HOME_TABS.forEach { (k, n, ic) ->
            val on = Nav.homeTab.value == k
            Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) (if (p.dark) p.surface3 else p.surface) else Color.Transparent)
                .clickable { Nav.setHomeTab(k) }.padding(vertical = 9.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Ic(ic, 17.dp, if (on) p.brand else p.text3); Spacer(Modifier.width(6.dp))
                Txt(tx(n), 13, if (on) FontWeight.Bold else FontWeight.SemiBold, if (on) p.text else p.text2, max = 1)
                if (k == "agenda" && nAg > 0) { Spacer(Modifier.width(4.dp)); Box(Modifier.clip(RoundedCornerShape(99.dp)).background(p.danger).padding(horizontal = 5.dp)) { Txt("$nAg", 11, FontWeight.Bold, Color.White) } }
            }
        }
    }
}

@Composable
fun HomePage() {
    live()
    LaunchedEffect(Unit) { if (!S.b("onb")) { kotlinx.coroutines.delay(900); if (Pop.stack.isEmpty() && !S.b("onb")) openGuide() } }
    val order = HOME_TABS.map { it.first }
    AnimatedContent(Nav.homeTab.value, transitionSpec = {
        val dir = if (order.indexOf(targetState) > order.indexOf(initialState)) 1 else -1
        (fadeIn(tween(220)) + slideInHorizontally(spring(.85f, 380f)) { dir * it / 10 }) togetherWith fadeOut(tween(120))
    }, label = "ht") { tab ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (tab) {
                "kalender" -> CalendarCard()
                "agenda" -> { CdCard(); AgendaCard() }
                "statistik" -> StatsTab()
                else -> UtamaTab()
            }
        }
    }
}

/* ---------- Utama ---------- */
@Composable
private fun UtamaTab() {
    StartCard()
    TtWidget()
    BoxWithConstraints {
        if (maxWidth >= 720.dp) Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Hero(Modifier.weight(1.2f).fillMaxHeight()); LevelCard(Modifier.weight(1f).fillMaxHeight())
        } else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { Hero(Modifier.fillMaxWidth()); LevelCard(Modifier) }
    }
    PlanCard()
    WeekCard()
}

data class Step(val k: String, val ic: String, val t: String, val done: Boolean, val go: () -> Unit)
fun startSteps() = listOf(
    Step("notif", "bell", "Izinkan notifikasi", Native.notifPermission() == "granted") { Nav.go("atur:ingat") },
    Step("photo", "user", "Pasang foto profil & nama", S.obj("profile").has("av")) { Nav.go("atur:akun") },
    Step("tt", "cal", "Isi jadwal pelajaran", ttObj().keys().asSequence().any { ttHas(it) }) { Nav.go("jadwal") },
    Step("task", "checks", "Tambah tugas pertama", S.arr("tasks").length() > 0) { Nav.go("tugas") },
    Step("exam", "cap", "Catat jadwal ujian", S.arr("exams").length() > 0) { Nav.go("ujian") })

@Composable
private fun StartCard() {
    val p = P
    if (S.b("onbHide")) return
    val st = startSteps(); val n = st.count { it.done }
    if (n == st.size) return
    Card {
        CardHead(tx("Mulai di sini"), T("{0} dari {1} langkah selesai", n, st.size)) {
            IconBtn("info", { openGuide() })
            IconBtn("x", { S.put("onbHide", true); Store.persist(); Store.toast(tx("Panduan bisa dibuka lagi dari Atur → Tentang")) })
        }
        Bar(n / st.size.toFloat(), Modifier.padding(bottom = 12.dp))
        st.forEach { s ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = !s.done) { s.go() }.padding(vertical = 9.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(if (s.done) p.mint else p.surface3), contentAlignment = Alignment.Center) { Ic(if (s.done) "check" else s.ic, 16.dp, if (s.done) Color.White else p.text2) }
                Spacer(Modifier.width(12.dp))
                Txt(tx(s.t), 15, FontWeight.SemiBold, if (s.done) p.text3 else p.text, modifier = Modifier.weight(1f))
                if (!s.done) Ic("chevr", 18.dp, p.text3)
            }
        }
    }
}

/* ---------- Kartu jadwal berikutnya ---------- */
@Composable
fun TtWidget() {
    val p = P
    val t = live()
    val td = today(); val nm = nowMin()
    @Composable fun lesson(s: Slot, d: String, kind: String) {
        val sub = subjOf(s.it.s); val ex = ttExamFor(d, s); val note = s.it.note
        val h = subjHue(s.it.s).toFloat()
        val col = Color.hsl(h, .72f, if (p.dark) .66f else .45f)
        Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(Color.hsl(h, .7f, if (p.dark) .5f else .55f).copy(alpha = if (p.dark) .13f else .10f))
            .border(1.dp, col.copy(alpha = .3f), RoundedCornerShape(16.dp)).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (kind == "now") { Box(Modifier.size(8.dp).clip(CircleShape).background(p.danger)); Spacer(Modifier.width(6.dp)) }
                Txt(when (kind) { "now" -> tx("Sekarang"); "next" -> tx("Berikutnya"); "first" -> tx("Pelajaran pertama"); else -> kind }, 12, FontWeight.ExtraBold, col, modifier = Modifier.weight(1f))
                Txt(fromMin(s.a) + "–" + fromMin(s.b), 12, FontWeight.Bold, p.text2)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Txt(subjName(s.it.s), 18, FontWeight.ExtraBold, modifier = Modifier.weight(1f, fill = false))
                if (ex != null) { Spacer(Modifier.width(8.dp)); Chip(tx("Ujian"), "warn", "cap") }
            }
            if ((sub != null && sub.t.isNotEmpty()) || note.isNotEmpty()) Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (sub != null && sub.t.isNotEmpty()) Muted(sub.t, 13, Modifier.weight(1f, fill = false), max = 1)
                if (note.isNotEmpty()) { Spacer(Modifier.width(8.dp)); Ic("pencil", 13.dp, p.warn); Spacer(Modifier.width(3.dp)); Txt(note, 13, FontWeight.SemiBold, p.warn, max = 1) }
            }
            if (kind == "now") {
                val pr = ((nm - s.a).toFloat() / (s.b - s.a)).coerceIn(0f, 1f)
                Bar(pr, Modifier.padding(top = 10.dp))
                Faint(T("sisa {0} menit", s.b - nm), 12, Modifier.padding(top = 4.dp))
            }
        }
    }
    @Composable fun wrap(sub: String, body: @Composable () -> Unit) {
        Card(onClick = { Nav.go("jadwal") }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Lead("cal", "brand", 32.dp); Spacer(Modifier.width(10.dp))
                Txt(tx("Jadwal berikutnya"), 15, FontWeight.ExtraBold); Spacer(Modifier.width(8.dp))
                Faint(sub, 13, Modifier.weight(1f), max = 1); Ic("chevr", 18.dp, p.text3)
            }
            body()
        }
    }
    val vc = vacNow()
    if (vc != null) {
        val left = dayDiff(ymdMs(vc.to)) + 1
        wrap(tx("Mode libur")) {
            Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.mintSoft).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic("palm", 26.dp, p.mint); Spacer(Modifier.width(12.dp))
                Column { Txt(vc.n, 16, FontWeight.ExtraBold); Muted(T("Libur sampai {0}", fdS(vc.to)) + " · " + if (left == 1) tx("hari terakhir") else T("sisa {0} hari", left), 13) }
            }
            for (k in 1..30) { val d = addDays(vc.to, k); if (!ttHas(d) || vacOf(d) != null) continue; val l2 = slotsOf(d).filter { !it.brk }; if (l2.isNotEmpty()) { lesson(l2[0], d, fdS(d)); break } }
        }
        return
    }
    val slots = slotsOf(td); val les = slots.filter { !it.brk }
    if (les.isNotEmpty() && nm < les.last().b) {
        val cur = slots.find { nm >= it.a && nm < it.b }
        val nextL = les.find { it.a >= (cur?.b ?: nm) }
        val left = les.count { it.b > nm }
        wrap(T("{0} pelajaran lagi hari ini", left)) {
            if (cur == null && nm < slots[0].a) { lesson(les[0], td, "first"); Faint(T("Mulai dalam {0}", fmtDur(les[0].a - nm)), 13, Modifier.padding(top = 8.dp)) }
            else if (cur != null && cur.brk) {
                Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.surface2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(p.mint)); Spacer(Modifier.width(8.dp))
                    Txt(tx(cur.it.l).ifEmpty { tx("Istirahat") }, 15, FontWeight.Bold, modifier = Modifier.weight(1f)); Muted(T("sampai {0}", fromMin(cur.b)), 13)
                }
                if (nextL != null) lesson(nextL, td, "next")
            } else if (cur != null) { lesson(cur, td, "now"); if ((nm - cur.a).toFloat() / (cur.b - cur.a) >= .5f && nextL != null) lesson(nextL, td, "next") }
            else if (nextL != null) lesson(nextL, td, "next")
        }
        return
    }
    for (k in 1..7) {
        val d = addDays(td, k); if (!ttHas(d)) continue
        val l2 = slotsOf(d).filter { !it.brk }; if (l2.isEmpty()) continue
        wrap(T("{0} pelajaran", l2.size)) { lesson(l2[0], d, if (k == 1) tx("Besok") else fdS(d)) }
        return
    }
    wrap("") { Muted(tx("Isi jadwal pelajaran agar pelajaran berikutnya tampil di sini."), 14, Modifier.padding(top = 8.dp)) }
    @Suppress("UNUSED_EXPRESSION") t
}

@Composable
private fun Hero(modifier: Modifier) {
    val bal by animateIntAsState(balance, tween(900), label = "bal")
    Column(modifier.clip(RoundedCornerShape(26.dp)).background(P.grad).padding(24.dp)) {
        Txt(tx("Saldo poin"), 14, FontWeight.Bold, Color.White.copy(alpha = .85f))
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
            Txt(fmt(bal), 48, FontWeight.ExtraBold, Color.White, max = 1, lh = 54); Spacer(Modifier.width(8.dp))
            Txt(tx("poin"), 16, FontWeight.Bold, Color.White.copy(alpha = .8f), modifier = Modifier.padding(bottom = 9.dp))
        }
        Txt(T("Total didapat {0} poin", fmt(earned)), 14, c = Color.White.copy(alpha = .82f))
        Spacer(Modifier.weight(1f).heightIn(min = 18.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Btn(tx("Tambah tugas"), { Nav.go("tugas") }, kind = "white", icon = "plus")
            Btn(tx("Lihat jadwal"), { Nav.go("jadwal") }, kind = "glass", icon = "cal")
        }
    }
}

@Composable
fun Ring(f: Float, size: androidx.compose.ui.unit.Dp, stroke: Float = 9f, content: @Composable () -> Unit) {
    val p = P
    val v by animateFloatAsState(f.coerceIn(0f, 1f), spring(.8f, 60f), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = stroke.dp.toPx(); val r = this.size.minDimension / 2 - sw / 2
            drawCircle(p.surface3, r, style = Stroke(sw))
            drawArc(androidx.compose.ui.graphics.Brush.linearGradient(listOf(p.a0, p.g2, p.g3)), -90f, 360f * v, false, Offset(sw / 2, sw / 2), Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
private fun LevelCard(modifier: Modifier) {
    val p = P
    val scope = rememberCoroutineScope()
    val lv = levelOf(earned); val cur = lv.cur; val next = lv.next
    val pct = if (next != null) ((earned - cur.i("min")).toFloat() / (next.i("min") - cur.i("min"))).coerceAtMost(1f) else 1f
    val st = streak(); val fz = freezeState()
    Card(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ring(pct, 96.dp) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Faint(tx("Level"), 11); Txt("${lv.i + 1}", 26, FontWeight.ExtraBold, lh = 28) } }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Txt(tx(cur.s("n")), 20, FontWeight.ExtraBold)
                Muted(if (next != null) T("{0} poin lagi menuju {1}", fmt(next.i("min") - earned), tx(next.s("n"))) else tx("Level tertinggi tercapai"), 13, Modifier.padding(top = 2.dp, bottom = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip((if (st > 0) T("{0} hari beruntun", st) else tx("Mulai streak hari ini")) + if (fz.frozen) " ❄️" else "", if (st > 0) "danger" else "", "flame")
                    Chip("🏅 ${achCount()}/${ACH.size}", "brand") { Nav.go("atur:ach") }
                    if (fz.can) Chip("❄️ " + T("Lindungi · {0} poin", FREEZE_COST), "brand") {
                        scope.launch {
                            if (balance < FREEZE_COST) { Store.toast(T("Butuh {0} poin", FREEZE_COST)); return@launch }
                            if (!ask("Lindungi streak hari ini?", T("{0} poin dipakai agar streak {1} hari tetap aman walau hari ini tidak belajar. Maksimal 2 kali per minggu.", FREEZE_COST, streak()), "Lindungi")) return@launch
                            doFreeze(); Store.toast(tx("❄️ Streak aman hari ini"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard() {
    val p = P
    val tt = todayTopics(); if (tt.isEmpty()) return
    val td = today()
    Card {
        CardHead(tx("Rencana belajar hari ini")) { Faint(T("{0} topik", tt.size), 13) }
        tt.take(6).forEach { (e, x) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Check(false, { topicToggle(e, x); Store.toast(T("+{0} poin", 5)) })
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt(x.n, 15, FontWeight.Bold)
                    Muted(exLabel(e.mapel) + " · " + examCount(e) + if (x.d < td) " · " + tx("tertunda") else "", 13)
                }
            }
        }
    }
}

fun reportMonday(): String { val d = today(); return if (dow(d) == 0) weekKey(d) else addDays(weekKey(d), -7) }

@Composable
private fun WeekCard() {
    val n = java.time.LocalDateTime.now(ZONE)
    val dw = n.dayOfWeek.value % 7
    if (!((dw == 0 && n.hour >= 15) || dw == 1)) return
    val mon = reportMonday()
    if (S.s("wkSeen") == mon) return
    val r = weekReport(mon)
    Card {
        CardHead(tx("Ringkasan minggu ini"), fdS(mon) + " – " + fdS(addDays(mon, 6))) { IconBtn("x", { S.put("wkSeen", mon); Store.persist() }) }
        WeekStats(listOf("+" + fmt(r.pts) to tx("poin"), "${r.act}" to tx("hari aktif"), "${r.tasks}" to tx("tugas selesai"), "${r.exams.size}" to tx("ujian minggu depan")))
        Btn(tx("Lihat ringkasan lengkap"), { openWeek(mon) }, Modifier.padding(top = 12.dp), kind = "soft", icon = "history", small = true)
    }
}
@Composable
fun WeekStats(items: List<Pair<String, String>>) {
    val p = P
    Grid(if (items.size > 2) 2 else items.size, 10.dp, content = items.map { (v, l) -> @Composable { m: Modifier ->
        Column(m.clip(RoundedCornerShape(14.dp)).background(p.surface2).padding(12.dp)) { Txt(v, 22, FontWeight.ExtraBold, max = 1); Muted(l, 12, max = 2) }
    } })
}

fun openWeek(mon0: String) {
    Pop.open { close ->
        var mon by remember { mutableStateOf(mon0) }
        val r = weekReport(mon)
        val canNext = addDays(mon, 7) <= weekKey(today())
        Modal(tx("Ringkasan mingguan"), close, wide = true, actions = { Btn(tx("Tutup"), close, kind = "grad") }) {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("chevl", { mon = addDays(mon, -7) })
                Txt(fdS(mon) + " – " + fdS(addDays(mon, 6)), 14, FontWeight.Bold, modifier = Modifier.weight(1f), lh = 18).let { }
                IconBtn("chevr", { mon = addDays(mon, 7) }, enabled = canNext)
            }
            WeekStats(listOf("+" + fmt(r.pts) to tx("poin"), "${r.act}" to tx("hari aktif"), "${r.tasks}" to T("tugas selesai · {0} terlambat", r.late),
                (r.best?.let { fmt(it.second) } ?: "0") to (r.best?.let { T("hari terbaik: {0}", fdS(it.first)) } ?: tx("hari terbaik"))))
            Txt(tx("Ujian minggu depan"), 15, FontWeight.ExtraBold, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
            if (r.exams.isEmpty()) Faint(tx("Tidak ada ujian minggu depan."), 14)
            r.exams.forEach { e ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Lead("cap", "warn", 34.dp); Spacer(Modifier.width(10.dp))
                    Column { Txt(e.mapel, 15, FontWeight.Bold); Muted(fd(examAt(e)) + " · " + hhmm(e.jam), 13) }
                }
            }
        }
    }
}

/* ---------- Panduan pengguna baru ---------- */
val GUIDE = listOf(
    Triple("spark", "Selamat datang di remind+", "Teman belajar yang mengingatkan ujian, tugas, dan jadwalmu, sekaligus memberi poin untuk setiap usaha. Ikuti panduan singkat ini, cuma 1 menit."),
    Triple("checks", "Tugas & poin", "Tambahkan tugas di menu Tugas dan pilih tingkat kesulitannya. Centang saat selesai untuk dapat poin. Makin rajin, makin tinggi levelmu."),
    Triple("cap", "Ujian & rencana belajar", "Catat jadwal ujian di menu Ujian. remind+ mengingatkan belajar malam sebelumnya, dan tombol Rencana membagi bab yang harus dipelajari ke hari-hari sebelum ujian."),
    Triple("cal", "Jadwal pelajaran", "Isi jadwal per hari di menu Jadwal. Jadwal minggu lalu bisa disalin dengan sekali ketuk. Pelajaran sekarang dan berikutnya tampil di Beranda."),
    Triple("bell", "Pengingat & uang kas", "Menu Ingat untuk hal di luar pelajaran: bawa baju olahraga, acara sekolah, ulang tahun teman. Menu Kas mengingatkan bayar uang kas."),
    Triple("alarm", "Nyalakan notifikasi", "Supaya pengingat benar-benar berbunyi, izinkan notifikasi untuk remind+."),
    Triple("trophy", "Siap mulai!", "Ikuti daftar \"Mulai di sini\" di Beranda untuk langkah pertamamu. Panduan ini bisa dibuka lagi kapan saja dari Atur → Tentang."))

/** Diisi MainActivity: minta izin runtime. */
object Perm {
    var request: (perms: Array<String>, done: (Boolean) -> Unit) -> Unit = { _, d -> d(false) }
    val notifTick = mutableIntStateOf(0)
    fun notif(done: (Boolean) -> Unit = {}) {
        if (Build.VERSION.SDK_INT >= 33) request(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) { notifTick.intValue++; done(it) }
        else { notifTick.intValue++; done(Native.notifPermission() == "granted") }
    }
}

fun openGuide() {
    Pop.open { close ->
        val p = P
        var i by remember { mutableIntStateOf(0) }
        var dir by remember { mutableIntStateOf(1) }
        val finish = { close(); if (!S.b("onb")) { S.put("onb", 1); Store.persist() } }
        Modal(null, finish) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (i < GUIDE.size - 1) Txt(tx("Lewati"), 14, FontWeight.Bold, p.text2, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { finish() }.padding(6.dp))
                else Spacer(Modifier.height(30.dp))
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 270.dp).pointerInput(Unit) {
                var dx = 0f
                detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
                    if (dx < -60 && i < GUIDE.size - 1) { dir = 1; i++ } else if (dx > 60 && i > 0) { dir = -1; i-- }
                }) { _, d -> dx += d }
            }) {
                AnimatedContent(i, transitionSpec = { (fadeIn() + slideInHorizontally { dir * it / 6 }) togetherWith fadeOut() }, label = "gd") { k ->
                    val (ic, t, d) = GUIDE[k]
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(p.grad), contentAlignment = Alignment.Center) { Ic(ic, 40.dp, Color.White) }
                        Txt(tx(t), 22, FontWeight.ExtraBold, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)).let { }
                        Txt(tx(d), 15, c = p.text2, modifier = Modifier.fillMaxWidth(), lh = 22)
                        if (ic == "alarm") {
                            Perm.notifTick.intValue
                            Spacer(Modifier.height(14.dp))
                            if (Native.notifPermission() == "granted") Chip(tx("Notifikasi sudah aktif"), "mint", "check")
                            else Btn(tx("Izinkan notifikasi"), { Perm.notif { if (it) Store.toast(tx("Notifikasi aktif")) } }, kind = "grad", icon = "bell", small = true)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center) {
                GUIDE.indices.forEach { k -> Box(Modifier.padding(3.dp).size(if (k == i) 22.dp else 7.dp, 7.dp).clip(RoundedCornerShape(99.dp)).background(if (k == i) p.brand else p.line2)) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (i > 0) Btn(tx("Kembali"), { dir = -1; i-- }, kind = "ghost", icon = "chevl", small = true)
                Spacer(Modifier.weight(1f))
                Btn(if (i == GUIDE.size - 1) tx("Mulai") else tx("Lanjut"), { if (i < GUIDE.size - 1) { dir = 1; i++ } else finish() }, kind = "grad", icon = if (i == GUIDE.size - 1) "check" else "chevr")
            }
        }
    }
}

/* ---------- Kalender bulanan ---------- */
object CalSt { val sel = mutableStateOf(today()); val month = mutableStateOf(today().take(7)) }
fun calDays(ym: String): List<String> {
    val first = ld("$ym-01"); val start = first.minusDays(((first.dayOfWeek.value + 6) % 7).toLong())
    val last = first.plusMonths(1).minusDays(1)
    val out = mutableListOf<String>(); var d = start
    while (!d.isAfter(last) || out.size % 7 != 0) { out.add(d.toString()); d = d.plusDays(1) }
    return out
}
fun calShift(ym: String, n: Int) = ld("$ym-01").plusMonths(n.toLong()).toString().take(7)
fun kindColor(k: String, p: Pal) = when (k) { "ex" -> p.warn; "ev" -> Color(0xFFB57CFF); "task" -> p.brand; "kas" -> p.mint; "vac" -> p.mint; "cd" -> p.danger; "rem" -> Color(0xFF4EA8FF); else -> p.text3 }

@Composable
fun CalendarCard() {
    val p = P
    live()
    var dir by remember { mutableIntStateOf(0) }
    val move = { n: Int -> dir = n; CalSt.month.value = calShift(CalSt.month.value, n); val t = today(); CalSt.sel.value = if (t.take(7) == CalSt.month.value) t else CalSt.month.value + "-01" }
    Card(pad = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
            IconBtn("chevl", { move(-1) })
            Txt(monthYear(CalSt.month.value + "-01"), 18, FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(horizontal = 6.dp), max = 1).let { }
            IconBtn("chevr", { move(1) }); Spacer(Modifier.width(8.dp))
            Btn(tx("Hari ini"), { val t = today(); dir = if (t > CalSt.sel.value) 1 else -1; CalSt.sel.value = t; CalSt.month.value = t.take(7) }, kind = "ghost", small = true)
        }
        Row(Modifier.fillMaxWidth()) { listOf(1, 2, 3, 4, 5, 6, 0).forEach { Txt(HARI_S[it], 12, FontWeight.Bold, if (it == 0) p.danger else p.text3, modifier = Modifier.weight(1f), max = 1).let { } } }
        AnimatedContent(CalSt.month.value, transitionSpec = { (fadeIn() + slideInHorizontally { dir * it / 8 }) togetherWith fadeOut() }, label = "cal",
            modifier = Modifier.pointerInput(Unit) {
                var dx = 0f
                detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (dx < -70) move(1) else if (dx > 70) move(-1) }) { _, d -> dx += d }
            }) { ym ->
            val days = calDays(ym); val td = today()
            Column(Modifier.padding(top = 6.dp)) {
                days.chunked(7).forEach { wk ->
                    Row(Modifier.fillMaxWidth()) {
                        wk.forEachIndexed { i, d ->
                            val it2 = calItems(d).filter { it.k != "vac" }; val out = d.take(7) != ym; val v = vacOf(d)
                            val kinds = it2.map { it.k }.distinct().take(4)
                            val on = d == CalSt.sel.value
                            Column(Modifier.weight(1f).heightIn(min = 64.dp).padding(1.5.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (on) p.brandSoft else if (v != null) p.mintSoft else Color.Transparent)
                                .border(if (d == td) 1.5.dp else 0.dp, if (d == td) p.brand else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable { dir = if (d > CalSt.sel.value) 1 else -1; CalSt.sel.value = d; if (d.take(7) != ym) CalSt.month.value = d.take(7) }
                                .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Txt("${d.substring(8).toInt()}", 14, if (d == td || on) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    (if (on) p.brand else if (dow(d) == 0) p.danger else p.text).copy(alpha = if (out) .35f else 1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 2.dp)) {
                                    kinds.forEach { k -> Box(Modifier.size(5.dp).clip(CircleShape).background(kindColor(k, p))) }
                                    if (kinds.isEmpty() && ttHas(d) && v == null) Box(Modifier.size(5.dp).clip(CircleShape).background(p.line2))
                                }
                                if (v != null && (vacOf(addDays(d, -1)) != v || i == 0)) Txt(v.n, 9, FontWeight.Bold, p.mint, max = 1)
                                it2.take(if (v != null) 1 else 2).forEach { x -> Txt(x.t, 9, FontWeight.SemiBold, kindColor(x.k, p).copy(alpha = if (out) .4f else 1f), max = 1) }
                            }
                        }
                    }
                }
            }
        }
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("ex" to "Ujian", "ev" to "Acara", "task" to "Tugas", "kas" to "Kas", "vac" to "Libur").forEach { (k, n) ->
                Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(CircleShape).background(kindColor(k, p))); Spacer(Modifier.width(5.dp)); Faint(tx(n), 12) }
            }
        }
    }
    CalDay()
}

@Composable
private fun CalDay() {
    val p = P
    val scope = rememberCoroutineScope()
    val d = CalSt.sel.value; val it = calItems(d); val td = today()
    val slots = slotsOf(d); val les = slots.filter { !it.brk }
    val dd = dayDiff(ymdMs(d))
    val rel = when { dd == 0 -> tx("Hari ini"); dd == 1 -> tx("Besok"); dd == -1 -> tx("Kemarin"); dd > 1 -> T("{0} hari lagi", dd); else -> "" }
    val sun = dow(d) == 0
    Card {
        CardHead(fdS(d), (if (rel.isNotEmpty()) "$rel · " else "") + if (les.isNotEmpty()) T("{0} pelajaran · {1}–{2}", les.size, fromMin(slots.first().a), fromMin(slots.last().b))
            else tx(if (vacOf(d) != null) "Hari libur" else if (sun) "Hari Minggu" else "Belum ada jadwal pelajaran")) {
            if (!sun) Btn(tx("Buka jadwal"), { JadSt.date.value = d; Nav.go("jadwal") }, kind = "ghost", icon = "cal", small = true)
        }
        if (les.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            les.forEach { s ->
                val h = subjHue(s.it.s).toFloat(); val now = d == td && nowMin() >= s.a && nowMin() < s.b
                Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.hsl(h, .7f, .55f).copy(alpha = if (now) .3f else .13f))
                    .border(if (now) 1.5.dp else 0.dp, Color.hsl(h, .7f, .55f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Txt(subjName(s.it.s), 13, FontWeight.Bold, max = 1); Faint(fromMin(s.a) + "–" + fromMin(s.b), 12)
                }
            }
        }
        if (it.isEmpty()) Muted(tx("Tidak ada agenda"), 14)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            it.forEach { x ->
                Item({ Lead(x.ic, x.tone, 38.dp) }, onClick = {
                    if (x.go == "cd") cds().find { c -> c.id == x.ref }?.let { openCd(it) } else Nav.go(x.go)
                }, trailing = { Ic("chevr", 18.dp, p.text3) }) { Txt(x.t, 15, FontWeight.Bold); Faint(x.sub, 13) }
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") scope
}

/* ---------- Agenda & hitung mundur ---------- */
@Composable
fun DueChip(ms: Long) {
    val t = live()
    val diff = ms - t; val dd = dayDiff(ms)
    when {
        diff < 0 -> { val h = -diff / 3_600_000; Chip(if (h < 1) T("Terlambat {0} mnt", maxOf(1, -diff / 60000)) else if (h < 24) T("Terlambat {0} jam", h) else T("Terlambat {0} hari", h / 24), "danger", "warn") }
        dd == 0 -> { val h = diff / 3_600_000; val m = diff % 3_600_000 / 60000; Chip(if (h > 0) T("Hari ini · {0} j {1} mnt", h, m) else T("Hari ini · {0} mnt", m), "danger", "clock") }
        dd == 1 -> Chip(tx("Besok"), "warn", "clock")
        else -> Chip(T("{0} hari lagi", dd), "", "cal")
    }
}

@Composable
private fun AgendaCard() {
    val p = P
    live()
    val ag = homeAgenda()
    Card {
        CardHead(tx("Agenda terdekat")) { Btn(tx("Ujian"), { Nav.go("ujian") }, kind = "ghost", icon = "plus", small = true) }
        if (ag.isEmpty()) Empty("cal", tx("Tidak ada agenda"), tx("Tambahkan deadline tugas atau jadwal ujian."))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ag.forEach { a ->
                Item({ Lead(a.ic, a.tone) }, onClick = { Nav.go(a.kind) }) {
                    Txt(a.t, 15, FontWeight.Bold)
                    Meta { DueChip(a.at); Faint(fdt(a.at), 12) }
                }
            }
        }
    }
}

@Composable
fun CdCard() {
    val p = P
    live()
    val it = cdItems()
    if (it.isEmpty()) {
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.hsl(255f, .7f, .55f).copy(alpha = .16f)), contentAlignment = Alignment.Center) { Ic("hourglass", 22.dp, Color.hsl(255f, .7f, .62f)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Txt(tx("Hitung mundur"), 15, FontWeight.Bold); Muted(tx("Ujian, acara, dan libur akan muncul di sini."), 13) }
                Btn(tx("Tambah"), { openCd(null) }, kind = "ghost", icon = "plus", small = true)
            }
        }
        return
    }
    Card {
        CardHead(tx("Hitung mundur")) { Btn(tx("Tambah"), { openCd(null) }, kind = "ghost", icon = "plus", small = true) }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            it.take(8).forEach { x ->
                val n = dayDiff(ymdMs(x.d)); val h = x.h.toFloat()
                val col = Color.hsl(h, .75f, if (p.dark) .66f else .48f)
                Column(Modifier.width(132.dp).clip(RoundedCornerShape(18.dp)).background(Color.hsl(h, .7f, .55f).copy(alpha = if (p.dark) .14f else .10f))
                    .border(1.dp, col.copy(alpha = .3f), RoundedCornerShape(18.dp))
                    .clickable { if (x.go == "cd") cds().find { c -> c.id == x.cdId }?.let { openCd(it) } else if (x.go == "vac") Nav.go("atur:libur") else Nav.go(x.go) }.padding(14.dp)) {
                    Ic(x.ic, 20.dp, col)
                    Txt(if (n <= 0) tx("Hari ini") else if (n == 1) tx("Besok") else "$n", if (n > 1) 30 else 20, FontWeight.ExtraBold, col, max = 1, modifier = Modifier.padding(top = 6.dp))
                    Faint(if (n > 1) tx("hari lagi") else " ", 12)
                    Txt(x.n, 14, FontWeight.Bold, max = 2, modifier = Modifier.padding(top = 4.dp))
                    Faint((if (x.sub.isNotEmpty()) x.sub + " · " else "") + fdShort(x.d), 12, max = 1)
                }
            }
        }
    }
}

val CD_HUES = listOf(255, 330, 20, 45, 150, 195)
fun openCd(c: Cd?) {
    Pop.open { close ->
        val p = P
        var n by remember { mutableStateOf(c?.n ?: "") }
        var d by remember { mutableStateOf(c?.d ?: addDays(today(), 30)) }
        var hue by remember { mutableIntStateOf(c?.h ?: 255) }
        val save = {
            if (n.isNotBlank()) {
                if (c == null) S.arr("cd").put(org.json.JSONObject().put("id", uid()).put("n", n.trim()).put("d", d).put("h", hue))
                else { c.n = n.trim(); c.d = d; c.h = hue }
                val lim = addDays(today(), -30); S.arr("cd").removeWhere { it.s("d") < lim }
                Store.persist(); close()
            }
        }
        Modal(tx(if (c == null) "Hitung mundur baru" else "Ubah hitung mundur"), close, actions = {
            if (c != null) Btn(tx("Hapus"), { S.arr("cd").removeWhere { it.s("id") == c.id }; Store.persist(); close() }, kind = "danger")
            Spacer(Modifier.weight(1f))
            Btn(tx("Batal"), close, kind = "ghost"); Btn(tx("Simpan"), save, kind = "grad")
        }) {
            Field(tx("Nama"), n, { n = it }, Modifier.padding(bottom = 14.dp), placeholder = tx("Contoh: Study tour, lomba, ulang tahun"))
            DateField(tx("Tanggal"), d, { d = it }, Modifier.padding(bottom = 14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CD_HUES.forEach { h -> Box(Modifier.size(34.dp).clip(CircleShape).background(Color.hsl(h.toFloat(), .75f, .58f)).border(3.dp, if (h == hue) p.text else Color.Transparent, CircleShape).clickable { hue = h }) }
            }
            Faint(tx("Ujian, acara sekolah, dan libur sudah otomatis muncul di hitung mundur."), 13, Modifier.padding(top = 12.dp))
        }
    }
}

/* ---------- Statistik ---------- */
@Composable
private fun StatsTab() {
    val t = live()
    val w = weekStats()
    Grid(2, 14.dp, content = listOf<@Composable (Modifier) -> Unit>(
        { m -> Stat("spark", "brand", fmt(w.pts), tx("Poin 7 hari"), m) },
        { m -> Stat("cap", "mint", "${exams().count { !it.done && examAt(it) > t }}", tx("Ujian mendatang"), m) },
        { m -> Stat("checks", "warn", "${w.tasks}", tx("Tugas selesai"), m) },
        { m -> Stat("trophy", "danger", "${tasks().count { !it.done }}", tx("Tugas aktif"), m) }))
    Card {
        CardHead(tx("Aktivitas terbaru")) { Btn(tx("Semua"), { Nav.go("riwayat") }, kind = "ghost", small = true) }
        val recent = logs().take(8)
        if (recent.isEmpty()) Empty("history", tx("Belum ada aktivitas"), tx("Selesaikan tugas untuk dapat poin."))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { recent.forEach { LogRow(it) } }
    }
}

val LOG_IC = mapOf("tugas" to "checks", "belajar" to "book", "reward" to "gift", "ujian" to "cap", "kas" to "wallet", "ingat" to "bell", "koreksi" to "pencil", "freeze" to "flame")
@Composable
fun LogRow(l: LogE) {
    val p = P
    Item({ Lead(LOG_IC[l.kind] ?: "spark", if (l.p > 0) "mint" else "danger", 40.dp) }, trailing = {
        Txt((if (l.p > 0) "+" else "") + fmt(l.p), 16, FontWeight.ExtraBold, if (l.p > 0) p.mint else p.danger)
    }) { Txt(logWhat(l.what), 15, FontWeight.Bold); Faint(dateTimeMed(isoMs(l.t)), 12) }
}
