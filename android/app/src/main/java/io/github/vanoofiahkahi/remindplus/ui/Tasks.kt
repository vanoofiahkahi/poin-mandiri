@file:OptIn(ExperimentalLayoutApi::class)

package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.launch

fun col(w: Float, c: @Composable (Modifier) -> Unit): Pair<Float, @Composable (Modifier) -> Unit> = w to c

/** Formulir yang menyusun kolom berdampingan di layar lebar dan bertumpuk di ponsel. */
@Composable
fun FormRow(wideAt: Int = 640, content: List<Pair<Float, @Composable (Modifier) -> Unit>>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= wideAt.dp) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            content.forEach { (w, c) -> if (w > 0) c(Modifier.weight(w)) else c(Modifier) }
        } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content.forEach { (_, c) -> c(Modifier.fillMaxWidth()) } }
    }
}

@Composable
fun TasksPage() {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val nw = live()
    var tf by rememberSaveable { mutableStateOf("aktif") }
    var n by rememberSaveable { mutableStateOf("") }
    var di by rememberSaveable { mutableStateOf("0") }
    var dl by rememberSaveable { mutableStateOf("") }
    val diffs = diffs()
    val add = {
        if (n.isNotBlank()) {
            addTask(n.trim(), diffs[di.toIntOrNull()?.coerceIn(0, diffs.size - 1) ?: 0], dl)
            Store.toast(if (dl.isNotEmpty()) T("Tugas ditambah · pengingat {0} jam sebelum deadline", RS.i("taskH", 24)) else tx("Tugas ditambah"))
            n = ""; dl = ""; tf = "aktif"
        }
    }
    Card {
        H2(tx("Tambah tugas")); Sub(tx("Tentukan sendiri tingkat kesulitannya. Makin sulit, makin banyak poin."))
        FormRow(760, listOf(
            2f to { m -> Field(tx("Nama tugas"), n, { n = it }, m, placeholder = tx("Contoh: Laporan praktikum biologi"), onDone = add) },
            1f to { m -> SelectField(tx("Kesulitan"), diffs.mapIndexed { i, d -> "$i" to T("{0} · {1} poin", tx(d.s("n")), d.i("p")) }, di, { di = it }, m) },
            1.2f to { m -> DateTimeField(tx("Deadline (opsional)"), dl, { dl = it }, m) },
            0f to { m -> Btn(tx("Tambah"), add, m, kind = "grad", icon = "plus") }))
        if (RS.i("latePct") > 0) Faint(T("Tugas yang selesai lewat deadline hanya mendapat {0}% poin.", 100 - RS.i("latePct")), 13, Modifier.padding(top = 12.dp))
    }
    val open = tasks().filter { !it.done }.sortedBy { dlMs(it) ?: Long.MAX_VALUE }
    val done = tasks().filter { it.done }.take(30)
    Seg(listOf("aktif" to T("Aktif · {0}", open.size), "selesai" to tx("Selesai")), tf, { tf = it }, Modifier.padding(top = 22.dp, bottom = 12.dp))
    val list = if (tf == "aktif") open else done
    if (list.isEmpty()) Card { if (tf == "aktif") Empty("checks", tx("Belum ada tugas aktif"), tx("Tambahkan tugas di atas, lalu centang saat selesai.")) else Empty("trophy", tx("Belum ada yang selesai"), tx("Tugas yang dicentang akan muncul di sini.")) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        list.forEach { t ->
            androidx.compose.runtime.key(t.id) {
                var editDl by remember { mutableStateOf(false) }
                val d = dlMs(t); val late = d != null && d < nw
                val pts = taskPoints(t)
                val rAt = if (d != null) maxOf(nw + 60000, d - RS.i("taskH", 24) * 3_600_000L) else 0L
                Item({ Check(t.done, { completeTask(t.id) }, enabled = !t.done) }, done = t.done,
                    trailing = { Txt("+$pts", 16, FontWeight.ExtraBold, p.mint) },
                    actions = {
                        if (!t.done && d != null && !late) {
                            if (Native.canAlarm(rAt)) Btn(tx("Alarm"), { Native.alarm(ctx, rAt, T("Deadline: {0}", t.n)) }, kind = "alarm", icon = "alarm", small = true)
                            Btn(tx("Kalender"), { Native.calendar(ctx, "⏰ " + T("Deadline: {0}", t.n), rAt, rAt + 1_800_000, T("Tugas \"{0}\" jatuh tempo {1}.", t.n, fdt(d))) }, kind = "ghost", icon = "cal", small = true)
                        }
                        if (!t.done) Btn(tx(if (d != null) "Ubah" else "Deadline"), { editDl = true }, kind = "ghost", icon = "cal", small = true)
                        IconBtn("trash", {
                            scope.launch {
                                if (ask("Hapus tugas?", "Tugas ini akan dihapus. Poin yang sudah didapat tidak berubah.", "Hapus", "danger")) {
                                    S.arr("tasks").removeWhere { it.s("id") == t.id }; Store.persist()
                                }
                            }
                        }, danger = true)
                    }) {
                    Txt(t.n, 16, FontWeight.Bold)
                    Meta {
                        Chip(tx(t.d), "brand")
                        if (t.done) { if (t.late) Chip(tx("Terlambat"), "danger") else Chip(tx("Selesai"), "mint") }
                        else if (d != null) { DueChip(d); Faint(fdt(d), 12) } else Faint(tx("Tanpa deadline"), 12)
                    }
                }
                if (editDl) DlEditor(t) { editDl = false }
            }
        }
    }
}

@Composable
private fun DlEditor(t: Task, close: () -> Unit) {
    var v by remember { mutableStateOf(t.dl) }
    Modal(tx("Deadline"), close, actions = {
        if (t.dl.isNotEmpty()) Btn(tx("Hapus deadline"), { t.dl = ""; Store.persist(); close(); Store.toast(tx("Deadline dihapus")) }, kind = "ghost")
        Btn(tx("Simpan"), { t.dl = v; t.c = now(); Store.persist(); close(); Store.toast(tx("Deadline disimpan")) }, kind = "grad")
    }) {
        Txt(t.n, 15, FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        DateTimeField(null, v, { v = it }, placeholder = "Pilih tanggal & jam")
    }
}
