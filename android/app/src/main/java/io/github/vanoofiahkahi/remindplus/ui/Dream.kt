package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Screensaver remind+: layar penuh, hanya baca — jam, cuaca, pelajaran sekarang + progres, sisa jadwal, agenda, hitung mundur, poin.
 * Dipakai oleh RemindDream (Pengaturan → Tampilan → Screen saver) dan tombol "Lihat screensaver".
 */
@Composable
fun DreamScreen(onTap: (() -> Unit)? = null) {
    var t by remember { mutableLongStateOf(now()) }
    var shift by remember { mutableStateOf(IntOffset.Zero) }
    LaunchedEffect(Unit) {
        var k = 0
        while (true) {
            delay(20_000); t = now(); k++
            if (k % 3 == 0) shift = IntOffset((Math.random() * 36 - 18).toInt(), (Math.random() * 28 - 14).toInt())
            if (k % 15 == 0) Store.reloadForDream()
        }
    }
    val off by animateIntOffsetAsState(shift, tween(4000), label = "shift")
    val hr = LocalDateTime.now(ZONE).hour
    val night = hr >= 22 || hr < 5
    val p = P
    Store.rev.intValue
    @Suppress("UNUSED_EXPRESSION") t
    val white = Color.White
    Box(Modifier.fillMaxSize().background(Color(0xFF05060A)).then(if (onTap != null) Modifier.clickable(MutableInteractionSource(), null) { onTap() } else Modifier)) {
        Box(Modifier.offset((-160).dp, (-180).dp).size(520.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.a0.copy(alpha = .22f), Color.Transparent))))
        Box(Modifier.align(Alignment.BottomEnd).offset(160.dp, 160.dp).size(560.dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.g3.copy(alpha = .14f), Color.Transparent))))
        BoxWithConstraints(Modifier.fillMaxSize().alpha(if (night) .55f else 1f).offset { off }.padding(horizontal = 48.dp, vertical = 40.dp)) {
            val wide = maxWidth > maxHeight
            if (wide) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(Modifier.weight(1.1f)) { DreamLeft(white) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(22.dp)) { DreamRight(white) }
            } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) { DreamLeft(white); DreamRight(white) }
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(22.dp).alpha(.45f), verticalAlignment = Alignment.CenterVertically) {
            Logo(22.dp); Spacer(Modifier.width(8.dp)); Txt("remind+", 14, FontWeight.ExtraBold, white)
        }
    }
}

@Composable
private fun DreamLeft(white: Color) {
    val n = LocalDateTime.now(ZONE)
    val l = Native.wxLoc(); val w = Native.wx()
    val wxOk = l.optString("mode", "auto") != "off" && w.has("t") && l.has("lat") && now() - w.optLong("at") < 3 * 3_600_000L
    Txt(n.format(DateTimeFormatter.ofPattern("HH" + TS + "mm")), 120, FontWeight.ExtraBold, white, lh = 124)
    Txt(fdLong(today()), 22, FontWeight.SemiBold, white.copy(alpha = .75f))
    if (wxOk) Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text2(Native.wxIcon(w.optInt("code"), w.optInt("day", 1) != 0), 38); Spacer(Modifier.width(12.dp))
        Txt(Math.round(w.optDouble("t")).toString() + "°", 40, FontWeight.ExtraBold, white); Spacer(Modifier.width(14.dp))
        Column {
            Txt((WX_L()[Native.wxKey(w.optInt("code"))] ?: "") + (if (w.has("hi")) " · " + Math.round(w.optDouble("lo")) + "°/" + Math.round(w.optDouble("hi")) + "°" else "") + (if (w.optInt("pop") >= 30) " · 💧" + w.optInt("pop") + "%" else ""), 16, c = white.copy(alpha = .8f))
            Txt("📍 " + l.optString("name").ifEmpty { tx("Lokasi saat ini") }, 13, c = white.copy(alpha = .55f))
        }
    }
    val vc = vacNow()
    val md = wxModel(today(), nowMin()); val m = md.main
    @Composable fun nowBox(col: Color, lbl: String, live: Boolean, right: String, title: String, sub: String, prog: Float?, extra: String) {
        Row(Modifier.padding(top = 26.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(white.copy(alpha = .07f)).padding(20.dp)) {
            Box(Modifier.width(6.dp).height(78.dp).clip(RoundedCornerShape(99.dp)).background(col)); Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row { Txt((if (live) "● " else "") + lbl, 14, FontWeight.ExtraBold, if (live) Color(0xFFFF8A8A) else white.copy(alpha = .7f), modifier = Modifier.weight(1f)); Txt(right, 14, FontWeight.Bold, white.copy(alpha = .7f)) }
                Txt(title, 30, FontWeight.ExtraBold, white, max = 2)
                if (sub.isNotEmpty()) Txt(sub, 15, c = white.copy(alpha = .6f), max = 1)
                if (prog != null) Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)).background(white.copy(alpha = .14f))) {
                    Box(Modifier.fillMaxWidth(prog).height(8.dp).clip(RoundedCornerShape(99.dp)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(P.a0, P.g2, P.g3))))
                }
                if (extra.isNotEmpty()) Txt(extra, 14, c = white.copy(alpha = .6f), modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
    if (vc != null) nowBox(Color(0xFF2FE0B5), "🌴 " + tx("Mode liburan"), false, T("sampai {0}", fdShort(vc.to)), vc.n.ifEmpty { tx("Libur") }, "", null, "")
    else if (m != null) {
        val brk = m.k == "brk"; val live = m.k == "now" || brk
        nowBox(if (brk) white.copy(alpha = .35f) else Color.hsl(subjHue(m.s.it.s).toFloat(), .72f, .58f),
            when { live -> tx("Sekarang"); m.k == "next" -> tx("Berikutnya"); m.k == "first" -> tx("Pelajaran pertama"); else -> m.lbl }, live,
            if (brk) T("sampai {0}", fromMin(m.s.b)) else fromMin(m.s.a) + "–" + fromMin(m.s.b),
            if (brk) tx(m.s.it.l).ifEmpty { tx("Istirahat") } else subjName(m.s.it.s), if (brk) "" else subjOf(m.s.it.s)?.t ?: "", m.p, m.extra)
    }
    val lv = levelOf(earned); val sk = streak(); val open = tasks().count { !it.done }
    Row(Modifier.padding(top = 26.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(fmt(balance) to tx("poin"), tx(lv.cur.s("n")) to T("Level {0}", lv.i + 1), (if (sk > 0) "🔥 $sk" else "–") to tx("hari beruntun"), "$open" to tx("Tugas aktif")).forEach { (v, s) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(white.copy(alpha = .06f)).padding(14.dp)) {
                Txt(v, 22, FontWeight.ExtraBold, white, max = 1); Txt(s, 12, c = white.copy(alpha = .55f), max = 1)
            }
        }
    }
}

@Composable
private fun DreamRight(white: Color) {
    val vc = vacNow()
    val md = wxModel(today(), nowMin())
    val rest = if (vc != null) emptyList() else md.rest
    val n = rest.count { !it.brk }
    val ag = homeAgenda().take(5); val cd = cdItems().take(4)
    @Composable fun head(a: String, b: String = "") = Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Txt(a.uppercase(), 12, FontWeight.ExtraBold, white.copy(alpha = .5f), modifier = Modifier.weight(1f)); Txt(b, 12, FontWeight.Bold, white.copy(alpha = .5f))
    }
    if (rest.isNotEmpty()) Column {
        head(md.rt, if (n == 1) tx("1 pelajaran") else T("{0} pelajaran", n))
        rest.take(6).forEach { x ->
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt(fromMin(x.a), 16, FontWeight.Bold, white.copy(alpha = .85f), modifier = Modifier.width(64.dp))
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (x.brk) white.copy(alpha = .3f) else Color.hsl(subjHue(x.it.s).toFloat(), .72f, .58f))); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt(if (x.brk) tx(x.it.l).ifEmpty { tx("Istirahat") } else subjName(x.it.s), 17, if (x.brk) FontWeight.Normal else FontWeight.Bold, white.copy(alpha = if (x.brk) .55f else .95f), max = 1)
                    if (!x.brk) subjOf(x.it.s)?.t?.takeIf { it.isNotEmpty() }?.let { Txt(it, 12, c = white.copy(alpha = .5f), max = 1) }
                }
                Txt(fromMin(x.b), 14, c = white.copy(alpha = .5f))
            }
        }
        if (rest.size > 6) Txt(T("+{0} lagi", rest.size - 6), 13, c = white.copy(alpha = .5f))
    }
    if (ag.isNotEmpty()) Column {
        head(tx("Agenda terdekat"))
        ag.forEach { a ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(white.copy(alpha = .08f)), contentAlignment = Alignment.Center) { Ic(a.ic, 18.dp, P.tone(a.tone)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Txt(a.t, 15, FontWeight.Bold, white, max = 1); Txt(fdt(a.at), 12, c = white.copy(alpha = .5f)) }
                DueChip(a.at)
            }
        }
    }
    if (cd.isNotEmpty()) Column {
        head(tx("Hitung mundur"))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            cd.forEach { x ->
                val k = dayDiff(ymdMs(x.d)); val c = Color.hsl(x.h.toFloat(), .75f, .66f)
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.copy(alpha = .12f)).padding(12.dp)) {
                    Txt(if (k <= 0) tx("Hari ini") else if (k == 1) tx("Besok") else "$k", if (k > 1) 28 else 18, FontWeight.ExtraBold, c, max = 1)
                    Txt(if (k > 1) tx("hari lagi") else " ", 11, c = white.copy(alpha = .5f))
                    Txt(x.n, 13, FontWeight.Bold, white, max = 2)
                }
            }
        }
    }
    if (rest.isEmpty() && ag.isEmpty() && cd.isEmpty()) Column(Modifier.padding(top = 40.dp)) {
        Txt(greeting() + ", " + displayName() + " 👋", 28, FontWeight.ExtraBold, white)
        Txt(tx("Tidak ada jadwal atau agenda dekat. Santai dulu."), 17, c = white.copy(alpha = .6f), modifier = Modifier.padding(top = 8.dp))
    }
}

fun openDreamPreview() {
    Pop.open { close ->
        Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            RemindTheme(forceDark = true) { DreamScreen(onTap = close) }
        }
    }
}
