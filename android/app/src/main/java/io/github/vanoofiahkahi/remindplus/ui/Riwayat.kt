package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*

@Composable
fun RiwayatPage() {
    val p = P
    live()
    var rf by rememberSaveable { mutableStateOf("semua") }
    val all = logs()
    val td = sod(now())
    val tdl = all.filter { sod(isoMs(it.t)) == td }
    val inT = tdl.filter { it.p > 0 }.sumOf { it.p }; val outT = -tdl.filter { it.p < 0 }.sumOf { it.p }
    BoxWithConstraints {
        Grid(if (maxWidth >= 700.dp) 3 else 1, 14.dp, content = listOf<@Composable (Modifier) -> Unit>(
            { m -> Stat("up", "mint", "+" + fmt(inT), tx("Didapat hari ini"), m, p.mint) },
            { m -> Stat("down", "danger", "−" + fmt(outT), tx("Dipakai hari ini"), m, p.danger) },
            { m -> Stat("trophy", "brand", fmt(earned), tx("Total sepanjang waktu"), m) }))
    }
    Btn(tx("Ringkasan mingguan"), { openWeek(weekKey(today())) }, Modifier.padding(top = 16.dp), kind = "soft", icon = "history", small = true)
    val tabs = buildList {
        add("semua" to "Semua"); add("tugas" to "Tugas")
        if (all.any { it.kind == "belajar" }) add("belajar" to "Belajar")
        add("ujian" to "Ujian"); add("kas" to "Kas"); add("ingat" to "Pengingat")
        if (all.any { it.kind == "reward" }) add("reward" to "Reward")
        add("koreksi" to "Koreksi")
    }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 22.dp, bottom = 12.dp)) { Seg(tabs.map { it.first to tx(it.second) }, rf, { rf = it }) }
    val L = all.filter { rf == "semua" || it.kind == rf }
    if (L.isEmpty()) Card { Empty("history", tx("Belum ada catatan"), tx("Riwayat poin akan muncul di sini.")) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { L.take(250).forEach { LogRow(it) } }
}
