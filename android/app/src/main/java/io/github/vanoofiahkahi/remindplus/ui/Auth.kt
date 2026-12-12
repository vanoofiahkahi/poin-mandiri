package io.github.vanoofiahkahi.remindplus.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.I18n
import io.github.vanoofiahkahi.remindplus.Native
import io.github.vanoofiahkahi.remindplus.Store
import io.github.vanoofiahkahi.remindplus.Supa
import io.github.vanoofiahkahi.remindplus.T
import io.github.vanoofiahkahi.remindplus.b
import io.github.vanoofiahkahi.remindplus.trErr
import io.github.vanoofiahkahi.remindplus.tx
import kotlinx.coroutines.launch

/** Layar masuk / daftar / lupa password / cek email — sama dengan versi web. */
@Composable
fun AuthScreen() {
    val p = P
    var mode by remember { mutableStateOf("login") }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 860.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) AuthArt(Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
                Row(Modifier.align(Alignment.TopEnd).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(p.surface2).border(1.dp, p.line, RoundedCornerShape(11.dp))
                        .clickable { I18n.set(Store.app, if (I18n.lang == "en") "id" else "en"); Store.rev.intValue++ }, contentAlignment = Alignment.Center) {
                        Txt(if (I18n.lang == "en") "ID" else "EN", 13, FontWeight.ExtraBold, p.text2)
                    }
                    IconBtn(if (p.dark) "sun" else "moon", { Look.setTheme(if (p.dark) "light" else "dark") }, small = false)
                }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 70.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    if (!wide) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 22.dp)) {
                            Logo(44.dp); Spacer(Modifier.width(10.dp)); Txt("remind", 26, FontWeight.ExtraBold); Txt("+", 26, FontWeight.ExtraBold, p.brand)
                        }
                    }
                    Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(26.dp)).padding(26.dp)) {
                        AnimatedContent(mode, transitionSpec = { (fadeIn() + slideInHorizontally { it / 10 }) togetherWith fadeOut() }, label = "auth") { m -> AuthCard(m) { mode = it } }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthArt(modifier: Modifier) {
    val p = P
    Box(modifier.background(p.grad)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = .10f), size.minDimension * .55f, Offset(size.width * .9f, size.height * .1f))
            drawCircle(Color.White.copy(alpha = .07f), size.minDimension * .4f, Offset(size.width * .05f, size.height * .95f))
            drawRoundRect(Color.White.copy(alpha = .06f), Offset(size.width * .55f, size.height * .55f), Size(size.width * .5f, size.width * .5f), androidx.compose.ui.geometry.CornerRadius(80f))
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(48.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .2f)), contentAlignment = Alignment.Center) { Txt("r+", 18, FontWeight.ExtraBold, Color.White) }
                Spacer(Modifier.width(10.dp)); Txt("remind+", 24, FontWeight.ExtraBold, Color.White)
            }
            Column {
                Txt(tx("Ingat.") + "\n" + tx("Kerjakan.") + "\n" + tx("Dapat poin."), 52, FontWeight.ExtraBold, Color.White, lh = 58)
                Txt(tx("Pengingat ujian dan deadline yang benar-benar berbunyi, plus poin untuk setiap usaha belajar."), 17, c = Color.White.copy(alpha = .86f), modifier = Modifier.padding(top = 16.dp).widthIn(max = 460.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("alarm" to "Alarm belajar malam sebelum ujian", "checks" to "Deadline tugas dengan tingkat kesulitan", "trophy" to "Poin dan level untuk setiap usaha", "cloud" to "Tersinkron di semua perangkatmu").forEach { (ic, t) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Ic(ic, 18.dp, Color.White) }
                        Spacer(Modifier.width(12.dp)); Txt(tx(t), 15, FontWeight.SemiBold, Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun Msg(err: String?, info: String?) {
    val p = P
    val t = err ?: info ?: return
    Box(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(12.dp)).background(if (err != null) p.dangerSoft else p.mintSoft).padding(12.dp)) {
        Txt(t, 14, FontWeight.SemiBold, if (err != null) p.danger else p.mint)
    }
}

@Composable
private fun AuthCard(mode: String, setMode: (String) -> Unit) {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf(Store.prefs.getString("lastEmail", "") ?: "") }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var err by remember { mutableStateOf(Store.authMsg.value?.takeIf { it.second }?.first) }
    var info by remember { mutableStateOf(Store.authMsg.value?.takeIf { !it.second }?.first) }
    var busy by remember { mutableStateOf(false) }
    var google by remember { mutableStateOf(Store.prefs.getString("providers", "")?.contains("\"google\":true") == true) }
    LaunchedEffect(Unit) { Store.authMsg.value = null; google = Supa.providers().b("google") }
    val fail = { m: String -> err = tx(m); info = null; busy = false }
    val go = { m: String -> err = null; info = null; Store.prefs.edit().putString("lastEmail", email.trim()).apply(); setMode(m) }

    fun submit() {
        if (busy) return
        val em = email.trim()
        Store.prefs.edit().putString("lastEmail", em).apply()
        when (mode) {
            "login" -> { if (em.isEmpty() || pw.isEmpty()) return fail("Isi email dan password.") }
            "signup" -> {
                if (name.isBlank()) return fail("Isi nama panggilan."); if (em.isEmpty()) return fail("Isi email.")
                if (pw.length < 6) return fail("Password minimal 6 karakter."); if (pw != pw2) return fail("Kedua password tidak sama.")
            }
            "forgot" -> if (em.isEmpty()) return fail("Isi email Anda.")
        }
        busy = true
        scope.launch {
            try {
                when (mode) {
                    "login" -> { Supa.signIn(em, pw); Store.enter(Store.userFromSession()) }
                    "signup" -> {
                        if (Supa.signUp(em, pw, name.trim())) { Store.enter(Store.userFromSession()); Store.toast(T("Akun dibuat. Selamat datang, {0}!", name.trim())) }
                        else { busy = false; setMode("confirm") }
                    }
                    "forgot" -> { Supa.recover(em); busy = false; err = null; info = tx("Jika email terdaftar, tautan reset sudah dikirim. Buka email Anda di perangkat ini.") }
                }
            } catch (e: Exception) { err = trErr(e); info = null; busy = false }
        }
    }

    Column {
        when (mode) {
            "confirm" -> {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(p.grad), contentAlignment = Alignment.Center) { Ic("mail", 28.dp, Color.White) }
                Spacer(Modifier.height(18.dp))
                Txt(tx("Cek email Anda"), 26, FontWeight.ExtraBold)
                Muted(T("Kami mengirim tautan konfirmasi ke {0}. Buka email itu di perangkat ini dan ketuk tautannya untuk mengaktifkan akun. Periksa juga folder Spam.", email.trim()), 15, Modifier.padding(top = 6.dp, bottom = 20.dp))
                Btn(tx("Sudah konfirmasi? Masuk"), { go("login") }, Modifier.fillMaxWidth(), kind = "ghost")
                return@Column
            }
            "login" -> { Txt(tx("Masuk"), 28, FontWeight.ExtraBold); Muted(tx("Selamat datang kembali di remind+."), 15, Modifier.padding(top = 4.dp, bottom = 20.dp)) }
            "signup" -> { Txt(tx("Buat akun"), 28, FontWeight.ExtraBold); Muted(tx("Satu akun untuk semua perangkatmu."), 15, Modifier.padding(top = 4.dp, bottom = 20.dp)) }
            "forgot" -> { Txt(tx("Lupa password"), 28, FontWeight.ExtraBold); Muted(tx("Kami kirim tautan untuk membuat password baru ke email Anda."), 15, Modifier.padding(top = 4.dp, bottom = 20.dp)) }
        }
        Msg(err, info)
        val gap = Modifier.padding(bottom = 14.dp)
        if (mode == "signup") Field(tx("Nama panggilan"), name, { name = it }, gap, placeholder = tx("Contoh: Vano"))
        Field(tx("Email"), email, { email = it }, gap, placeholder = "nama@email.com", email = true)
        if (mode != "forgot") Field(tx("Password"), pw, { pw = it }, gap, placeholder = tx(if (mode == "login") "Password Anda" else "Minimal 6 karakter"), password = true, onDone = if (mode == "login") ({ submit() }) else null)
        if (mode == "signup") Field(tx("Ulangi password"), pw2, { pw2 = it }, gap, placeholder = tx("Ketik ulang password"), password = true, onDone = { submit() })
        if (mode == "login") Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.End) {
            Txt(tx("Lupa password?"), 14, FontWeight.SemiBold, p.brand, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { go("forgot") }.padding(4.dp))
        }
        Btn(if (busy) tx("Memproses…") else tx(when (mode) { "login" -> "Masuk"; "signup" -> "Daftar"; else -> "Kirim tautan reset" }), { submit() }, Modifier.fillMaxWidth(), kind = "grad", enabled = !busy)
        if (google && mode != "forgot") {
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(p.line)); Faint(tx("atau"), 13, Modifier.padding(horizontal = 12.dp)); Box(Modifier.weight(1f).height(1.dp).background(p.line))
            }
            Btn(tx("Lanjut dengan Google"), { Native.open(ctx, Supa.oauthUrl("google")) }, Modifier.fillMaxWidth(), kind = "ghost")
        }
        Spacer(Modifier.height(18.dp))
        when (mode) {
            "login" -> LinkRow(tx("Belum punya akun?"), tx("Daftar gratis")) { go("signup") }
            "signup" -> LinkRow(tx("Sudah punya akun?"), tx("Masuk")) { go("login") }
            else -> LinkRow("", tx("← Kembali ke Masuk")) { go("login") }
        }
        if (mode != "forgot") {
            Spacer(Modifier.height(8.dp))
            LinkRow("", tx("Pakai tanpa akun"), tx("· data hanya di perangkat ini")) { Store.startLocal() }
        }
    }
}

@Composable
private fun LinkRow(pre: String, link: String, post: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (pre.isNotEmpty()) { Muted(pre, 14); Spacer(Modifier.width(4.dp)) }
        Txt(link, 14, FontWeight.Bold, P.brand, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(4.dp))
        if (post.isNotEmpty()) Faint(post, 13)
    }
}
