@file:OptIn(ExperimentalLayoutApi::class)

package io.github.vanoofiahkahi.remindplus.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vanoofiahkahi.remindplus.Exam
import io.github.vanoofiahkahi.remindplus.Kas
import io.github.vanoofiahkahi.remindplus.Native
import io.github.vanoofiahkahi.remindplus.RS
import io.github.vanoofiahkahi.remindplus.S
import io.github.vanoofiahkahi.remindplus.Store
import io.github.vanoofiahkahi.remindplus.T
import io.github.vanoofiahkahi.remindplus.Toast
import io.github.vanoofiahkahi.remindplus.achCheck
import io.github.vanoofiahkahi.remindplus.b
import io.github.vanoofiahkahi.remindplus.dayDiff
import io.github.vanoofiahkahi.remindplus.dlMs
import io.github.vanoofiahkahi.remindplus.examAt
import io.github.vanoofiahkahi.remindplus.examNight
import io.github.vanoofiahkahi.remindplus.examStudied
import io.github.vanoofiahkahi.remindplus.exams
import io.github.vanoofiahkahi.remindplus.fdLong
import io.github.vanoofiahkahi.remindplus.fdt
import io.github.vanoofiahkahi.remindplus.greeting
import io.github.vanoofiahkahi.remindplus.hhmm
import io.github.vanoofiahkahi.remindplus.hwMark
import io.github.vanoofiahkahi.remindplus.hwPending
import io.github.vanoofiahkahi.remindplus.i
import io.github.vanoofiahkahi.remindplus.kasList
import io.github.vanoofiahkahi.remindplus.kasNext
import io.github.vanoofiahkahi.remindplus.kasUnpaid
import io.github.vanoofiahkahi.remindplus.now
import io.github.vanoofiahkahi.remindplus.obj
import io.github.vanoofiahkahi.remindplus.payKas
import io.github.vanoofiahkahi.remindplus.remAt
import io.github.vanoofiahkahi.remindplus.remOcc
import io.github.vanoofiahkahi.remindplus.rems
import io.github.vanoofiahkahi.remindplus.rp
import io.github.vanoofiahkahi.remindplus.s
import io.github.vanoofiahkahi.remindplus.subjHue
import io.github.vanoofiahkahi.remindplus.subjName
import io.github.vanoofiahkahi.remindplus.tasks
import io.github.vanoofiahkahi.remindplus.timeShort
import io.github.vanoofiahkahi.remindplus.today
import io.github.vanoofiahkahi.remindplus.tx
import io.github.vanoofiahkahi.remindplus.ymdMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.floor

/* ---------- navigasi, dialog global, jam ---------- */
data class NavI(val k: String, val n: String, val ic: String)
val NAV = listOf(NavI("home", "Beranda", "home"), NavI("tugas", "Tugas", "checks"), NavI("ujian", "Ujian", "cap"), NavI("jadwal", "Jadwal", "cal"),
    NavI("kas", "Kas", "wallet"), NavI("ingat", "Pengingat", "bell"), NavI("riwayat", "Riwayat", "history"), NavI("atur", "Pengaturan", "sliders"))
val TITLES = mapOf("tugas" to "Tugas", "ujian" to "Ujian", "jadwal" to "Jadwal Pelajaran", "kas" to "Uang Kas", "ingat" to "Pengingat", "riwayat" to "Riwayat", "atur" to "Pengaturan")

object Nav {
    val cur = mutableStateOf(Store.prefs.getString("view", "home") ?: "home")
    val aturSec = mutableStateOf<String?>(null)
    val homeTab = mutableStateOf(Store.prefs.getString("hometab", "utama") ?: "utama")
    val scrollTop = mutableLongStateOf(0L)
    fun go(v: String) {
        var k = v
        if (k.startsWith("atur:")) { aturSec.value = k.substring(5).ifEmpty { null }; k = "atur" }
        else if (k == "atur") aturSec.value = null
        if (NAV.none { it.k == k }) k = "home"
        cur.value = k; scrollTop.longValue = now()
        Store.prefs.edit().putString("view", k).apply()
    }
    fun setHomeTab(t: String) { homeTab.value = t; Store.prefs.edit().putString("hometab", t).apply() }
}

/** Tumpukan dialog yang bisa dibuka dari mana saja: Pop.open { close -> Modal(…) } */
object Pop {
    class E(val id: Long, val c: @Composable (close: () -> Unit) -> Unit)
    val stack = mutableStateListOf<E>()
    private var n = 0L
    fun open(c: @Composable (close: () -> Unit) -> Unit) { stack.add(E(++n, c)) }
    fun closeTop() { if (stack.isNotEmpty()) stack.removeAt(stack.size - 1) }
}
@Composable
fun PopHost() {
    Store.rev.intValue
    Pop.stack.toList().forEach { e -> androidx.compose.runtime.key(e.id) { e.c { Pop.stack.remove(e) } } }
}

object Clock { val tick = mutableLongStateOf(now()) }
/** Baca ini di composable yang menampilkan data/jam: ikut digambar ulang saat data berubah atau tiap 20 detik. */
@Composable fun live(): Long { Store.rev.intValue; return Clock.tick.longValue }

fun displayName(): String {
    val u = Store.user.value
    return (if (u?.local != false) S.obj("profile").s("name") else u.name).ifEmpty { u?.email?.substringBefore('@') ?: "" }.ifEmpty { tx("Kamu") }
}
fun initial() = (displayName().trim().firstOrNull() ?: 'R').uppercaseChar().toString()

/* ---------- foto profil ---------- */
private val avCache = HashMap<Int, ImageBitmap?>()
fun dataUrlBitmap(d: String): ImageBitmap? = avCache.getOrPut(d.hashCode()) {
    try { val b = Base64.decode(d.substringAfter(","), Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap() } catch (_: Exception) { null }
}
fun avBrush(h: Int) = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.hsl(h.toFloat() % 360, .82f, .64f), Color.hsl(((h + 38) % 360).toFloat(), .76f, .46f)))
@Composable
fun Avatar(size: Dp, av: JSONObject? = S.obj("profile").optJSONObject("av"), onClick: (() -> Unit)? = null) {
    val p = P
    val m = Modifier.size(size).clip(CircleShape).then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    val img = if (av?.s("t") == "img") dataUrlBitmap(av.s("d")) else null
    when {
        img != null -> Image(img, null, m, contentScale = ContentScale.Crop)
        av?.s("t") == "emo" -> Box(m.background(avBrush(av.i("c", 258))), contentAlignment = Alignment.Center) { Text2(av.s("e"), (size.value * .5f).toInt()) }
        else -> Box(m.background(p.grad), contentAlignment = Alignment.Center) { Txt(initial(), (size.value * .42f).toInt(), FontWeight.ExtraBold, Color.White) }
    }
}
@Composable fun Text2(t: String, size: Int) = androidx.compose.material3.Text(t, fontSize = size.sp, lineHeight = (size * 1.15f).sp)

/* ---------- kerangka aplikasi ---------- */
@Composable
fun AppRoot() {
    val p = P
    LaunchedEffect(Unit) { while (true) { delay(20_000); Clock.tick.longValue = now() } }
    Box(Modifier.fillMaxSize().background(p.bg)) {
        Backdrop()
        val u = Store.user.value
        AnimatedContent(u == null, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) }, label = "root") { auth ->
            if (auth) AuthScreen() else Shell()
        }
        PopHost()
        AskHost()
        ToastHost()
    }
}

/** Latar: dua cahaya lembut beraksen (dimatikan di mode hemat). */
@Composable
fun Backdrop() {
    val p = P
    if (Look.lite.value) return
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset((-120).dp, (-140).dp).size(420.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.a0.copy(alpha = if (p.dark) .22f else .14f), Color.Transparent))))
        Box(Modifier.align(Alignment.BottomEnd).offset(140.dp, 120.dp).size(460.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.g3.copy(alpha = if (p.dark) .16f else .10f), Color.Transparent))))
        if (Look.aurora.value) Box(Modifier.align(Alignment.TopEnd).offset(80.dp, (-60).dp).size(380.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.g2.copy(alpha = .22f), Color.Transparent))))
    }
}

fun badgeOf(k: String): Int {
    val t = now()
    return when (k) {
        "tugas" -> tasks().count { !it.done && it.dl.isNotEmpty() && (dlMs(it) ?: Long.MAX_VALUE) - t <= RS.i("taskH", 24) * 3_600_000L }
        "ujian" -> exams().count { !it.done && !it.studied && dayDiff(examAt(it)) == 1 }
        "kas" -> kasList().count { kasUnpaid(it).isNotEmpty() }
        "ingat" -> rems().count { r -> val d = remOcc(r, t, t).firstOrNull(); d != null && !r.done().contains(d) }
        else -> 0
    }
}

@Composable
fun Shell() {
    val p = P
    val cur = Nav.cur.value
    live()
    LaunchedEffect(cur, Store.rev.intValue) {
        delay(600)
        achCheck().forEach { a -> Store.toast("🏅 " + T("Pencapaian baru: {0}", tx(a.name))) }
    }
    BackHandler(cur != "home" || Nav.aturSec.value != null) {
        if (cur == "atur" && Nav.aturSec.value != null) Nav.aturSec.value = null else Nav.go("home")
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 900.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) SideNav(cur)
            Column(Modifier.weight(1f).fillMaxHeight()) {
                val sc = rememberScrollState()
                LaunchedEffect(Nav.scrollTop.longValue) { sc.scrollTo(0) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Column(Modifier.fillMaxSize().verticalScroll(sc).windowInsetsPadding(WindowInsets.statusBars).imePadding()
                        .padding(horizontal = if (wide) 36.dp else 16.dp).padding(top = if (wide) 26.dp else 12.dp, bottom = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.widthIn(max = 1180.dp).fillMaxWidth()) {
                            TopBar(cur, wide)
                            AnimatedContent(cur, transitionSpec = {
                                (fadeIn(tween(220)) + slideInVertically(spring(.82f, 380f)) { it / 14 }) togetherWith fadeOut(tween(120))
                            }, label = "page") { v ->
                                Column {
                                    if (v == "home") HomeTabs()
                                    Alerts(v)
                                    when (v) {
                                        "home" -> HomePage(); "tugas" -> TasksPage(); "ujian" -> ExamsPage(); "jadwal" -> JadwalPage()
                                        "kas" -> KasPage(); "ingat" -> IngatPage(); "riwayat" -> RiwayatPage(); "atur" -> AturPage()
                                    }
                                }
                            }
                        }
                    }
                }
                if (!wide) BottomNav(cur)
            }
        }
    }
}

@Composable
fun TopBar(cur: String, wide: Boolean) {
    val p = P
    Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!wide) { Logo(40.dp); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            if (cur == "home") { Muted(greeting() + " 👋", 14, max = 1); Txt(displayName(), if (wide) 30 else 24, FontWeight.ExtraBold, max = 1) }
            else { Muted(fdLong(today()).substringBeforeLast(' '), 14, max = 1); Txt(tx(TITLES[cur] ?: ""), if (wide) 30 else 24, FontWeight.ExtraBold, max = 1) }
        }
        IconBtn(if (P.dark) "sun" else "moon", { Look.setTheme(if (p.dark) "light" else "dark") }, small = false)
        if (!wide) { Spacer(Modifier.width(10.dp)); Avatar(44.dp) { Nav.go("atur:akun") } }
    }
}

@Composable
fun Logo(size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * .3f)).background(P.grad), contentAlignment = Alignment.Center) {
        Txt("r+", (size.value * .42f).toInt(), FontWeight.ExtraBold, Color.White)
    }
}

@Composable
fun SideNav(cur: String) {
    val p = P
    Column(Modifier.width(264.dp).fillMaxHeight().background(if (p.dark) p.surface.copy(alpha = .7f) else p.surface).border(1.dp, p.line)
        .windowInsetsPadding(WindowInsets.safeDrawing).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, bottom = 22.dp, top = 6.dp)) {
            Logo(38.dp); Spacer(Modifier.width(10.dp))
            Txt("remind", 21, FontWeight.ExtraBold); Txt("+", 21, FontWeight.ExtraBold, p.brand)
        }
        NAV.forEach { n ->
            val on = n.k == cur
            val badge = badgeOf(n.k)
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(14.dp)).background(if (on) p.brandSoft else Color.Transparent)
                .clickable { Nav.go(n.k) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(n.ic, 20.dp, if (on) p.brand else p.text2); Spacer(Modifier.width(12.dp))
                Txt(tx(n.n), 15, if (on) FontWeight.Bold else FontWeight.SemiBold, if (on) p.text else p.text2, modifier = Modifier.weight(1f))
                if (badge > 0) Box(Modifier.clip(RoundedCornerShape(99.dp)).background(p.danger).padding(horizontal = 7.dp, vertical = 1.dp)) { Txt("$badge", 12, FontWeight.Bold, Color.White) }
            }
        }
        Spacer(Modifier.weight(1f))
        SyncLine()
        Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).clickable { Nav.go("atur:akun") }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(40.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt(displayName(), 15, FontWeight.Bold, max = 1)
                Faint(if (Store.U.local) tx("Mode tanpa akun") else Store.U.email, 12, max = 1)
            }
        }
    }
}
@Composable
fun SyncLine() {
    val p = P
    val s = Store.sync.value
    val c = when (s.st) { "ok" -> p.mint; "busy" -> p.brand; "warn" -> p.warn; "err" -> p.danger; else -> p.text3 }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c)); Spacer(Modifier.width(8.dp)); Faint(s.txt, 12, max = 2)
    }
}

@Composable
fun BottomNav(cur: String) {
    val p = P
    Row(Modifier.fillMaxWidth().background(if (p.dark) p.surface.copy(alpha = .96f) else p.surface).border(1.dp, p.line)
        .windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 4.dp, vertical = 6.dp)) {
        NAV.forEach { n ->
            val on = n.k == cur
            val badge = badgeOf(n.k)
            val y by animateDpAsState(if (on) (-2).dp else 0.dp, spring(.5f, 500f), label = "ny")
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { Nav.go(n.k) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Box(Modifier.offset(y = y).clip(RoundedCornerShape(10.dp)).background(if (on) p.brandSoft else Color.Transparent).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Ic(n.ic, 21.dp, if (on) p.brand else p.text3)
                    }
                    if (badge > 0) Box(Modifier.align(Alignment.TopEnd).size(9.dp).clip(CircleShape).background(p.danger))
                }
                Txt(tx(when (n.k) { "atur" -> "Atur"; "ingat" -> "Ingat"; else -> n.n }), 10, if (on) FontWeight.Bold else FontWeight.SemiBold, if (on) p.text else p.text3, max = 1)
            }
        }
    }
}

/* ---------- toast dengan tombol aksi (mis. Batalkan) ---------- */
@Composable
fun ToastHost() {
    val p = P
    var cur by remember { mutableStateOf<Toast?>(null) }
    var seq by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { Store.toasts.collect { cur = it; seq++ } }
    LaunchedEffect(seq) { if (cur != null) { delay(if (cur?.action != null) 5200 else 3200); cur = null } }
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 84.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(cur != null, enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it / 2 }) {
            val t = cur ?: Toast("")
            Row(Modifier.widthIn(max = 520.dp).clip(RoundedCornerShape(16.dp)).background(if (p.dark) Color(0xFF262B3B) else Color(0xFF14172A)).padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Txt(t.msg, 14, FontWeight.SemiBold, Color.White, modifier = Modifier.weight(1f, fill = false).padding(vertical = 8.dp))
                if (t.action != null) {
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { t.fn?.invoke(); cur = null }.padding(horizontal = 12.dp, vertical = 8.dp)) { Txt(t.action, 14, FontWeight.ExtraBold, p.a0.copy(alpha = 1f).let { if (p.dark) p.brand else Color(0xFFB9A8FF) }) }
                } else Spacer(Modifier.width(10.dp))
            }
        }
    }
}

/* ---------- peringatan di atas halaman ---------- */
@Composable
fun AlertBox(tone: String, ic: String, title: String, sub: String, acts: (@Composable () -> Unit)? = null, extra: (@Composable () -> Unit)? = null) {
    val p = P
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        val wide = maxWidth >= 640.dp
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.toneSoft(tone)).border(1.dp, p.tone(tone).copy(alpha = .28f), RoundedCornerShape(18.dp)).padding(14.dp)) {
            Row(verticalAlignment = if (wide) Alignment.CenterVertically else Alignment.Top) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(p.tone(tone).copy(alpha = .18f)), contentAlignment = Alignment.Center) { Ic(ic, 19.dp, p.tone(tone)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Txt(title, 15, FontWeight.Bold); if (sub.isNotEmpty()) Muted(sub, 13); extra?.invoke() }
                if (wide && acts != null) { Spacer(Modifier.width(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { acts() } }
            }
            if (!wide && acts != null) FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) { acts() }
        }
    }
}

@Composable
fun Alerts(v: String) {
    val ctx = LocalContext.current
    val t = live()
    if (v == "home" && Nav.homeTab.value != "utama") return
    val p = P
    val hw = hwPending()
    if (hw.isNotEmpty()) AlertBox("brand", "backpack", if (hw.size == 1) T("Ada PR dari {0}?", subjName(hw[0].it.s)) else tx("Ada PR dari pelajaran hari ini?"), tx("Ketuk pelajaran yang ada PR-nya."),
        acts = { Btn(tx(if (hw.size > 1) "Tidak ada PR" else "Tidak ada"), { hw.forEach(::hwMark) }, kind = "ghost", small = true) },
        extra = {
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                hw.forEach { s ->
                    val h = subjHue(s.it.s).toFloat()
                    Row(Modifier.clip(RoundedCornerShape(99.dp)).background(Color.hsl(h, .7f, if (p.dark) .25f else .92f)).clickable { hwModal(s) }.padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Ic("plus", 14.dp, Color.hsl(h, .7f, if (p.dark) .75f else .35f)); Spacer(Modifier.width(4.dp)); Txt(subjName(s.it.s), 13, FontWeight.Bold, Color.hsl(h, .7f, if (p.dark) .8f else .3f), max = 1)
                    }
                }
            }
        })
    exams().filter { !it.done }.forEach { e ->
        val dd = dayDiff(examAt(e))
        if (dd == 1 && !e.studied) AlertBox("warn", "cap", T("Ujian {0} besok, {1}", e.mapel, timeShort(examAt(e))),
            if (t >= examNight(e)) tx("Waktunya belajar malam ini.") else T("Jadwal belajar malam ini jam {0}.", hhmm(RS.s("exam", "19:00"))),
            acts = {
                if (Native.canAlarm(examNight(e))) Btn(tx("Alarm"), { Native.alarm(ctx, examNight(e), T("Belajar ujian {0}", e.mapel)) }, kind = "alarm", icon = "alarm", small = true)
                Btn(T("Sudah (+{0})", RS.i("examBonus", 20)), { examStudied(e.id) }, kind = "mint", icon = "check", small = true)
            })
        else if (dd == 0 && examAt(e) > t - 3 * 3_600_000L) AlertBox("brand", "cap", T("Ujian {0} hari ini, {1}", e.mapel, timeShort(examAt(e))), tx("Semangat! Kamu pasti bisa."))
    }
    val td = today()
    kasList().forEach { k ->
        val un = kasUnpaid(k); val late = un.filter { it != td }
        if (late.isNotEmpty()) AlertBox("danger", "wallet", T("Nunggak {0} {1}× · {2}", k.n, late.size, rp(late.size * k.amt)), tx("Segera lunasi ya."), acts = {
            Btn(tx("Bayar semua"), { payKas(k.id, true) }, kind = "mint", icon = "check", small = true)
            if (v != "kas") Btn(tx("Lihat"), { Nav.go("kas") }, kind = "ghost", small = true)
        })
        else if (un.contains(td)) AlertBox("warn", "wallet", T("Bayar {0} hari ini · {1}", k.n, rp(k.amt)),
            if (k.bonus > 0) T("Bayar hari ini dapat bonus +{0} poin.", k.bonus) else tx("Jangan lupa siapkan uangnya."),
            acts = { Btn(tx("Sudah bayar"), { payKas(k.id, false) }, kind = "mint", icon = "check", small = true) })
        else { val nx = kasNext(k); if (nx != null && dayDiff(ymdMs(nx)) == 1 && k.h1) AlertBox("brand", "wallet", T("Besok bayar {0} · {1}", k.n, rp(k.amt)), tx("Siapkan uangnya malam ini.")) }
    }
    val late = tasks().filter { !it.done && it.dl.isNotEmpty() && (dlMs(it) ?: Long.MAX_VALUE) < t }
    val soon = tasks().filter { !it.done && it.dl.isNotEmpty() && (dlMs(it) ?: 0) >= t && (dlMs(it) ?: 0) - t <= RS.i("taskH", 24) * 3_600_000L }
    if (late.isNotEmpty()) AlertBox("danger", "warn", T("{0} tugas lewat deadline", late.size), late.take(3).joinToString(", ") { it.n } + if (late.size > 3) "…" else "",
        acts = if (v != "tugas") ({ Btn(tx("Lihat"), { Nav.go("tugas") }, kind = "ghost", small = true) }) else null)
    if (soon.isNotEmpty()) AlertBox("warn", "clock", T("{0} tugas deadline dalam {1} jam", soon.size, RS.i("taskH", 24)), soon.take(3).joinToString(", ") { it.n + " (" + fdt(dlMs(it)!!) + ")" },
        acts = if (v != "tugas") ({ Btn(tx("Lihat"), { Nav.go("tugas") }, kind = "ghost", small = true) }) else null)
    if (v == "home") {
        val tdr = rems().mapNotNull { r -> remOcc(r, t, t).firstOrNull()?.let { d -> if (r.done().contains(d)) null else r to d } }.sortedBy { remAt(it.first, it.second) }
        if (tdr.isNotEmpty()) AlertBox("brand", "bell", T("{0} pengingat hari ini", tdr.size), tdr.take(3).joinToString(" · ") { it.first.t + " " + hhmm(it.first.jam) } + if (tdr.size > 3) "…" else "",
            acts = { Btn(tx("Lihat"), { Nav.go("ingat") }, kind = "ghost", small = true) })
    }
}

