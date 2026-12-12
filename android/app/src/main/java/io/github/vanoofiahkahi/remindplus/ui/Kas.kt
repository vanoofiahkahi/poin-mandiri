package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.launch
import org.json.JSONObject

val BYDAY = listOf("SU", "MO", "TU", "WE", "TH", "FR", "SA")
fun kasRule(k: Kas) = when (k.f) { "w" -> "FREQ=WEEKLY;BYDAY=" + BYDAY[k.dow.coerceIn(0, 6)]; "s" -> "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"; else -> "FREQ=MONTHLY;BYMONTHDAY=" + k.dom }

/** Isian formulir kas (dipakai untuk tambah dan ubah). */
class KasForm(k: Kas?) {
    var n by mutableStateOf(k?.n ?: tx("Uang kas kelas"))
    var amt by mutableStateOf("${k?.amt ?: 5000}")
    var f by mutableStateOf(k?.f ?: "w")
    var dow by mutableStateOf("${k?.dow ?: 1}")
    var dom by mutableStateOf("${k?.dom ?: 1}")
    var jam by mutableStateOf(k?.jam ?: "06:30")
    var bonus by mutableStateOf("${k?.bonus ?: 5}")
    var h1 by mutableStateOf(k?.h1 ?: true)
    fun read(): JSONObject? {
        val a = amt.filter { it.isDigit() }.toIntOrNull() ?: 0
        if (n.isBlank()) { Store.toast(tx("Isi nama kas")); return null }
        if (a <= 0) { Store.toast(tx("Isi nominal")); return null }
        return JSONObject().put("n", n.trim()).put("amt", a).put("f", f).put("dow", dow.toInt()).put("dom", dom.toInt()).put("jam", jam.ifEmpty { "06:30" })
            .put("bonus", bonus.filter { it.isDigit() }.toIntOrNull() ?: 0).put("h1", h1)
    }
}

@Composable
fun KasFormUi(s: KasForm) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FormRow(640, listOf(
            2f to { m -> Field(tx("Nama"), s.n, { s.n = it }, m, placeholder = tx("Uang kas kelas")) },
            1f to { m -> Field(tx("Nominal (Rp)"), s.amt, { s.amt = it }, m, number = true) }))
        FormRow(640, buildList {
            add(col(1f) { m: Modifier -> SelectField(tx("Jadwal bayar"), listOf("w" to tx("Mingguan"), "s" to tx("Harian (hari sekolah)"), "m" to tx("Bulanan")), s.f, { s.f = it }, m) })
            if (s.f == "w") add(col(1f) { m: Modifier -> SelectField(tx("Hari bayar"), HARI.mapIndexed { i, h -> "$i" to h }, s.dow, { s.dow = it }, m) })
            if (s.f == "m") add(col(1f) { m: Modifier -> SelectField(tx("Tanggal bayar"), (1..31).map { "$it" to "$it" }, s.dom, { s.dom = it }, m) })
            add(col(1f) { m: Modifier -> TimeField(tx("Jam pengingat"), s.jam, { s.jam = it }, m) })
        })
        FormRow(640, listOf(
            1f to { m -> Field(tx("Bonus poin bayar tepat waktu"), s.bonus, { s.bonus = it }, m, number = true) },
            1f to { m -> SwitchRow(tx("Ingatkan juga malam sebelumnya"), s.h1, { s.h1 = it }, m) }))
    }
}

@Composable
fun KasPage() {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val nw = live()
    val mStart = ymdMs(today().take(8) + "01")
    val paidMonth = kasPays().filter { isoMs(it.t) >= mStart }.sumOf { it.amt }
    val owed = kasList().sumOf { kasUnpaid(it).size * it.amt }
    BoxWithConstraints {
        Grid(if (maxWidth >= 700.dp) 3 else 1, 14.dp, content = listOf<@Composable (Modifier) -> Unit>(
            { m -> Stat("check", "mint", rp(paidMonth), tx("Dibayar bulan ini"), m) },
            { m -> Stat("wallet", if (owed > 0) "danger" else "brand", rp(owed), tx("Tunggakan"), m, if (owed > 0) p.danger else null) },
            { m -> Stat("flame", "warn", "${kasPays().count { it.ontime }}×", tx("Bayar tepat waktu"), m) }))
    }
    Spacer(Modifier.height(16.dp))
    val form = remember { mutableStateOf(KasForm(null)) }
    Card {
        H2(tx("Tambah pengingat kas"))
        Sub(T("remind+ mengingatkan di hari bayar, dan bisa juga malam sebelumnya jam {0}.", hhmm(RS.s("exam", "19:00"))))
        KasFormUi(form.value)
        Btn(tx("Tambah"), {
            form.value.read()?.let { d ->
                d.put("id", uid()).put("paid", org.json.JSONArray()).put("start", today()).put("c", now())
                S.arr("kas").put(d); Store.persist(); Store.toast(T("Pengingat kas ditambah · {0}", kasSched(Kas(d)))); form.value = KasForm(null)
            }
        }, Modifier.padding(top = 14.dp), kind = "grad", icon = "plus")
    }
    val ks = kasList()
    SecTitle(tx("Daftar kas"), ks.size)
    if (ks.isEmpty()) Card { Empty("wallet", tx("Belum ada pengingat kas"), tx("Tambahkan uang kas kelas atau iuran rutin lainnya.")) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ks.forEach { k ->
            val un = kasUnpaid(k); val td = today(); val nx = kasNext(k)
            val dueToday = un.contains(td); val late = un.filter { it != td }
            val nextDate = if (dueToday) td else nx
            val rAt = nextDate?.let { kasAt(k, it) } ?: 0L
            val hist = kasPays().filter { it.kasId == k.id }.take(4)
            Item({ Lead("wallet", if (late.isNotEmpty()) "danger" else if (dueToday) "warn" else "mint") }, actions = {
                if (un.size > 1) Btn(T("Bayar semua {0}", rp(un.size * k.amt)), { payKas(k.id, true) }, kind = "mint", icon = "check", small = true)
                if (un.isNotEmpty()) Btn(tx(if (un.size > 1) "Bayar 1" else "Sudah bayar"), { payKas(k.id, false) }, kind = if (un.size > 1) "ghost" else "mint", icon = "check", small = true)
                else Btn(tx("Bayar duluan"), { payKas(k.id, false) }, kind = "ghost", small = true)
                if (rAt > 0 && Native.canAlarm(rAt)) Btn(tx("Alarm"), { Native.alarm(ctx, rAt, T("Bayar {0}", k.n)) }, kind = "alarm", icon = "alarm", small = true)
                val cd = nextDate ?: nx ?: td
                Btn(tx("Kalender"), { Native.calendar(ctx, "💰 " + T("Bayar {0}", k.n) + " " + rp(k.amt), kasAt(k, cd), kasAt(k, cd) + 900_000, k.n + " " + rp(k.amt) + " — " + kasSched(k), kasRule(k)) }, kind = "ghost", icon = "cal", small = true)
                IconBtn("pencil", { openKasEdit(k.id) })
                IconBtn("trash", { scope.launch { if (ask("Hapus pengingat kas?", "Riwayat pembayarannya tetap tersimpan di Riwayat.", "Hapus", "danger")) { S.arr("kas").removeWhere { it.s("id") == k.id }; Store.persist() } } }, danger = true)
            }) {
                Txt(k.n + " · " + rp(k.amt), 16, FontWeight.Bold)
                Faint(kasSched(k) + " · " + T("pengingat {0}", hhmm(k.jam)) + if (k.bonus > 0) " · " + T("bonus +{0} poin tepat waktu", k.bonus) else "", 13, Modifier.padding(top = 2.dp))
                Meta {
                    if (late.isNotEmpty()) Chip(T("Nunggak {0}× · {1}", late.size, rp(late.size * k.amt)), "danger", "warn")
                    else if (dueToday) Chip(tx("Bayar hari ini"), "warn", "clock") else Chip(tx("Lunas"), "mint", "check")
                    if (!dueToday && late.isEmpty() && nx != null) Faint(T("Berikutnya {0}", fdS(nx)), 12)
                }
                if (hist.isNotEmpty()) Faint(tx("Terakhir bayar:") + " " + hist.joinToString(", ") { fdShort(it.date) }, 12, Modifier.padding(top = 6.dp))
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") nw
}

fun openKasEdit(id: String) {
    val k = kasList().find { it.id == id } ?: return
    Pop.open { close ->
        val f = remember { KasForm(k) }
        Modal(tx("Ubah pengingat kas"), close, wide = true, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Simpan"), { f.read()?.let { d -> d.keys().forEach { key -> k.o.put(key, d.opt(key)) }; k.c = now(); Store.persist(); close(); Store.toast(tx("Pengingat kas diperbarui")) } }, kind = "grad")
        }) { KasFormUi(f) }
    }
}
