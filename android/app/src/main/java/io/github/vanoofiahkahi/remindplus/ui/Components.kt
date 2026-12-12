@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.vanoofiahkahi.remindplus.fdS
import io.github.vanoofiahkahi.remindplus.fdt
import io.github.vanoofiahkahi.remindplus.hhmm
import io.github.vanoofiahkahi.remindplus.localMs
import io.github.vanoofiahkahi.remindplus.p2
import io.github.vanoofiahkahi.remindplus.today
import io.github.vanoofiahkahi.remindplus.toMin
import io.github.vanoofiahkahi.remindplus.tx
import kotlinx.coroutines.CompletableDeferred
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

val P: Pal @Composable get() = LocalPal.current
val RCard = RoundedCornerShape(22.dp)
val RBtn = RoundedCornerShape(12.dp)

@Composable fun Ic(name: String, size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) =
    Icon(icon(name), null, modifier.size(size), tint = tint)

@Composable fun Txt(t: String, size: Int = 15, w: FontWeight = FontWeight.Normal, c: Color = P.text, max: Int = Int.MAX_VALUE, modifier: Modifier = Modifier, lh: Int = 0) =
    Text(t, modifier, color = c, fontSize = size.sp, fontWeight = w, maxLines = max, overflow = TextOverflow.Ellipsis, lineHeight = if (lh > 0) lh.sp else (size * 1.4f).sp)
@Composable fun Muted(t: String, size: Int = 13, modifier: Modifier = Modifier, max: Int = Int.MAX_VALUE) = Txt(t, size, c = P.text2, modifier = modifier, max = max)
@Composable fun Faint(t: String, size: Int = 13, modifier: Modifier = Modifier, max: Int = Int.MAX_VALUE) = Txt(t, size, c = P.text3, modifier = modifier, max = max)
@Composable fun H2(t: String, modifier: Modifier = Modifier) = Txt(t, 18, FontWeight.ExtraBold, modifier = modifier)

@Composable
fun Card(modifier: Modifier = Modifier, pad: Dp = 18.dp, onClick: (() -> Unit)? = null, bg: Color? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = P
    Column(modifier.fillMaxWidth().clip(RCard).background(bg ?: if (p.dark) p.surface.copy(alpha = if (Look.lite.value) 1f else .82f) else p.surface)
        .border(1.dp, p.line, RCard).then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(pad).animateContentSize(), content = content)
}
@Composable
fun CardHead(title: String, sub: String? = null, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { H2(title); if (!sub.isNullOrEmpty()) Muted(sub, modifier = Modifier.padding(top = 2.dp)) }
        if (trailing != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}
@Composable fun Sub(t: String) = Muted(t, 14, Modifier.padding(top = 2.dp, bottom = 14.dp))

@Composable
fun Btn(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, kind: String = "brand", icon: String? = null, small: Boolean = false, enabled: Boolean = true) {
    val p = P
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) .95f else 1f, spring(.5f, 600f), label = "b")
    val (bg, fg, br) = when (kind) {
        "grad" -> Triple<Brush?, Color, Color?>(p.grad, Color.White, null)
        "ghost" -> Triple(SolidColor(p.surface2), p.text, p.line2)
        "soft" -> Triple(SolidColor(p.brandSoft), p.brand, null)
        "mint" -> Triple(SolidColor(p.mint), if (p.dark) Color(0xFF062A1F) else Color.White, null)
        "danger" -> Triple(SolidColor(p.dangerSoft), p.danger, null)
        "dangerSolid" -> Triple(SolidColor(p.danger), Color.White, null)
        "alarm" -> Triple(SolidColor(p.warnSoft), p.warn, null)
        "glass" -> Triple(SolidColor(Color.White.copy(alpha = .16f)), Color.White, Color.White.copy(alpha = .28f))
        "white" -> Triple(SolidColor(Color.White), Color(0xFF14102E), null)
        else -> Triple(SolidColor(p.brand), Color.White, null)
    }
    val shape = RBtn
    Row(modifier.scale(sc).heightIn(min = if (small) 38.dp else 46.dp).clip(shape).background(bg!!, alpha = if (enabled) 1f else .5f)
        .then(if (br != null) Modifier.border(1.dp, br, shape) else Modifier)
        .clickable(src, null, enabled = enabled) { onClick() }.padding(horizontal = if (small) 12.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Ic(icon, if (small) 17.dp else 19.dp, fg); Spacer(Modifier.width(7.dp)) }
        Txt(text, if (small) 14 else 15, FontWeight.Bold, fg, max = 1)
    }
}
@Composable
fun IconBtn(name: String, onClick: () -> Unit, danger: Boolean = false, small: Boolean = true, enabled: Boolean = true, tint: Color? = null) {
    val p = P
    val s = if (small) 38.dp else 44.dp
    Box(Modifier.size(s).clip(RoundedCornerShape(11.dp)).background(if (danger) p.dangerSoft else p.surface2).border(1.dp, if (danger) Color.Transparent else p.line, RoundedCornerShape(11.dp))
        .clickable(enabled = enabled) { onClick() }, contentAlignment = Alignment.Center) {
        Ic(name, 18.dp, (tint ?: if (danger) p.danger else p.text2).copy(alpha = if (enabled) 1f else .35f))
    }
}
@Composable
fun Chip(text: String, tone: String = "", icon: String? = null, onClick: (() -> Unit)? = null) {
    val p = P
    val (bg, fg) = when (tone) { "danger" -> p.dangerSoft to p.danger; "warn" -> p.warnSoft to p.warn; "mint" -> p.mintSoft to p.mint; "brand" -> p.brandSoft to p.brand; else -> p.surface3 to p.text2 }
    Row(Modifier.clip(RoundedCornerShape(99.dp)).background(bg).then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Ic(icon, 14.dp, fg); Spacer(Modifier.width(5.dp)) }
        Txt(text, 12, FontWeight.Bold, fg, max = 1)
    }
}
@Composable
fun Seg(options: List<Pair<String, String>>, sel: String, onSel: (String) -> Unit, modifier: Modifier = Modifier, full: Boolean = false) {
    val p = P
    Row(modifier.then(if (full) Modifier.fillMaxWidth() else Modifier).clip(RoundedCornerShape(14.dp)).background(p.surface2).border(1.dp, p.line, RoundedCornerShape(14.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (k, n) ->
            val on = k == sel
            Box(Modifier.then(if (full) Modifier.weight(1f) else Modifier).clip(RoundedCornerShape(10.dp)).background(if (on) (if (p.dark) p.surface3 else p.surface) else Color.Transparent)
                .clickable { onSel(k) }.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                Txt(n, 14, if (on) FontWeight.Bold else FontWeight.SemiBold, if (on) p.text else p.text2, max = 1)
            }
        }
    }
}
@Composable
fun Label(t: String) = Txt(t, 13, FontWeight.SemiBold, P.text2, modifier = Modifier.padding(bottom = 6.dp))

@Composable
fun Field(label: String?, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "", number: Boolean = false, email: Boolean = false,
          password: Boolean = false, singleLine: Boolean = true, minLines: Int = 1, onDone: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    val p = P
    var show by remember { mutableStateOf(false) }
    Column(modifier) {
        if (label != null) Label(label)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RBtn).background(p.surface2).border(1.dp, p.line2, RBtn).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
                if (value.isEmpty()) Txt(placeholder, 15, c = p.text3, max = if (singleLine) 1 else Int.MAX_VALUE)
                BasicTextField(value, onChange, Modifier.fillMaxWidth(), textStyle = TextStyle(color = p.text, fontSize = 15.sp, fontFamily = Jakarta), singleLine = singleLine, minLines = minLines,
                    cursorBrush = SolidColor(p.brand), visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else if (email) KeyboardType.Email else if (password) KeyboardType.Password else KeyboardType.Text,
                        imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default),
                    keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }))
            }
            if (password) Box(Modifier.clip(CircleShape).clickable { show = !show }.padding(6.dp)) { Ic(if (show) "eyeoff" else "eye", 18.dp, p.text3) }
            trailing?.invoke()
        }
    }
}
@Composable
private fun PickBox(label: String?, text: String, ph: Boolean, icon: String, modifier: Modifier, onClick: () -> Unit) {
    val p = P
    Column(modifier) {
        if (label != null) Label(label)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RBtn).background(p.surface2).border(1.dp, p.line2, RBtn).clickable { onClick() }.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Txt(text, 15, c = if (ph) p.text3 else p.text, max = 1, modifier = Modifier.weight(1f)); Ic(icon, 18.dp, p.text3)
        }
    }
}
private fun dateMs(s: String): Long? = try { LocalDate.parse(s.take(10)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() } catch (_: Exception) { null }
private fun msDate(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()

@Composable
fun DateField(label: String?, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Pilih tanggal") {
    var open by remember { mutableStateOf(false) }
    PickBox(label, if (value.isEmpty()) tx(placeholder) else fdS(value), value.isEmpty(), "cal", modifier) { open = true }
    if (open) DatePick(value.ifEmpty { today() }, { open = false }) { onChange(it); open = false }
}
@Composable
fun DatePick(init: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val st = rememberDatePickerState(initialSelectedDateMillis = dateMs(init))
    DatePickerDialog(onDismissRequest = onDismiss, confirmButton = { TextButton({ st.selectedDateMillis?.let { onPick(msDate(it)) } ?: onDismiss() }) { Txt(tx("Simpan"), 15, FontWeight.Bold, P.brand) } },
        dismissButton = { TextButton(onDismiss) { Txt(tx("Batal"), 15, c = P.text2) } }) { DatePicker(st) }
}
@Composable
fun TimeField(label: String?, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    PickBox(label, hhmm(value.ifEmpty { "07:00" }), false, "clock", modifier) { open = true }
    if (open) TimePick(value.ifEmpty { "07:00" }, { open = false }) { onChange(it); open = false }
}
@Composable
fun TimePick(init: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val m = toMin(init)
    val st = rememberTimePickerState(m / 60, m % 60, true)
    Dialog(onDismiss) {
        Column(Modifier.clip(RCard).background(P.surface).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TimePicker(st)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onDismiss) { Txt(tx("Batal"), 15, c = P.text2) }
                TextButton({ onPick(p2(st.hour) + ":" + p2(st.minute)) }) { Txt(tx("Simpan"), 15, FontWeight.Bold, P.brand) }
            }
        }
    }
}
/** "2026-11-23T07:30" atau "" (tanpa deadline) */
@Composable
fun DateTimeField(label: String?, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Tanpa deadline") {
    var step by remember { mutableStateOf(0) }
    var d by remember { mutableStateOf("") }
    val ms = localMs(value)
    PickBox(label, if (ms == null) tx(placeholder) else fdt(ms), ms == null, "cal", modifier) { step = 1 }
    if (step == 1) DatePick(value.take(10).ifEmpty { today() }, { step = 0 }) { d = it; step = 2 }
    if (step == 2) TimePick(if (value.length >= 16) value.substring(11, 16) else "23:59", { step = 0 }) { onChange("${d}T$it"); step = 0 }
}
@Composable
fun SelectField(label: String?, options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        PickBox(label, options.find { it.first == value }?.second ?: "—", false, "chev", Modifier) { open = true }
        DropdownMenu(open, { open = false }, Modifier.background(P.surface2).heightIn(max = 360.dp)) {
            options.forEach { (k, n) -> DropdownMenuItem({ Txt(n, 15, if (k == value) FontWeight.Bold else FontWeight.Normal, if (k == value) P.brand else P.text) }, { onChange(k); open = false }) }
        }
    }
}
@Composable
fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val p = P
    Row(modifier.fillMaxWidth().clip(RBtn).clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(text, 15, modifier = Modifier.weight(1f))
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = p.brand, checkedThumbColor = Color.White, uncheckedTrackColor = p.surface3, uncheckedBorderColor = p.line2))
    }
}
@Composable
fun Empty(ic: String, title: String, sub: String = "", modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(P.surface3), contentAlignment = Alignment.Center) { Ic(ic, 26.dp, P.text3) }
        Txt(title, 16, FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        if (sub.isNotEmpty()) Muted(sub, 14, Modifier.padding(top = 4.dp))
    }
}
@Composable
fun Lead(ic: String, tone: String, size: Dp = 44.dp) {
    val p = P
    Box(Modifier.size(size).clip(RoundedCornerShape(13.dp)).background(p.toneSoft(tone)), contentAlignment = Alignment.Center) { Ic(ic, 21.dp, p.tone(tone)) }
}
/** Baris daftar: ikon, isi, dan tombol aksi (turun ke baris baru di layar sempit). */
@Composable
fun Item(lead: (@Composable () -> Unit)?, done: Boolean = false, onClick: (() -> Unit)? = null, trailing: (@Composable RowScope.() -> Unit)? = null,
         actions: (@Composable () -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) {
    val p = P
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface2.copy(alpha = if (done) .5f else 1f)).border(1.dp, p.line, RoundedCornerShape(18.dp))
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (lead != null) { lead(); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f), content = body)
            if (trailing != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = trailing)
        }
        if (actions != null) FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) { actions() }
    }
}
@Composable fun Meta(content: @Composable () -> Unit) = FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
@Composable
fun SecTitle(t: String, count: Int? = null, modifier: Modifier = Modifier) {
    Row(modifier.padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(t, 16, FontWeight.ExtraBold)
        if (count != null) { Spacer(Modifier.width(8.dp)); Box(Modifier.clip(RoundedCornerShape(99.dp)).background(P.surface3).padding(horizontal = 8.dp, vertical = 1.dp)) { Txt("$count", 12, FontWeight.Bold, P.text2) } }
    }
}
@Composable
fun Bar(f: Float, modifier: Modifier = Modifier, h: Dp = 6.dp) {
    val p = P
    val v by animateFloatAsState(f.coerceIn(0f, 1f), spring(.8f, 120f), label = "bar")
    Box(modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(99.dp)).background(p.surface3)) {
        Box(Modifier.fillMaxWidth(v).height(h).clip(RoundedCornerShape(99.dp)).background(p.grad))
    }
}
@Composable
fun Check(on: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    val p = P
    val sc by animateFloatAsState(if (on) 1f else .92f, spring(.45f, 500f), label = "ck")
    Box(Modifier.size(30.dp).scale(sc).clip(RoundedCornerShape(10.dp)).background(if (on) p.mint else Color.Transparent).border(2.dp, if (on) p.mint else p.line2, RoundedCornerShape(10.dp))
        .clickable(enabled = enabled) { onClick() }, contentAlignment = Alignment.Center) { if (on) Ic("check", 17.dp, Color.White) }
}
@Composable
fun Stat(ic: String, tone: String, v: String, l: String, modifier: Modifier = Modifier, vColor: Color? = null) {
    BoxWithConstraints(modifier) {
        if (maxWidth >= 300.dp) Card(Modifier.fillMaxWidth(), 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Lead(ic, tone, 40.dp); Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { Txt(v, 22, FontWeight.ExtraBold, vColor ?: P.text, max = 1); Muted(l, 13, max = 1) }
            }
        } else Card(Modifier.fillMaxWidth(), 16.dp) {
            Lead(ic, tone, 38.dp)
            Txt(v, 22, FontWeight.ExtraBold, vColor ?: P.text, max = 1, modifier = Modifier.padding(top = 10.dp))
            Muted(l, 13, max = 2)
        }
    }
}
@Composable
fun Grid(cols: Int, gap: Dp = 14.dp, modifier: Modifier = Modifier, content: List<@Composable (Modifier) -> Unit>) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        content.chunked(cols).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { it(Modifier.weight(1f)) }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/* ---------- Dialog ---------- */
@Composable
fun Modal(title: String?, onDismiss: () -> Unit, wide: Boolean = false, actions: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = P
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(16.dp).widthIn(max = if (wide) 640.dp else 460.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(26.dp)).padding(22.dp)) {
            if (title != null) Txt(title, 20, FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 14.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
            if (actions != null) Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

/** Dialog konfirmasi yang bisa ditunggu dari mana saja: if (ask(...)) … */
object Asks {
    class Req(val title: String, val msg: String, val ok: String, val kind: String, val cancel: String, val d: CompletableDeferred<Boolean>)
    val cur = mutableStateOf<Req?>(null)
}
suspend fun ask(title: String, msg: String, ok: String = "Ya", kind: String = "brand", cancel: String = "Batal"): Boolean {
    val d = CompletableDeferred<Boolean>()
    Asks.cur.value = Asks.Req(tx(title), tx(msg), tx(ok), kind, tx(cancel), d)
    return d.await()
}
@Composable
fun AskHost() {
    val r = Asks.cur.value ?: return
    val done = { v: Boolean -> Asks.cur.value = null; r.d.complete(v) }
    Modal(r.title, { done(false) }, actions = {
        Btn(r.cancel, { done(false) }, kind = "ghost")
        Btn(r.ok, { done(true) }, kind = if (r.kind == "danger") "dangerSolid" else "grad")
    }) { Txt(r.msg, 15, c = P.text2) }
}

@Composable fun Gap(h: Int = 16) = Spacer(Modifier.height(h.dp))
@Composable fun ProvideText(c: Color, content: @Composable () -> Unit) = CompositionLocalProvider(LocalContentColor provides c, content = content)
