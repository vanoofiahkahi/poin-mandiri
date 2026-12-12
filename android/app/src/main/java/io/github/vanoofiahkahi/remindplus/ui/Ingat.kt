@file:OptIn(ExperimentalLayoutApi::class)

package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.launch
import org.json.JSONObject

fun remRule(r: Rem) = when (r.rep) {
    "daily" -> "FREQ=DAILY"
    "weekly" -> "FREQ=WEEKLY;BYDAY=" + r.days().joinToString(",") { BYDAY[it.coerceIn(0, 6)] }
    "monthly" -> "FREQ=MONTHLY;BYMONTHDAY=" + ld(r.date).dayOfMonth
    "yearly" -> "FREQ=YEARLY"
    else -> ""
}

class RemForm(r: Rem?, cat0: String) {
    var cat by mutableStateOf(r?.cat ?: cat0)
    var t by mutableStateOf(r?.t ?: "")
    var rep by mutableStateOf(r?.rep ?: "once")
    val days = mutableStateListOf<Int>().apply { addAll(r?.days() ?: listOf(1)) }
    var date by mutableStateOf(r?.date?.ifEmpty { null } ?: addDays(today(), 1))
    var end by mutableStateOf(r?.end ?: "")
    var jam by mutableStateOf(r?.jam ?: "07:00")
    var lead by mutableStateOf(r?.lead ?: "eve")
    var note by mutableStateOf(r?.note ?: "")
    var pts by mutableStateOf("${r?.pts ?: 0}")
    fun read(): JSONObject? {
        if (t.isBlank()) { Store.toast(tx("Isi judul pengingat")); return null }
        if (rep == "weekly" && days.isEmpty()) { Store.toast(tx("Pilih minimal satu hari")); return null }
        if (rep in listOf("once", "monthly", "yearly") && date.isEmpty()) { Store.toast(tx("Pilih tanggal")); return null }
        val e = if (rep == "once" && end > date) end else ""
        return JSONObject().put("cat", cat).put("t", t.trim()).put("rep", rep).put("days", jarr(days.toList())).put("end", e).put("date", date.ifEmpty { today() })
            .put("jam", jam.ifEmpty { "07:00" }).put("lead", if (lead == "eve" || lead == "both") lead else lead.toIntOrNull() ?: 0).put("note", note.trim())
            .put("pts", pts.filter { it.isDigit() }.toIntOrNull() ?: 0)
    }
}

@Composable
fun RemFormUi(f: RemForm) {
    val p = P
    BoxWithConstraints {
        val wide = maxWidth >= 640.dp
        val cats = REM_CAT.entries.toList()
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { cats.forEach { (k, c) -> CatBtn(k, c, f, Modifier.weight(1f)) } }
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { cats.forEach { (k, c) -> CatBtn(k, c, f, Modifier.fillMaxWidth()) } }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (REM_TPL[f.cat] ?: emptyList()).forEach { tp ->
            Box(Modifier.clip(RoundedCornerShape(99.dp)).background(p.surface2).border(1.dp, p.line2, RoundedCornerShape(99.dp)).clickable {
                f.t = tx(tp.n); f.rep = tp.rep; f.jam = tp.jam; f.lead = tp.lead
                if (tp.days.isNotEmpty()) { f.days.clear(); f.days.addAll(tp.days) }
                if (f.date.isEmpty()) f.date = addDays(today(), 1)
            }.padding(horizontal = 12.dp, vertical = 7.dp)) { Txt(tx(tp.n), 13, FontWeight.SemiBold, p.text2, max = 1) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FormRow(640, listOf(
            2f to { m -> Field(tx("Judul"), f.t, { f.t = it }, m, placeholder = tx("Contoh: Bawa baju olahraga")) },
            1f to { m -> SelectField(tx("Ulangi"), REP_N.map { (k, n) -> k to tx(n) }, f.rep, { f.rep = it }, m) }))
        FormRow(760, buildList {
            if (f.rep != "daily" && f.rep != "weekly") add(col(1f) { m: Modifier ->
                DateField(tx(when (f.rep) { "monthly" -> "Mulai (tanggal tiap bulan)"; "yearly" -> "Tanggal (tiap tahun)"; else -> "Tanggal" }), f.date, { f.date = it }, m)
            })
            if (f.rep == "once") add(col(1f) { m: Modifier ->
                Column(m) {
                    DateField(tx("Sampai (opsional)"), f.end, { f.end = it }, placeholder = "Satu hari")
                    if (f.end.isNotEmpty()) Txt(tx("Hapus"), 12, FontWeight.Bold, P.danger, modifier = Modifier.padding(top = 4.dp).clickable { f.end = "" })
                }
            })
            if (f.rep == "weekly") add(col(1.6f) { m: Modifier ->
                Column(m) {
                    Label(tx("Hari"))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(1, 2, 3, 4, 5, 6, 0).forEach { d ->
                            val on = f.days.contains(d)
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(if (on) p.brand else p.surface2).border(1.dp, if (on) p.brand else p.line2, RoundedCornerShape(11.dp))
                                .clickable { if (on) f.days.remove(d) else f.days.add(d) }, contentAlignment = Alignment.Center) {
                                Txt(HARI_S[d], 12, FontWeight.Bold, if (on) Color.White else p.text2)
                            }
                        }
                    }
                }
            })
            add(col(1f) { m: Modifier -> TimeField(tx("Jam"), f.jam, { f.jam = it }, m) })
            add(col(1.3f) { m: Modifier -> SelectField(tx("Ingatkan"), LEAD.map { (k, n) -> k to tx(n) }, f.lead, { f.lead = it }, m) })
        })
        FormRow(640, listOf(
            2f to { m -> Field(tx("Catatan (opsional)"), f.note, { f.note = it }, m, placeholder = tx("Contoh: kaos olahraga + sepatu")) },
            1f to { m -> Field(tx("Poin saat selesai (opsional)"), f.pts, { f.pts = it }, m, number = true) }))
    }
}

@Composable
private fun CatBtn(k: String, c: RemCat, f: RemForm, modifier: Modifier) {
    val p = P
    val on = f.cat == k
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(if (on) p.toneSoft(c.tone) else p.surface2).border(1.5.dp, if (on) p.tone(c.tone) else p.line, RoundedCornerShape(16.dp))
        .clickable { f.cat = k }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Lead(c.ic, c.tone, 36.dp); Spacer(Modifier.width(10.dp))
        Column { Txt(tx(c.n), 14, FontWeight.Bold, max = 1); Faint(tx(c.sub), 12, max = 1) }
    }
}

@Composable
fun IngatPage() {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val nw = live()
    Perm.notifTick.intValue
    var rcat by rememberSaveable { mutableStateOf("semua") }
    var fcat by rememberSaveable { mutableStateOf("sekolah") }
    val form = remember { mutableStateOf(RemForm(null, fcat)) }
    val td = today()
    if (Native.notifPermission() != "granted") Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Lead("bell", "brand"); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Txt(tx("Izinkan notifikasi"), 15, FontWeight.Bold); Muted(tx("Pengingat di menu ini muncul sebagai notifikasi biasa, tanpa sirene atau alarm."), 13) }
        }
        Btn(tx("Izinkan"), { if (Native.notifPermission() == "denied") Native.appNotifSettings(ctx) else Perm.notif { if (it) Store.toast(tx("Notifikasi aktif")) } }, Modifier.padding(top = 12.dp), kind = "grad", icon = "bell")
    }
    if (Native.notifPermission() != "granted") Spacer(Modifier.height(16.dp))
    Card {
        H2(tx("Tambah pengingat"))
        Sub(tx("Untuk hal di luar pelajaran. Muncul sebagai notifikasi biasa, tanpa alarm. Pilih contoh di bawah atau tulis sendiri."))
        RemFormUi(form.value)
        Btn(tx("Tambah pengingat"), {
            form.value.read()?.let { d ->
                d.put("id", uid()).put("done", org.json.JSONArray()).put("start", today()).put("c", now())
                S.arr("rem").put(d); Store.persist(); fcat = d.s("cat")
                val n = Rem(d); val nx = remNext(n)
                Store.toast(if (nx != null) { val dd = dayDiff(remAt(n, nx)); T("Pengingat ditambah · {0} {1}", if (dd == 0) tx("hari ini") else if (dd == 1) tx("besok") else fd(remAt(n, nx)), hhmm(n.jam)) } else tx("Pengingat ditambah"))
                form.value = RemForm(null, fcat)
            }
        }, Modifier.padding(top = 14.dp), kind = "grad", icon = "plus")
    }
    val all = rems()
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 22.dp, bottom = 4.dp)) {
        Seg(listOf("semua" to "Semua", "sekolah" to "Sekolah", "pribadi" to "Pribadi", "acara" to "Acara sekolah").map { (k, n) -> k to tx(n) + " · " + (if (k == "semua") all.size else all.count { it.cat == k }) }, rcat, { rcat = it })
    }
    val list = all.filter { rcat == "semua" || it.cat == rcat }
    val today0 = mutableListOf<Pair<Rem, String>>(); val missed = mutableListOf<Pair<Rem, String>>(); val next = mutableListOf<Pair<Rem, String>>(); val done = mutableListOf<Pair<Rem, String>>()
    list.forEach { r ->
        val tOcc = remOcc(r, nw, nw).firstOrNull()
        if (tOcc != null && !r.done().contains(tOcc)) today0.add(r to tOcc)
        else if (r.rep == "once" && r.date < td && !r.done().contains(r.date)) missed.add(r to r.date)
        else { val n = remNext(r); if (n != null) next.add(r to n) else done.add(r to r.date) }
    }
    today0.sortBy { remAt(it.first, it.second) }; next.sortBy { remAt(it.first, it.second) }
    if (list.isEmpty()) { Spacer(Modifier.height(12.dp)); Card { Empty("bell", tx("Belum ada pengingat"), tx("Tambahkan pengingat sekolah atau pribadi di atas.")) } }
    @Composable fun sec(title: String, arr: List<Pair<Rem, String>>, kind: String) {
        if (arr.isEmpty()) return
        SecTitle(tx(title), arr.size)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            arr.forEach { (r, d) ->
                val c = remCat(r.cat); val at = remAt(r, d); val rule = remRule(r)
                Item({ Lead(c.ic, c.tone) }, done = kind == "done", actions = {
                    if (kind == "today" || kind == "missed") Btn(tx("Selesai"), { remDone(r.id, d) }, kind = "mint", icon = "check", small = true)
                    if (kind != "done" && kind != "missed") Btn(tx("Kalender"), {
                        val st = if (rule.isNotEmpty()) remAt(r, remNext(r) ?: d) else at
                        Native.calendar(ctx, "🔔 " + r.t, st, st + 1_800_000, remSched(r) + if (r.note.isNotEmpty()) ". " + r.note else "", rule)
                    }, kind = "ghost", icon = "cal", small = true)
                    IconBtn("pencil", { openRemEdit(r.id) })
                    IconBtn("trash", { scope.launch { if (ask("Hapus pengingat?", "Pengingat ini dan jadwal berulangnya dihapus.", "Hapus", "danger")) { S.arr("rem").removeWhere { it.s("id") == r.id }; Store.persist() } } }, danger = true)
                }) {
                    Txt(r.t, 16, FontWeight.Bold)
                    Faint(remSched(r) + if (r.note.isNotEmpty()) " · " + r.note else "", 13, Modifier.padding(top = 2.dp))
                    Meta {
                        Chip(tx(c.n), c.tone)
                        when (kind) {
                            "today" -> Chip(T("Hari ini {0}", hhmm(r.jam)) + if (at < nw) " · " + tx("lewat") else "", if (at < nw) "warn" else "brand", "clock")
                            "missed" -> Chip(tx("Terlewat"), "danger", "warn")
                            "next" -> Chip((if (dayDiff(at) == 1) tx("Besok") else fd(at)) + " " + hhmm(r.jam), "", "cal")
                            else -> Chip(tx("Selesai"), "mint", "check")
                        }
                        Chip(tx(LEAD[r.lead] ?: ""), "", "bell")
                        if (r.pts > 0) Chip("+${r.pts}", "", "spark")
                    }
                }
            }
        }
    }
    sec("Hari ini", today0, "today"); sec("Terlewat", missed, "missed"); sec("Akan datang", next, "next"); sec("Selesai", done.take(10), "done")
}

fun openRemEdit(id: String) {
    val r = rems().find { it.id == id } ?: return
    Pop.open { close ->
        val f = remember { RemForm(r, r.cat) }
        Modal(tx("Ubah pengingat"), close, wide = true, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Simpan"), { f.read()?.let { d -> d.keys().forEach { k -> r.o.put(k, d.opt(k)) }; r.c = now(); Store.persist(); close(); Store.toast(tx("Pengingat diperbarui")) } }, kind = "grad")
        }) { RemFormUi(f) }
    }
}
