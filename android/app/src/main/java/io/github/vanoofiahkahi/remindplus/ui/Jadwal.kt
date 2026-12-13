@file:OptIn(ExperimentalLayoutApi::class)

package io.github.vanoofiahkahi.remindplus.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object JadSt {
    val date = mutableStateOf(ttDefaultDate())
    val open = mutableIntStateOf(-1)
    val dir = mutableIntStateOf(0)
    fun go(d0: String) { var d = d0; if (dow(d) == 0) d = addDays(d, if (d > date.value) 1 else -1); if (d == date.value) return; dir.intValue = if (d > date.value) 1 else -1; date.value = d; open.intValue = -1 }
    fun step(n: Int) { var d = addDays(date.value, n); if (dow(d) == 0) d = addDays(d, n); go(d) }
}

fun ttChanged(d: String, open: Int? = null) { ttDay(d)?.c = now(); Store.persist(); if (open != null) JadSt.open.intValue = open }

@Composable
fun JadwalPage() {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    live()
    if (dow(JadSt.date.value) == 0) JadSt.date.value = addDays(JadSt.date.value, 1)
    val td0 = JadSt.date.value
    remember(Unit) { ttPrune(td0); 0 }
    val wk = weekOf(td0)
    Card(pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            Txt(monthYear(wk[0]), 20, FontWeight.ExtraBold, modifier = Modifier.weight(1f), max = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconBtn("qr", { openShare() }); IconBtn("book", { openSubjects() }); IconBtn("sliders", { openTtSettings() })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn("chevl", { JadSt.go(addDays(td0, -7)) })
            Row(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val today = today()
                wk.forEach { d ->
                    val on = d == td0; val dot = ttDotKind(d)
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) p.brand else Color.Transparent)
                        .border(if (d == today && !on) 1.5.dp else 0.dp, if (d == today && !on) p.brand else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { JadSt.go(d) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Txt(HARI_S[dow(d)], 11, FontWeight.Bold, if (on) Color.White.copy(alpha = .85f) else p.text3, max = 1)
                        Txt("${ld(d).dayOfMonth}", 18, FontWeight.ExtraBold, if (on) Color.White else p.text, max = 1)
                        Box(Modifier.size(6.dp).clip(CircleShape).background(when (dot) { "ex" -> p.warn; "vac" -> p.mint; "has" -> if (on) Color.White else p.brand; else -> Color.Transparent }))
                    }
                }
            }
            IconBtn("chevr", { JadSt.go(addDays(td0, 7)) })
        }
        Spacer(Modifier.height(14.dp))
        AnimatedContent(td0, transitionSpec = { (fadeIn() + slideInHorizontally { JadSt.dir.intValue * it / 10 }) togetherWith fadeOut() }, label = "tt",
            modifier = Modifier.pointerInput(Unit) {
                var dx = 0f
                detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (dx < -80) JadSt.step(1) else if (dx > 80) JadSt.step(-1) }) { _, d -> dx += d }
            }) { d -> DayBody(d) }
    }
    @Suppress("UNUSED_EXPRESSION") (ctx to scope)
}

@Composable
private fun DayBody(d: String) {
    val p = P
    val scope = rememberCoroutineScope()
    live()
    val day = ttDay(d)
    val slots = if (day != null) ttSlots(day) else emptyList()
    val lessons = slots.filter { !it.brk }
    val exs = ttExams(d); val used = HashSet<String>()
    val att = slots.map { sl -> ttExamFor(d, sl)?.also { used.add(it.id) } }
    val loose = exs.filter { it.id !in used }.sortedBy { toMin(it.jam) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt(fdS(d), 17, FontWeight.ExtraBold)
                Muted((if (slots.isNotEmpty()) T("{0} pelajaran · selesai {1}", lessons.size, fromMin(slots.last().b)) else tx("Belum diisi")) + if (exs.isNotEmpty()) " · " + T("{0} ujian", exs.size) else "", 13)
            }
            TimeField(null, day?.start ?: S.s("ttStart", "07:00"), { v -> ensureDay(d, v).start = v; ttChanged(d) }, Modifier.width(110.dp))
        }
        vacOf(d)?.let { v ->
            Row(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.mintSoft).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic("palm", 20.dp, p.mint); Spacer(Modifier.width(10.dp))
                Column { Txt(T("Hari libur · {0}", v.n), 14, FontWeight.Bold); Faint(tx("Pengingat pelajaran tidak dibunyikan"), 12) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var li = 0
            slots.forEachIndexed { k, sl ->
                while (li < loose.size && toMin(loose[li].jam) < sl.a) { ExamRow(loose[li]); li++ }
                SlotRow(d, sl, att[k], slots.size)
            }
            while (li < loose.size) { ExamRow(loose[li]); li++ }
        }
        if (slots.isEmpty()) {
            val prev = addDays(d, -7)
            Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ic("cal", 30.dp, p.text3)
                Txt(tx("Belum ada pelajaran"), 16, FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
                if (ttHas(prev)) Btn(T("Salin dari {0}", fdS(prev)), { ttCopyDay(prev, d); Store.toast(T("Disalin dari {0}", fdS(prev))) }, kind = "soft", icon = "copy", small = true)
                else Muted(tx("Tambah pelajaran, atau salin dari hari lain."), 13)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(tx("Pelajaran"), {
                if (subjs().isEmpty()) { Store.toast(tx("Tambahkan mata pelajaran dulu")); openSubjects() }
                else openLesson { s, n -> ensureDay(d).items.put(JSONObject().put("k", "l").put("s", s).put("n", n)); ttChanged(d, -1) }
            }, kind = "grad", icon = "plus", small = true)
            Btn(tx("Istirahat"), { openBreak(null) { l, m -> ensureDay(d).items.put(JSONObject().put("k", "b").put("l", l).put("min", m)); ttChanged(d, -1) } }, kind = "ghost", icon = "plus", small = true)
            Spacer(Modifier.weight(1f))
            MoreMenu(d)
        }
    }
    @Suppress("UNUSED_EXPRESSION") scope
}

@Composable
private fun ExamRow(e: Exam) {
    val p = P
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.warnSoft).border(1.dp, p.warn.copy(alpha = .35f), RoundedCornerShape(16.dp)).clickable { Nav.go("ujian") }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Txt(fromMin(toMin(e.jam)), 14, FontWeight.ExtraBold, modifier = Modifier.width(54.dp))
        Column(Modifier.weight(1f)) { Txt(exLabel(e.mapel), 15, FontWeight.Bold); Faint(e.catatan.ifEmpty { tx("Dari menu Ujian") }, 12, max = 1) }
        Chip(tx("Ujian"), "warn", "cap")
    }
}

@Composable
private fun SlotRow(d: String, s: Slot, ex: Exam?, count: Int) {
    val p = P
    val open = JadSt.open.intValue == s.i
    val nm = nowMin(); val isLive = d == today() && nm >= s.a && nm < s.b
    val it = s.it
    val h = subjHue(it.s).toFloat()
    val col = Color.hsl(h, .72f, if (p.dark) .64f else .46f)
    val items = { ttDay(d)!!.items }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(if (s.brk) p.surface2.copy(alpha = .6f) else if (ex != null) p.warnSoft else Color.hsl(h, .7f, .55f).copy(alpha = if (p.dark) .10f else .07f))
        .border(if (isLive) 2.dp else 1.dp, if (isLive) p.brand else if (s.brk) p.line else col.copy(alpha = .28f), RoundedCornerShape(16.dp))) {
        Row(Modifier.fillMaxWidth().clickable { JadSt.open.intValue = if (open) -1 else s.i }.padding(horizontal = 12.dp, vertical = if (s.brk) 9.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!s.brk) Box(Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(99.dp)).background(col))
            Spacer(Modifier.width(if (s.brk) 4.dp else 10.dp))
            Column(Modifier.width(54.dp)) { Txt(fromMin(s.a), 14, FontWeight.ExtraBold); if (!s.brk) Faint(fromMin(s.b), 12) }
            if (s.brk) {
                Txt(tx(it.l).ifEmpty { tx("Istirahat") } + " · " + T("{0} menit", it.min), 14, FontWeight.SemiBold, p.text2, modifier = Modifier.weight(1f), max = 1)
            } else {
                Column(Modifier.weight(1f)) {
                    Txt(subjName(it.s), 15, FontWeight.Bold, max = 2)
                    val sub = subjOf(it.s)
                    val subT = if (ex != null) exLabel(ex.mapel) + " · " + fromMin(toMin(ex.jam)) else sub?.t ?: ""
                    if (subT.isNotEmpty()) Faint(subT, 12, max = 1)
                    if (it.note.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) { Ic("pencil", 12.dp, p.warn); Spacer(Modifier.width(4.dp)); Txt(it.note, 12, FontWeight.SemiBold, p.warn, max = 2) }
                }
                when {
                    ex != null -> Chip(tx("Ujian"), "warn", "cap")
                    isLive -> Chip(tx("Sekarang"), "brand")
                    else -> Txt(if (it.min > 0) "${it.min}′" else "${it.n}×", 13, FontWeight.Bold, p.text3)
                }
            }
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            FlowRow(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (s.brk) {
                    Btn(tx("Ubah"), { openBreak(it) { l, m -> it.l = l; it.min = m; ttChanged(d) } }, kind = "ghost", icon = "pencil", small = true)
                    Btn(tx("Jadikan pelajaran"), {
                        openToLesson(it) { sid ->
                            val name = tx(it.l).ifEmpty { tx("Istirahat") }
                            it.o.put("k", "l").put("s", sid).put("n", 1).remove("l")   // durasi menit tetap sama
                            ttChanged(d, -1); Store.toast(T("{0} dijadikan pelajaran", name))
                        }
                    }, kind = "ghost", icon = "book", small = true)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBtn("minus", {
                            if (it.min > 0) { if (it.min > 5) { it.min = maxOf(5, it.min - 5); ttChanged(d) } } else if (it.n > 1) { it.n--; ttChanged(d) }
                        })
                        Txt(if (it.min > 0) T("{0} menit", it.min) else T("{0} sesi", it.n), 13, FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                        IconBtn("plus", { if (it.min > 0) it.min = minOf(240, it.min + 5) else it.n = minOf(8, it.n + 1); ttChanged(d) })
                    }
                    if (ex != null) Btn(tx("Lihat ujian"), { Nav.go("ujian") }, kind = "ghost", icon = "cap", small = true)
                    else Btn(tx("Jadikan ujian"), {
                        val e = addExam(subjName(it.s), d, rawMin(s.a)); JadSt.open.intValue = -1
                        Store.toast(if (examNight(e) > now()) T("Ujian ditambah · pengingat {0}", fdt(examNight(e))) else tx("Ujian ditambah"), tx("Lihat")) { Nav.go("ujian") }
                    }, kind = "ghost", icon = "cap", small = true)
                    Btn(tx("Catatan"), { openNote(it) { v -> it.note = v; ttChanged(d) } }, kind = "ghost", icon = "pencil", small = true)
                }
                Spacer(Modifier.weight(1f))
                IconBtn("chevu", { val a = items(); val i = s.i; if (i > 0) { val x = a.get(i); a.put(i, a.get(i - 1)); a.put(i - 1, x); ttChanged(d, i - 1) } }, enabled = s.i > 0)
                IconBtn("chev", { val a = items(); val i = s.i; if (i < a.length() - 1) { val x = a.get(i); a.put(i, a.get(i + 1)); a.put(i + 1, x); ttChanged(d, i + 1) } }, enabled = s.i < count - 1)
                IconBtn("trash", {
                    val a = items(); val i = s.i; val old = a.getJSONObject(i); a.remove(i); ttChanged(d, -1)
                    Store.toast(tx("Dihapus dari jadwal"), tx("Batalkan")) { val dd = ensureDay(d); ttObj().getJSONObject(d).put("items", dd.items.insert(i, old)); ttChanged(d, -1) }
                }, danger = true)
            }
        }
    }
}

@Composable
private fun MoreMenu(d: String) {
    val p = P
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    Box {
        IconBtn("more", { open = true })
        DropdownMenu(open, { open = false }, Modifier.background(p.surface2).widthIn(min = 250.dp)) {
            @Composable fun opt(t: String, ic: String, danger: Boolean = false, f: () -> Unit) =
                DropdownMenuItem({ Txt(tx(t), 15, FontWeight.SemiBold, if (danger) p.danger else p.text) }, { open = false; f() }, trailingIcon = { Ic(ic, 18.dp, if (danger) p.danger else p.text2) })
            opt("Salin dari hari lain…", "copy") { openCopyDay(d) }
            opt("Salin minggu lalu ke hari kosong", "refresh") {
                var n = 0
                weekOf(d).forEach { x -> val s = addDays(x, -7); if (ttHas(s) && !ttHas(x)) { val sd = ttDay(s)!!; ttObj().put(x, JSONObject().put("start", sd.start).put("items", stripNotes(sd.items)).put("c", now())); n++ } }
                if (n > 0) Store.persist()
                Store.toast(if (n > 0) T("{0} hari disalin dari minggu lalu", n) else tx("Tidak ada hari kosong yang bisa diisi"))
            }
            opt("Bagikan lewat QR", "qr") { openShare() }
            opt("Terima jadwal teman", "scan") { openReceive() }
            opt("Impor dari PDF", "upload") { openPdfImport() }
            opt("Mode libur", "palm") { Nav.go("atur:libur") }
            if (ttHas(d)) opt("Kosongkan hari ini", "trash", true) {
                scope.launch { if (ask("Kosongkan jadwal hari ini?", "Semua pelajaran dan istirahat di hari ini dihapus.", "Kosongkan", "danger")) { ttObj().remove(d); Store.persist() } }
            }
            val wk = weekOf(d); val ds = wk.filter { ttHas(it) }
            if (ds.isNotEmpty()) opt("Hapus semua jadwal minggu ini", "trash", true) {
                scope.launch {
                    val range = fdShort(wk.first()) + " – " + fdShort(wk.last())
                    if (!ask("Hapus semua jadwal minggu ini?", T("Jadwal {0} hari ({1}) dihapus. Ujian dan tugas tidak ikut terhapus.", ds.size, range), "Hapus", "danger")) return@launch
                    val old = ds.associateWith { ttObj().getJSONObject(it) }
                    ds.forEach { ttObj().remove(it) }; Store.persist()
                    Store.toast(T("Jadwal {0} hari dihapus", ds.size), tx("Batalkan")) { old.forEach { (k, v) -> ttObj().put(k, v) }; Store.persist(); Store.toast(tx("Dibatalkan")) }
                }
            }
        }
    }
}

/* ---------- dialog jadwal ---------- */
fun openCopyDay(dst: String) {
    val days = ttObj().keys().asSequence().filter { it != dst && ttHas(it) }.sortedDescending().take(21).toList()
    if (days.isEmpty()) { Store.toast(tx("Belum ada hari lain yang sudah diisi")); return }
    Pop.open { close ->
        val p = P
        Modal(tx("Salin dari hari lain"), close, wide = true, actions = { Btn(tx("Batal"), close, kind = "ghost") }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                days.forEach { s ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.surface2).clickable { ttCopyDay(s, dst); close(); Store.toast(T("Disalin dari {0}", fdS(s))) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt(fdS(s), 15, FontWeight.Bold)
                            Faint(ttDay(s)!!.list().filter { !it.isBreak }.joinToString(" · ") { subjName(it.s) }, 12, max = 2)
                        }
                        Ic("chevr", 18.dp, p.text3)
                    }
                }
            }
        }
    }
}

fun openLesson(done: (String, Int) -> Unit) {
    Pop.open { close ->
        val p = P
        var n by remember { mutableIntStateOf(2) }
        Modal(tx("Tambah pelajaran"), close, wide = true, actions = { Btn(tx("Batal"), close, kind = "ghost") }) {
            Label(tx("Jumlah sesi"))
            Seg((1..4).map { "$it" to "$it" }, "$n", { n = it.toInt() })
            Faint(T("1 sesi = {0} menit. Ketuk mata pelajaran untuk menambahkannya.", ttMin), 13, Modifier.padding(top = 8.dp, bottom = 14.dp))
            BoxWithConstraints {
                Grid(if (maxWidth >= 480.dp) 3 else 2, 8.dp, content = subjs().map { s -> @Composable { m: Modifier ->
                    val h = s.h.toFloat()
                    Column(m.heightIn(min = 64.dp).clip(RoundedCornerShape(14.dp)).background(Color.hsl(h, .7f, .55f).copy(alpha = if (p.dark) .14f else .10f))
                        .border(1.dp, Color.hsl(h, .7f, .55f).copy(alpha = .35f), RoundedCornerShape(14.dp)).clickable { done(s.id, n); close() }.padding(10.dp)) {
                        Txt(s.n, 14, FontWeight.Bold, max = 2); if (s.t.isNotEmpty()) Faint(s.t, 11, max = 1)
                    }
                } })
            }
        }
    }
}

fun openBreak(x: TTItem?, done: (String, Int) -> Unit) {
    Pop.open { close ->
        var l by remember { mutableStateOf(tx(x?.l?.ifEmpty { null } ?: "Istirahat")) }
        var m by remember { mutableStateOf("${x?.min ?: 15}") }
        Modal(tx(if (x != null) "Ubah istirahat" else "Tambah istirahat"), close, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Simpan"), { val mm = m.toIntOrNull() ?: 0; if (mm > 0) { done(l.trim().ifEmpty { tx("Istirahat") }, mm); close() } }, kind = "grad")
        }) {
            FlowRow(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Istirahat", "Sholat & makan siang", "Kegiatan pagi", "Sholat Dhuha").forEach { k -> Chip(tx(k), "brand") { l = tx(k) } }
            }
            Field(tx("Nama"), l, { l = it }, Modifier.padding(bottom = 14.dp))
            Field(tx("Durasi (menit)"), m, { m = it }, number = true)
        }
    }
}

/** Kegiatan/istirahat → pelajaran biasa: pilih mapel, atau buat mapel baru bernama kegiatan itu. */
fun openToLesson(x: TTItem, done: (String) -> Unit) {
    val name = tx(x.l).trim(); val key = name.lowercase()
    Pop.open { close ->
        val p = P
        val subs = subjs().sortedByDescending { it.n.lowercase() == key }
        val newHue = (S.arr("subj").length() * 47 + 15) % 360
        @Composable fun tile(m: Modifier, h: Int, title: String, sub: String, plus: Boolean, f: () -> Unit) {
            Column(m.heightIn(min = 64.dp).clip(RoundedCornerShape(14.dp)).background(Color.hsl(h.toFloat(), .7f, .55f).copy(alpha = if (p.dark) .14f else .10f))
                .border(1.dp, Color.hsl(h.toFloat(), .7f, .55f).copy(alpha = .35f), RoundedCornerShape(14.dp)).clickable { f(); close() }.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { if (plus) { Ic("plus", 15.dp, p.text); Spacer(Modifier.width(4.dp)) }; Txt(title, 14, FontWeight.Bold, max = 3) }
                if (sub.isNotEmpty()) Faint(sub, 11, max = 2)
            }
        }
        Modal(tx("Jadikan pelajaran"), close, wide = true, actions = { Btn(tx("Batal"), close, kind = "ghost") }) {
            Muted(T("{0} · {1} menit", name.ifEmpty { tx("Kegiatan") }, x.min) + ". " + tx("Durasinya tetap sama. Pilih mata pelajarannya:"), 13, Modifier.padding(bottom = 14.dp))
            val tiles = buildList<@Composable (Modifier) -> Unit> {
                if (name.isNotEmpty()) add { m -> tile(m, newHue, name, tx("Buat mata pelajaran baru"), true) {
                    val ex = subjs().find { it.n.lowercase() == key }
                    if (ex != null) done(ex.id) else { val id = uid(); S.arr("subj").put(JSONObject().put("id", id).put("n", name.take(80)).put("t", "").put("h", newHue)); done(id) }
                } }
                subs.forEach { s -> add { m -> tile(m, s.h, s.n, s.t, false) { done(s.id) } } }
            }
            BoxWithConstraints { Grid(if (maxWidth >= 480.dp) 3 else 2, 8.dp, content = tiles) }
        }
    }
}

fun openNote(it: TTItem, done: (String) -> Unit) {
    Pop.open { close ->
        var v by remember { mutableStateOf(it.note) }
        Modal(tx("Catatan pelajaran"), close, actions = {
            Btn(tx("Batal"), close, kind = "ghost"); Btn(tx("Simpan"), { done(v.trim()); close() }, kind = "grad")
        }) {
            Muted(subjName(it.s), 13, Modifier.padding(bottom = 10.dp))
            Field(null, v, { v = it }, singleLine = false, minLines = 3, placeholder = tx("Contoh: bawa kalkulator, hal. 45–50"))
        }
    }
}

fun openTtSettings() {
    Pop.open { close ->
        var mn by remember { mutableStateOf("${S.i("ttMin", 35)}") }
        var st by remember { mutableStateOf(S.s("ttStart", "07:00")) }
        var lead by remember { mutableStateOf("${RS.i("ttLead")}") }
        Modal(tx("Pengaturan jadwal"), close, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Simpan"), {
                S.put("ttMin", maxOf(5, mn.toIntOrNull() ?: 35)); S.put("ttStart", st.ifEmpty { "07:00" })
                val l = lead.toIntOrNull() ?: 0
                if (RS.i("ttLead") != l) { RS.put("ttLead", l); RS.put("ttAt", now()) }
                Store.persist(); close(); Store.toast(tx("Pengaturan jadwal disimpan"))
            }, kind = "grad")
        }) {
            Field(tx("Durasi 1 sesi (menit)"), mn, { mn = it }, Modifier.padding(bottom = 14.dp), number = true)
            TimeField(tx("Jam mulai biasanya"), st, { st = it }, Modifier.padding(bottom = 14.dp))
            SelectField(tx("Ingatkan sebelum pelajaran"), listOf(0, 5, 10, 15).map { "$it" to if (it > 0) T("{0} menit sebelum", it) else tx("Mati") }, lead, { lead = it })
            Faint(tx("Muncul sebagai notifikasi biasa, tanpa alarm."), 13, Modifier.padding(top = 10.dp))
        }
    }
}

fun openSubjects() {
    Pop.open { close ->
        val p = P
        live()
        Modal(tx("Mata pelajaran & guru"), close, wide = true, actions = { Btn(tx("Selesai"), close, kind = "grad") }) {
            val list = subjs()
            if (list.isEmpty()) Faint(tx("Belum ada."), 14)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                list.forEachIndexed { i, s ->
                    androidx.compose.runtime.key(s.id) {
                        var n by remember { mutableStateOf(s.n) }
                        var t by remember { mutableStateOf(s.t) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(Color.hsl(s.h.toFloat(), .72f, .58f))); Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Field(null, n, { n = it; s.n = it.trim().ifEmpty { tx("Tanpa nama") }; Store.persist() }, placeholder = tx("Mata pelajaran"))
                                Field(null, t, { t = it; s.t = it.trim(); Store.persist() }, placeholder = tx("Guru"))
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Column(Modifier.clip(RoundedCornerShape(11.dp)).background(if (s.g) p.warnSoft else p.surface2).border(1.dp, if (s.g) p.warn else p.line, RoundedCornerShape(11.dp))
                                    .clickable { s.g = !s.g; Store.persist() }.padding(horizontal = 8.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Ic("trophy", 16.dp, if (s.g) p.warn else p.text3); Txt(tx("Nilai"), 10, FontWeight.Bold, if (s.g) p.warn else p.text3)
                                }
                                IconBtn("x", {
                                    val arr = S.arr("subj"); val old = arr.getJSONObject(i); arr.remove(i); Store.persist()
                                    Store.toast(T("{0} dihapus", s.n), tx("Batalkan")) { S.put("subj", S.arr("subj").insert(i, old)); Store.persist() }
                                }, danger = true)
                            }
                        }
                    }
                }
            }
            Btn(tx("Tambah"), { val n = S.arr("subj").length(); S.arr("subj").put(JSONObject().put("id", uid()).put("n", tx("Mapel baru")).put("t", "").put("h", (n * 47 + 15) % 360)); Store.persist() },
                Modifier.padding(top = 12.dp), kind = "soft", icon = "plus", small = true)
        }
    }
}

/** Tambah PR dari pelajaran yang baru selesai. */
fun hwModal(s: Slot) {
    val name = subjName(s.it.s)
    Pop.open { close ->
        var n by remember { mutableStateOf(T("PR {0}", name)) }
        var di by remember { mutableStateOf("1") }
        var dl by remember { mutableStateOf(hwDeadline(s.it.s)) }
        Modal(T("PR {0}", name), close, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Tambah"), {
                val ds = diffs(); addTask(n.trim().ifEmpty { T("PR {0}", name) }, ds[(di.toIntOrNull() ?: 0).coerceIn(0, ds.size - 1)], dl, true)
                hwMark(s); close(); Store.toast(tx("PR ditambahkan ke Tugas"), tx("Lihat")) { Nav.go("tugas") }
            }, kind = "grad")
        }) {
            Field(tx("Nama tugas"), n, { n = it }, Modifier.padding(bottom = 14.dp))
            SelectField(tx("Kesulitan"), diffs().mapIndexed { i, d -> "$i" to T("{0} · {1} poin", tx(d.s("n")), d.i("p")) }, di, { di = it }, Modifier.padding(bottom = 14.dp))
            DateTimeField(tx("Deadline"), dl, { dl = it })
            Faint(tx("Deadline otomatis diisi dengan pelajaran yang sama berikutnya di jadwal."), 13, Modifier.padding(top = 10.dp))
        }
    }
}

/* ---------- Bagikan lewat QR ---------- */
@Composable
fun QrImage(text: String, modifier: Modifier = Modifier): Boolean {
    val code = remember(text) { try { QR.make(text, 'L') } catch (_: Exception) { null } } ?: return false
    Canvas(modifier.aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color.White)) {
        val q = 3; val n = code.size + q * 2; val c = size.width / n
        for (y in 0 until code.size) for (x in 0 until code.size) if (code.get(x, y)) drawRect(Color(0xFF0E1020), Offset((x + q) * c, (y + q) * c), Size(c + .6f, c + .6f))
    }
    return true
}

fun openShare() {
    Pop.open { close ->
        val p = P
        val ctx = LocalContext.current
        val base = weekOf(JadSt.date.value)
        val ranges = listOf(Triple("w0", tx("Minggu ini"), base), Triple("w1", tx("Minggu depan"), weekOf(addDays(base[0], 7))), Triple("w2", tx("2 minggu"), base + weekOf(addDays(base[0], 7))))
        var rk by remember { mutableStateOf("w0") }
        var ex by remember { mutableStateOf(true) }
        val ds = ranges.first { it.first == rk }.third
        val by = displayName().let { if (it == tx("Kamu")) "" else it }
        val pk = remember(rk, ex) { TtShare.pack(ds, ex, by) }
        Modal(tx("Bagikan jadwal"), close, wide = true, actions = { Btn(tx("Tutup"), close, kind = "ghost") }) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Seg(ranges.map { it.first to it.second }, rk, { rk = it })
                Faint(fdShort(ds.first()) + " – " + fdShort(ds.last()), 13, Modifier.padding(top = 8.dp, bottom = 10.dp))
                if (pk.nd == 0) {
                    Column(Modifier.size(240.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Ic("cal", 28.dp, p.text3); Muted(tx("Belum ada jadwal di rentang ini"), 13, Modifier.padding(12.dp))
                    }
                } else {
                    val ok = QrImage(pk.url, Modifier.widthIn(max = 280.dp).fillMaxWidth())
                    if (!ok) Muted(tx("Jadwal terlalu panjang untuk satu QR. Pilih rentang yang lebih pendek, atau bagikan lewat link."), 13, Modifier.padding(12.dp))
                    Muted(T("{0} hari", pk.nd) + if (pk.ne > 0) " · " + T("{0} ujian", pk.ne) else "", 13, Modifier.padding(top = 10.dp))
                }
                SwitchRow(tx("Sertakan jadwal ujian"), ex, { ex = it }, Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    Btn(tx("Bagikan link"), { Native.share(ctx, pk.url, if (by.isEmpty()) tx("Jadwal pelajaran") else T("Jadwal pelajaran dari {0}", by)) }, kind = "grad", icon = "share", small = true, enabled = pk.nd > 0)
                    Btn(tx("Salin link"), { Native.copy(ctx, pk.url, "Link disalin") }, kind = "ghost", icon = "copy", small = true, enabled = pk.nd > 0)
                }
                Faint(tx("Teman cukup memindai QR ini dengan kamera HP, lalu membuka link-nya."), 13)
                Btn(tx("Terima jadwal teman"), { close(); openReceive() }, Modifier.padding(top = 10.dp), kind = "soft", icon = "scan", small = true)
            }
        }
    }
}

/* ---------- Terima jadwal: tempel link atau buka link/QR dari kamera ---------- */
object Imports {
    val pending = mutableStateOf<String?>(null)
    fun open(payload: String) {
        val o = try { TtShare.unpack(payload) } catch (_: Exception) { Store.toast(tx("Link jadwal rusak atau tidak lengkap")); return }
        importData(o)
    }
}

fun openReceive() {
    Pop.open { close ->
        val p = P
        val ctx = LocalContext.current
        var link by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf<String?>(null) }
        val go = { t: String ->
            val pl = TtShare.payloadOf(t)
            if (pl == null) msg = tx("Ini bukan QR jadwal remind+") else { close(); Imports.open(pl) }
        }
        Modal(tx("Terima jadwal teman"), close, actions = { Btn(tx("Tutup"), close, kind = "ghost") }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surface2).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ic("scan", 30.dp, p.brand)
                Txt(tx("Pindai QR teman dengan aplikasi Kamera HP atau Google Lens, lalu buka link yang muncul. Jadwalnya langsung masuk ke remind+."), 14, c = p.text2, modifier = Modifier.padding(top = 8.dp))
            }
            Label(tx("Atau tempel link jadwal")).also { Spacer(Modifier.height(14.dp)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Field(null, link, { link = it; msg = null }, Modifier.weight(1f), placeholder = "https://…#tt=…", onDone = { go(link) })
                Spacer(Modifier.width(8.dp))
                Btn(tx("Buka"), { go(link) }, kind = "grad", small = true)
            }
            Btn(tx("Tempel dari papan klip"), { val t = Native.paste(ctx); link = t; if (t.isNotBlank()) go(t) }, Modifier.padding(top = 10.dp), kind = "ghost", icon = "copy", small = true)
            if (msg != null) Txt(msg!!, 13, FontWeight.SemiBold, p.danger, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

/** Pratinjau sebelum jadwal disimpan (dari link teman atau hasil baca PDF). */
fun importData(o: JSONObject, note: String = "") {
    val plan = TtShare.plan(o)
    if (plan.days.isEmpty()) { Store.toast(tx("Link jadwal ini kosong")); return }
    Pop.open { close ->
        val p = P
        var all by remember { mutableStateOf(false) }
        var addEx by remember { mutableStateOf(true) }
        Modal(o.s("title").ifEmpty { tx("Terima jadwal") }, close, wide = true, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Terima"), {
                val (nd, ne) = TtShare.apply(plan, all, addEx && plan.newEx.isNotEmpty())
                close(); JadSt.date.value = plan.days[0].optString(0); Nav.go("jadwal")
                Store.toast(T("Jadwal diterima · {0} hari", nd) + if (ne > 0) " · " + T("{0} ujian", ne) else "")
            }, kind = "grad")
        }) {
            Muted((if (o.s("by").isNotEmpty()) T("Dari {0}", o.s("by")) + " · " else "") + T("{0} hari", plan.days.size) + if (plan.exs.isNotEmpty()) " · " + T("{0} ujian", plan.exs.size) else "", 13, Modifier.padding(bottom = 10.dp))
            if (note.isNotEmpty()) Row(Modifier.padding(bottom = 10.dp).clip(RoundedCornerShape(12.dp)).background(p.brandSoft).padding(10.dp)) { Ic("info", 16.dp, p.brand); Spacer(Modifier.width(8.dp)); Faint(note, 13) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                plan.days.forEach { d ->
                    val date = d.optString(0); val items = d.optJSONArray(2) ?: JSONArray()
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surface2).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt(fdS(date), 14, FontWeight.Bold)
                            Faint((0 until items.length()).mapNotNull { items.optJSONArray(it) }.filter { it.optInt(0) >= 0 }.joinToString(" · ") { TtShare.sname(o, it.optInt(0)) }, 12, max = 3)
                        }
                        if (ttHas(date)) Chip(tx("sudah ada"))
                    }
                }
            }
            if (plan.clash > 0) Seg(listOf("empty" to tx("Isi hari kosong saja"), "all" to tx("Timpa semua")), if (all) "all" else "empty", { all = it == "all" }, Modifier.padding(top = 12.dp), full = true)
            if (plan.newEx.isNotEmpty()) SwitchRow(T("Tambahkan {0} ujian", plan.newEx.size), addEx, { addEx = it }, Modifier.padding(top = 8.dp))
            val m = o.optInt("m", 0)
            if (m > 0 && m != ttMin) Faint(T("Catatan: satu sesi di jadwal ini {0} menit, sedangkan milikmu {1} menit.", m, ttMin), 13, Modifier.padding(top = 10.dp))
        }
    }
}

/* ---------- Impor dari PDF (dibaca di perangkat, Gemini untuk format lain) ---------- */
const val PDF_MAX_MB = 15
fun openPdfImport() {
    Pop.open { close ->
        val p = P
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        var uri by remember { mutableStateOf<Uri?>(null) }
        var fname by remember { mutableStateOf("") }
        var kelas by remember { mutableStateOf(Store.prefs.getString("pdfKelas", "") ?: "") }
        var wk by remember { mutableStateOf("0") }
        var weeks by remember { mutableStateOf("4") }
        var keyEdit by remember { mutableStateOf(false) }
        var key by remember { mutableStateOf("") }
        var saved by remember { mutableStateOf(Store.prefs.getString("geminiKey", "") ?: "") }
        var busy by remember { mutableStateOf(false) }
        var status by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
        var classes by remember { mutableStateOf<List<String>>(emptyList()) }
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
            if (u != null) {
                uri = u; status = null; classes = emptyList()
                fname = try { ctx.contentResolver.query(u, null, null, null, null)?.use { c -> val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME); if (c.moveToFirst() && i >= 0) c.getString(i) else null } } catch (_: Exception) { null } ?: "PDF"
            }
        }
        fun start() {
            if (busy) return
            val u = uri ?: run { status = tx("Pilih file PDF dulu.") to true; return }
            if (kelas.isBlank()) { status = tx("Tulis kelasmu seperti di PDF, misalnya Y9.") to true; return }
            val k = kelas.trim(); val typed = key.trim(); val apiKey = typed.ifEmpty { saved }
            busy = true; classes = emptyList(); status = tx("Membaca PDF…") to false
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) { ctx.contentResolver.openInputStream(u)!!.use { it.readBytes() } }
                    if (bytes.size > PDF_MAX_MB * 1048576) { busy = false; status = T("PDF terlalu besar (maksimal {0} MB).", PDF_MAX_MB) to true; return@launch }
                    var res: PdfSched.Result? = try { withContext(Dispatchers.Default) { PdfSched.read(bytes, k) } } catch (_: Exception) { null }
                    var o = res?.let { pdfToData(it, k, wk.toInt(), weeks.toInt()) }
                    if (o == null || (o.optJSONArray("d")!!.length() == 0 && res!!.classes.isEmpty())) {
                        if (apiKey.isEmpty()) { busy = false; status = tx("PDF ini bukan format jadwal sekolah yang dikenal. Tempel kunci API Gemini di atas agar bisa dibaca dengan AI.") to true; keyEdit = true; return@launch }
                        status = tx("Gemini sedang membaca PDF… biasanya 10–60 detik.") to false
                        res = Gemini.readSchedule(bytes, k, apiKey)
                        if (typed.isNotEmpty()) { Store.prefs.edit().putString("geminiKey", typed).apply(); saved = typed; key = ""; keyEdit = false }
                        o = pdfToData(res, k, wk.toInt(), weeks.toInt())
                    }
                    if (o.optJSONArray("d")!!.length() == 0) {
                        busy = false
                        if (res!!.classes.isNotEmpty()) { classes = res.classes; status = T("Kelas {0} tidak ditemukan. Pilih kelasmu:", k) to true }
                        else status = tx("Gemini tidak menemukan jadwal di PDF ini. Pastikan PDF-nya berisi jadwal pelajaran.") to true
                        return@launch
                    }
                    Store.prefs.edit().putString("pdfKelas", k).apply()
                    busy = false; close()
                    importData(o, if (o.optBoolean("dated")) tx("Tanggal diambil langsung dari PDF, jadi pilihan minggu dan pengulangan tidak dipakai.") else "")
                } catch (e: GeminiErr) { busy = false; status = tx(e.message ?: "") to true }
                catch (e: Exception) { busy = false; status = (tx("PDF ini tidak bisa dibaca.") + " " + tx(e.message ?: "")).trim() to true }
            }
        }
        Modal(tx("Impor jadwal dari PDF"), close, wide = true, actions = {
            Btn(tx("Batal"), close, kind = "ghost"); Btn(tx("Baca PDF"), { start() }, kind = "grad", enabled = !busy)
        }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (uri != null) p.brandSoft else p.surface2)
                .border(1.5.dp, if (uri != null) p.brand else p.line2, RoundedCornerShape(18.dp)).clickable { pick.launch(arrayOf("application/pdf")) }.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Ic("upload", 28.dp, p.brand)
                Txt(if (uri != null) fname else tx("Pilih file PDF jadwal"), 15, FontWeight.Bold, modifier = Modifier.padding(top = 8.dp), max = 2)
                Faint(T("Jadwal sekolah, atau format lain dengan AI · maksimal {0} MB", PDF_MAX_MB), 12)
            }
            Spacer(Modifier.height(14.dp))
            if (saved.isNotEmpty() && !keyEdit) {
                Label(tx("Kunci API Gemini"))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Txt("✓ " + tx("Kunci tersimpan"), 14, FontWeight.SemiBold)
                    Chip(tx("Ganti")) { keyEdit = true }
                    Chip(tx("Hapus")) { Store.prefs.edit().remove("geminiKey").apply(); saved = "" }
                }
            } else {
                Field(tx("Kunci API Gemini (opsional, untuk format lain)"), key, { key = it }, placeholder = "AIza…", password = true)
                Row(Modifier.padding(top = 4.dp)) {
                    Faint(tx("Gratis di") + " ", 12)
                    Txt("aistudio.google.com/apikey", 12, FontWeight.Bold, p.brand, modifier = Modifier.clickable { Native.open(ctx, "https://aistudio.google.com/apikey") })
                    Faint(". " + tx("Kunci hanya disimpan di perangkat ini."), 12)
                }
            }
            Spacer(Modifier.height(14.dp))
            Field(tx("Kelas kamu di PDF"), kelas, { kelas = it }, Modifier.padding(bottom = 14.dp), placeholder = tx("Contoh: Y9, 8A"))
            Label(tx("Isi mulai"))
            Seg(listOf("0" to tx("Minggu ini"), "1" to tx("Minggu depan")), wk, { wk = it }, Modifier.padding(bottom = 14.dp), full = true)
            SelectField(tx("Ulangi jadwal selama"), listOf(1, 2, 4, 8, 12, 16).map { "$it" to T("{0} minggu", it) }, weeks, { weeks = it }, Modifier.padding(bottom = 12.dp))
            Faint(tx("Jadwal sekolah (Regular Program Schedule) dibaca langsung di perangkat ini. Format lain dikirim ke Google Gemini untuk dibaca, memakai kunci API milikmu. Hasilnya bisa kamu periksa dulu sebelum disimpan."), 12)
            status?.let { (m, err) ->
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (err) p.dangerSoft else p.brandSoft).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (busy) { CircularProgressIndicator(Modifier.size(16.dp), color = p.brand, strokeWidth = 2.dp); Spacer(Modifier.width(10.dp)) } else { Ic("warn", 16.dp, if (err) p.danger else p.brand); Spacer(Modifier.width(8.dp)) }
                        Txt(m, 13, FontWeight.SemiBold, if (err) p.danger else p.text)
                    }
                    if (classes.isNotEmpty()) FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { c -> Chip(c, "brand") { kelas = c; start() } }
                    }
                }
            }
        }
    }
}
