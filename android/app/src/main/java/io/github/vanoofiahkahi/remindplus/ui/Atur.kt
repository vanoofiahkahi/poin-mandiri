@file:OptIn(ExperimentalLayoutApi::class)

package io.github.vanoofiahkahi.remindplus.ui

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vanoofiahkahi.remindplus.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Sec(val k: String, val n: String, val ic: String, val tone: String)
val ASECS = listOf(Sec("akun", "Profil & akun", "user", "brand"), Sec("tampilan", "Tampilan", "sun", "warn"), Sec("ingat", "Pengingat & alarm", "bell", "danger"),
    Sec("libur", "Mode libur", "palm", "mint"), Sec("poin", "Poin & level", "trophy", "mint"), Sec("ach", "Pencapaian", "spark", "warn"),
    Sec("widget", "Widget & cuaca", "cloud", "brand"), Sec("data", "Data & cadangan", "server", "brand"), Sec("tentang", "Tentang", "info", "mint"))

fun wxLine(): String {
    val l = Native.wxLoc(); val w = Native.wx()
    if (l.optString("mode", "auto") == "off") return tx("Cuaca dimatikan")
    if (!l.has("lat") || l.isNull("lat")) return tx("Lokasi belum diatur")
    val fresh = w.has("t") && now() - w.optLong("at") < 3 * 3_600_000L && kotlin.math.abs(w.optDouble("lat", 999.0) - l.optDouble("lat")) < .02
    return "📍 " + l.optString("name").ifEmpty { tx("Lokasi saat ini") } + if (fresh) " · " + Native.wxIcon(w.optInt("code"), w.optInt("day", 1) != 0) + " " + Math.round(w.optDouble("t")) + "° " + (WX_L()[Native.wxKey(w.optInt("code"))] ?: "") else ""
}

@Composable
fun AturPage() {
    val sec = Nav.aturSec.value
    AnimatedContent(sec, transitionSpec = { val d = if (targetState != null) 1 else -1; (fadeIn() + slideInHorizontally { d * it / 10 }) togetherWith fadeOut() }, label = "atur") { s ->
        if (s == null) AturMenu() else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { Nav.aturSec.value = null }.padding(vertical = 6.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic("chevl", 18.dp, P.brand); Spacer(Modifier.width(4.dp)); Txt(tx("Pengaturan"), 15, FontWeight.Bold, P.brand)
                Spacer(Modifier.width(10.dp)); Faint("· " + tx(ASECS.find { it.k == s }?.n ?: ""), 14)
            }
            when (s) {
                "akun" -> AkunSec(); "tampilan" -> TampilanSec(); "ingat" -> IngatSec(); "libur" -> LiburSec(); "poin" -> PoinSec()
                "ach" -> AchSec(); "widget" -> WidgetSec(); "data" -> DataSec(); "tentang" -> TentangSec()
            }
        }
    }
}

@Composable
private fun AturMenu() {
    val p = P
    live()
    val u = Store.U
    val td = today()
    val sum = mapOf(
        "tampilan" to tx(mapOf("light" to "Terang", "dark" to "Gelap").getOrElse(Look.theme.value) { "Otomatis" }) + " · " + if (I18n.lang == "en") "English" else "Bahasa Indonesia",
        "ingat" to T("Belajar jam {0} · tugas {1} jam sebelum", hhmm(RS.s("exam", "19:00")), RS.i("taskH", 24)),
        "libur" to (vacNow()?.let { T("Aktif sampai {0}", fdShort(it.to)) } ?: vacs().count { it.from > td }.let { if (it > 0) T("{0} libur terjadwal", it) else tx("Tidak aktif") }),
        "poin" to T("{0} tingkat kesulitan · {1} level", diffs().size, levels().size),
        "ach" to T("{0} dari {1} terbuka", achCount(), ACH.size),
        "widget" to wxLine(),
        "data" to tx(if (u.local) "Hanya di perangkat ini" else "Tersimpan di akun"),
        "tentang" to T("Versi {0}", BuildConfig.VERSION_NAME))
    Column {
    Card(onClick = { Nav.aturSec.value = "akun" }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(60.dp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Txt(displayName(), 18, FontWeight.ExtraBold, max = 1); Muted(if (u.local) tx("Mode tanpa akun") else u.email, 13, max = 1); Spacer(Modifier.height(4.dp)); SyncLine() }
            Ic("chevr", 20.dp, p.text3)
        }
    }
    Spacer(Modifier.height(16.dp))
    Card(pad = 8.dp) {
        ASECS.filter { it.k != "akun" }.forEach { s ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { Nav.aturSec.value = s.k }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Lead(s.ic, s.tone, 40.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Txt(tx(s.n), 15, FontWeight.Bold); Faint(sum[s.k] ?: "", 13, max = 1) }
                Ic("chevr", 18.dp, p.text3)
            }
        }
    }
    }
}

/* ---------- Profil & akun ---------- */
@Composable
private fun AkunSec() {
    val scope = rememberCoroutineScope()
    live()
    val u = Store.U
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box { Avatar(76.dp) { openAvatar() }; Box(Modifier.align(Alignment.BottomEnd).size(26.dp).clip(CircleShape).background(P.brand), contentAlignment = Alignment.Center) { Ic("pencil", 13.dp, Color.White) } }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Txt(displayName(), 20, FontWeight.ExtraBold)
                Muted(if (u.local) tx("Mode tanpa akun · data hanya di perangkat ini") else u.email, 13)
                Spacer(Modifier.height(6.dp)); SyncLine()
            }
        }
        FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (u.local) Btn(tx("Buat akun / Masuk"), { Store.prefs.edit().remove("localMode").apply(); Store.user.value = null }, kind = "grad", icon = "cloud", small = true)
            else Btn(tx("Sinkronkan"), { scope.launch { if (S.obj("meta").b("dirty")) Store.pushNow(); Store.pull(true) } }, kind = "ghost", icon = "refresh", small = true)
            Btn(tx(if (u.local) "Keluar mode lokal" else "Keluar"), { scope.launch { logout() } }, kind = "ghost", icon = "logout", small = true)
        }
    }
    var nm by remember { mutableStateOf(displayName()) }
    var pw by remember { mutableStateOf("") }
    Card {
        H2(tx("Profil")); Sub(tx(if (u.local) "Nama yang tampil di aplikasi." else "Nama dan password akun Anda."))
        FormRow(520, listOf(
            1f to { m -> Field(tx("Nama panggilan"), nm, { nm = it }, m) },
            0f to { m -> Btn(tx("Simpan"), {
                val n = nm.trim(); if (n.isNotEmpty()) {
                    if (u.local) { S.obj("profile").put("name", n); Store.persist(); Store.toast(tx("Nama disimpan")) }
                    else scope.launch { try { Supa.updateUser(JSONObject().put("data", JSONObject().put("name", n))); Store.user.value = u.copy(name = n); Store.toast(tx("Nama disimpan")) } catch (e: Exception) { Store.toast(trErr(e)) } }
                }
            }, m, kind = "ghost") }))
        if (!u.local) {
            Spacer(Modifier.height(12.dp))
            FormRow(520, listOf(
                1f to { m -> Field(tx("Password baru"), pw, { pw = it }, m, placeholder = tx("Minimal 6 karakter"), password = true) },
                0f to { m -> Btn(tx("Ubah"), {
                    if (pw.length < 6) Store.toast(tx("Password minimal 6 karakter"))
                    else scope.launch { try { Supa.updateUser(JSONObject().put("password", pw)); pw = ""; Store.toast(tx("Password diubah")) } catch (e: Exception) { Store.toast(trErr(e)) } }
                }, m, kind = "ghost", icon = "lock") }))
        }
    }
    if (!u.local) Card {
        H2(tx("Hapus akun")); Sub(tx("Akun dan semua datanya dihapus dari server."))
        Btn(tx("Hapus akun"), { openDeleteAccount() }, kind = "danger", icon = "trash")
    }
}

suspend fun logout() {
    val u = Store.U
    if (u.local) {
        if (!ask("Keluar dari mode lokal?", "Data tetap tersimpan di perangkat ini dan bisa dipindahkan ke akun saat Anda masuk.", "Keluar")) return
        Store.prefs.edit().remove("localMode").apply(); Store.user.value = null; return
    }
    if (S.obj("meta").b("dirty")) Store.pushNow()
    if (S.obj("meta").b("dirty") && !ask("Ada perubahan belum tersinkron", "Perubahan terakhir belum terkirim karena offline. Jika keluar sekarang, perubahan itu tidak masuk ke akun.", "Tetap keluar", "danger")) return
    Store.loggingOut = true; Supa.signOut(); Store.loggingOut = false
    Store.deleteLocal(u.id); Store.authMsg.value = tx("Anda sudah keluar.") to false; Store.user.value = null; Nav.go("home")
}

private fun openDeleteAccount() {
    Pop.open { close ->
        val scope = rememberCoroutineScope()
        var cf by remember { mutableStateOf("") }
        Modal(tx("Hapus akun permanen?"), close, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Hapus akun"), {
                if (cf.trim().uppercase() == tx("HAPUS")) scope.launch {
                    try {
                        Supa.rpc("delete_my_account"); val id = Store.U.id
                        Store.loggingOut = true; Supa.signOut(); Store.loggingOut = false
                        Store.deleteLocal(id); close(); Store.authMsg.value = tx("Akun Anda sudah dihapus.") to false; Store.user.value = null
                    } catch (e: Exception) { Store.toast(trErr(e)) }
                }
            }, kind = "dangerSolid", enabled = cf.trim().uppercase() == tx("HAPUS"))
        }) {
            Txt(T("Akun {0} dan seluruh datanya akan dihapus dari server. Tindakan ini tidak bisa dibatalkan.", Store.U.email), 15, c = P.text2)
            Field(T("Ketik {0} untuk konfirmasi", tx("HAPUS")), cf, { cf = it }, Modifier.padding(top = 14.dp))
        }
    }
}

/* ---------- Foto profil (potong persegi 256 px, ikut tersinkron) ---------- */
val AV_EMO = listOf("🦊", "🐱", "🐼", "🐨", "🐯", "🦁", "🐸", "🐧", "🦉", "🐙", "🦄", "🐲", "🚀", "⚡", "🔥", "🌙", "⭐", "🎧", "🎮", "⚽", "🏀", "📚", "🎨", "😎")
val AV_HUE = listOf(258, 220, 190, 160, 130, 40, 15, 330)

private fun loadBitmap(ctx: android.content.Context, uri: Uri, max: Int = 1600): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    var s = 1; while (o.outWidth / s > max || o.outHeight / s > max) s *= 2
    val bm = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
    val rot = try { ctx.contentResolver.openInputStream(uri)?.use { androidx.exifinterface.media.ExifInterface(it).rotationDegrees } ?: 0 } catch (_: Throwable) { 0 }
    if (bm != null && rot != 0) Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, Matrix().apply { postRotate(rot.toFloat()) }, true) else bm
} catch (_: Exception) { null }

fun openAvatar() {
    Pop.open { close ->
        val p = P
        val ctx = LocalContext.current
        val av0 = S.obj("profile").optJSONObject("av")
        var cur by remember { mutableStateOf(av0?.let { JSONObject(it.toString()) }) }
        var hue by remember { mutableIntStateOf(if (av0?.s("t") == "emo") av0.i("c", AV_HUE[0]) else AV_HUE[0]) }
        var bmp by remember { mutableStateOf<Bitmap?>(null) }
        var z by remember { mutableFloatStateOf(1f) }
        var off by remember { mutableStateOf(Offset.Zero) }
        var boxPx by remember { mutableFloatStateOf(1f) }
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
            if (u != null) { val b = loadBitmap(ctx, u); if (b == null) Store.toast(tx("Foto tidak bisa dibuka")) else { bmp = b; z = 1f; off = Offset.Zero } }
        }
        fun clampOff(b: Bitmap, o: Offset, zz: Float): Offset {
            val base = maxOf(boxPx / b.width, boxPx / b.height) * zz
            val w = b.width * base; val h = b.height * base
            val mx = (w - boxPx) / 2; val my = (h - boxPx) / 2
            return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
        }
        fun cropOut(b: Bitmap): String {
            val out = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(out); c.drawColor(android.graphics.Color.WHITE)
            val base = maxOf(boxPx / b.width, boxPx / b.height) * z
            val k = 256f / boxPx
            val m = Matrix(); m.postScale(base * k, base * k)
            m.postTranslate((boxPx / 2 + off.x - b.width * base / 2) * k, (boxPx / 2 + off.y - b.height * base / 2) * k)
            c.drawBitmap(b, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            val bo = ByteArrayOutputStream(); out.compress(Bitmap.CompressFormat.JPEG, 86, bo)
            return "data:image/jpeg;base64," + Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP)
        }
        Modal(tx("Foto profil"), close, wide = true, actions = {
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Simpan"), {
                val v = bmp?.let { JSONObject().put("t", "img").put("d", cropOut(it)) } ?: cur
                val pr = S.obj("profile"); if (v == null) pr.remove("av") else pr.put("av", v)
                Store.persist(); close(); Store.toast(tx("Foto profil disimpan"))
            }, kind = "grad")
        }) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val b = bmp
                if (b != null) {
                    val img = remember(b) { b.asImageBitmap() }
                    val dens = LocalDensity.current
                    Box(Modifier.size(240.dp).clip(CircleShape).background(p.surface2).pointerInput(b) {
                        detectTransformGestures { _, pan, zoom, _ -> z = (z * zoom).coerceIn(1f, 4f); off = clampOff(b, off + pan, z) }
                    }) {
                        LaunchedEffect(Unit) { boxPx = with(dens) { 240.dp.toPx() } }
                        val base = maxOf(boxPx / b.width, boxPx / b.height) * z
                        Image(img, null, Modifier.fillMaxSize().graphicsLayer {
                            val w = b.width * base; val h = b.height * base
                            scaleX = w / boxPx; scaleY = h / boxPx; translationX = off.x; translationY = off.y
                        }, contentScale = ContentScale.FillBounds)
                    }
                    Slider(z, { z = it; off = clampOff(b, off, z) }, valueRange = 1f..4f, modifier = Modifier.padding(top = 10.dp).fillMaxWidth(.8f),
                        colors = SliderDefaults.colors(thumbColor = p.brand, activeTrackColor = p.brand))
                    Faint(tx("Geser foto untuk mengatur posisi"), 12)
                } else Avatar(120.dp, cur)
                Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn(tx("Pilih foto"), { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, kind = "grad", icon = "upload", small = true)
                    Btn(tx("Pakai inisial"), { cur = null; bmp = null }, kind = "ghost", small = true)
                }
            }
            Label(tx("Atau pilih emoji"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AV_EMO.forEach { e ->
                    val on = cur?.s("t") == "emo" && cur?.s("e") == e && bmp == null
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (on) p.brandSoft else p.surface2).border(1.5.dp, if (on) p.brand else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { cur = JSONObject().put("t", "emo").put("e", e).put("c", hue); bmp = null }, contentAlignment = Alignment.Center) { Text2(e, 22) }
                }
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AV_HUE.forEach { h ->
                    Box(Modifier.size(34.dp).clip(CircleShape).background(avBrush(h)).border(3.dp, if (h == hue) p.text else Color.Transparent, CircleShape).clickable {
                        hue = h; cur = JSONObject().put("t", "emo").put("e", if (cur?.s("t") == "emo") cur!!.s("e") else AV_EMO[0]).put("c", h); bmp = null
                    })
                }
            }
        }
    }
}

/* ---------- Tampilan ---------- */
@Composable
private fun TampilanSec() {
    val p = P
    Card {
        H2(tx("Tema")); Sub(tx("Pilih tema. Otomatis mengikuti pengaturan tablet."))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple("light", "Terang", "sun"), Triple("dark", "Gelap", "moon"), Triple("auto", "Otomatis", "monitor")).forEach { (k, n, ic) ->
                val on = Look.theme.value == k
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(p.surface2).border(2.dp, if (on) p.brand else p.line, RoundedCornerShape(16.dp)).clickable { Look.setTheme(k) }.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(10.dp)).background(when (k) {
                        "light" -> androidx.compose.ui.graphics.SolidColor(Color(0xFFF4F5FA)); "dark" -> androidx.compose.ui.graphics.SolidColor(Color(0xFF12141C))
                        else -> androidx.compose.ui.graphics.Brush.horizontalGradient(0.5f to Color(0xFFF4F5FA), 0.5f to Color(0xFF12141C)) }).border(1.dp, p.line, RoundedCornerShape(10.dp)))
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Ic(ic, 16.dp, if (on) p.brand else p.text2); Spacer(Modifier.width(5.dp)); Txt(tx(n), 13, FontWeight.Bold, if (on) p.brand else p.text2) }
                }
            }
        }
    }
    Card {
        H2(tx("Warna aksen")); Sub(tx("Warna tombol, sorotan, dan gradasi di seluruh aplikasi."))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ACCENT_N.forEach { (k, n) ->
                val a = ACCENTS[k]!!; val on = Look.accent.value == k
                Row(Modifier.clip(RoundedCornerShape(99.dp)).background(p.surface2).border(2.dp, if (on) a.a0 else p.line, RoundedCornerShape(99.dp)).clickable { Look.setAccent(k) }.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(a.a0, a.g2, a.g3))), contentAlignment = Alignment.Center) { if (on) Ic("check", 14.dp, Color.White) }
                    Spacer(Modifier.width(8.dp)); Txt(tx(n), 14, FontWeight.Bold)
                }
            }
        }
    }
    Card {
        H2("Bahasa / Language"); Spacer(Modifier.height(10.dp))
        Seg(listOf("id" to "Bahasa Indonesia", "en" to "English"), I18n.lang, { I18n.set(Store.app, it); Store.rev.intValue++; Native.refreshWidgets(); Store.nativeSync() })
    }
    Card {
        H2(tx("Efek")); Spacer(Modifier.height(8.dp))
        SwitchRow(tx("Animasi halus"), Look.motion.value, { Look.setMotion(it); Store.toast(tx(if (it) "Animasi aktif" else "Animasi dimatikan")) })
        SwitchRow(tx("Mode lancar (latar diam, kaca lebih ringan)"), Look.lite.value, { Look.setLite(it); Store.toast(tx(if (it) "Mode lancar aktif" else "Mode lancar dimatikan")) })
        Faint(tx("Matikan salah satunya jika tablet terasa lambat atau baterai cepat habis."), 13, Modifier.padding(top = 6.dp))
    }
}

/* ---------- Pengingat & alarm ---------- */
@Composable
private fun IngatSec() {
    val ctx = LocalContext.current
    live(); Perm.notifTick.intValue
    var th by remember { mutableStateOf("${RS.i("taskH", 24)}") }
    Card {
        H2(tx("Waktu pengingat")); Sub(tx("Atur kapan remind+ mengingatkan Anda."))
        TimeField(tx("Jam belajar (malam sebelum ujian)"), RS.s("exam", "19:00"), { RS.put("exam", it.ifEmpty { "19:00" }); Store.persist() }, Modifier.padding(bottom = 14.dp))
        Field(tx("Ingatkan tugas (jam sebelum deadline)"), th, { th = it; it.toIntOrNull()?.let { v -> RS.put("taskH", maxOf(1, v)); Store.persist() } }, number = true)
    }
    val st = Native.notifPermission()
    Card {
        H2(tx("Alarm & notifikasi")); Spacer(Modifier.height(8.dp))
        SwitchRow(tx("Alarm darurat layar penuh + sirene"), RS.b("siren"), { RS.put("siren", it); Store.persist() })
        FlowRow(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(tx("Tes alarm"), { if (st != "granted") Perm.notif() else Native.testAlarm(false) }, kind = "alarm", icon = "alarm", small = true)
            if (st == "default") Btn(tx("Izinkan notifikasi"), { Perm.notif { if (it) Store.toast(tx("Notifikasi aktif")) } }, kind = "soft", icon = "bell", small = true)
            if (st == "denied") Btn(tx("Buka pengaturan notifikasi"), { Native.appNotifSettings(ctx) }, kind = "soft", icon = "bell", small = true)
            Btn(tx("Tes notifikasi"), { if (st != "granted") Store.toast(tx("Izinkan notifikasi dulu")) else Native.testAlarm(true) }, kind = "ghost", icon = "bell", small = true)
        }
        Faint(T("Notifikasi: {0}", tx(when (st) { "granted" -> "Aktif"; "denied" -> "Diblokir. Izinkan dari pengaturan aplikasi."; else -> "Belum diizinkan" })), 13)
        Faint(tx("Agar alarm pasti berbunyi walau mode Jangan Ganggu aktif, ketuk Alarm pada ujian atau tugas. Tombolnya muncul saat pengingat tinggal kurang dari 24 jam."), 13, Modifier.padding(top = 6.dp))
    }
}

/* ---------- Mode libur ---------- */
@Composable
private fun LiburSec() {
    val p = P
    val scope = rememberCoroutineScope()
    live()
    val td = today(); val nowV = vacNow()
    val sorted = vacs().sortedBy { it.from }
    val list = sorted.filter { it.to >= td }; val past = sorted.filter { it.to < td }.reversed().take(3)
    Card(bg = if (nowV != null) p.mintSoft else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(if (nowV != null) p.mint else p.mintSoft), contentAlignment = Alignment.Center) { Ic("palm", 26.dp, if (nowV != null) Color.White else p.mint) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Txt(nowV?.n ?: tx("Mode libur"), 18, FontWeight.ExtraBold)
                Muted(if (nowV != null) T("Aktif sampai {0}", fdS(nowV.to)) else tx("Hentikan pengingat sekolah saat libur tanpa memutus streak."), 13)
            }
        }
        Row(Modifier.padding(top = 12.dp)) {
            if (nowV != null) Btn(tx("Akhiri sekarang"), {
                scope.launch {
                    if (ask("Akhiri mode libur?", "Pengingat sekolah akan aktif lagi mulai hari ini.", "Akhiri")) {
                        val y = addDays(today(), -1)
                        if (nowV.from > y) S.arr("vac").removeWhere { it.s("id") == nowV.id } else nowV.to = y
                        Store.persist(); Store.toast(tx("Mode libur diakhiri. Selamat sekolah lagi!"))
                    }
                }
            }, kind = "ghost", small = true)
            else Btn(tx("Tambah libur"), { openVac(null) }, kind = "grad", icon = "plus", small = true)
        }
    }
    Card {
        CardHead(tx("Jadwal libur")) { if (nowV != null) Btn(tx("Tambah"), { openVac(null) }, kind = "soft", icon = "plus", small = true) }
        if (list.isEmpty()) Muted(tx("Belum ada libur. Tambahkan libur semester atau libur hari raya dari kalender sekolah."), 14)
        @Composable fun row(v: Vac, faded: Boolean) {
            val on = v.from <= td && v.to >= td; val dd = dayDiff(ymdMs(v.from))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { openVac(v) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Lead("palm", if (on) "mint" else "brand", 38.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Txt(v.n, 15, FontWeight.Bold, if (faded) p.text3 else p.text); Faint(fdShort(v.from) + " – " + fdShort(v.to), 13) }
                if (on) Chip(tx("Aktif"), "mint") else if (dd > 0) Faint(if (dd == 1) tx("Besok") else T("{0} hari lagi", dd), 12)
                Spacer(Modifier.width(6.dp)); Ic("chevr", 18.dp, p.text3)
            }
        }
        list.forEach { row(it, false) }
        if (past.isNotEmpty()) { SecTitle(tx("Sudah lewat")); past.forEach { row(it, true) } }
    }
    Card {
        H2(tx("Yang berubah saat libur")); Spacer(Modifier.height(10.dp))
        listOf(Triple("bell", "danger", "Pengingat pelajaran & pertanyaan PR berhenti"), Triple("wallet", "mint", "Uang kas tidak ditagih"), Triple("backpack", "brand", "Pengingat kategori Sekolah berhenti"),
            Triple("flame", "warn", "Streak tidak putus walau tidak belajar"), Triple("cap", "mint", "Ujian, tugas, acara, dan pengingat pribadi tetap jalan")).forEach { (ic, t, s) ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Lead(ic, t, 32.dp); Spacer(Modifier.width(12.dp)); Txt(tx(s), 14) }
        }
    }
}

fun openVac(v: Vac?) {
    Pop.open { close ->
        val td = today()
        var n by remember { mutableStateOf(v?.n ?: "") }
        var f by remember { mutableStateOf(v?.from ?: td) }
        var t by remember { mutableStateOf(v?.to ?: addDays(td, 13)) }
        val done = { msg: String ->
            val lim = addDays(today(), -200); S.arr("vac").removeWhere { it.s("to") < lim }
            Store.persist(); close(); Store.toast(tx(msg))
        }
        Modal(tx(if (v == null) "Tambah libur" else "Ubah libur"), close, actions = {
            if (v != null) Btn(tx("Hapus"), { S.arr("vac").removeWhere { it.s("id") == v.id }; done("Libur dihapus") }, kind = "danger")
            Spacer(Modifier.weight(1f))
            Btn(tx("Batal"), close, kind = "ghost")
            Btn(tx("Simpan"), {
                if (t < f) Store.toast(tx("Tanggal selesai harus setelah tanggal mulai"))
                else {
                    val nm = n.trim().ifEmpty { tx("Libur") }
                    if (v == null) S.arr("vac").put(JSONObject().put("id", uid()).put("n", nm).put("from", f).put("to", t)) else { v.n = nm; v.from = f; v.to = t }
                    done(if (vacOf(today()) != null) "🌴 Mode libur aktif" else "Libur disimpan")
                }
            }, kind = "grad")
        }) {
            Field(tx("Nama libur"), n, { n = it }, Modifier.padding(bottom = 14.dp), placeholder = tx("Contoh: Libur semester"))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateField(tx("Mulai"), f, { f = it }, Modifier.weight(1f)); DateField(tx("Sampai"), t, { t = it }, Modifier.weight(1f))
            }
            Faint(tx("Selama libur: pengingat pelajaran, pertanyaan PR, uang kas, dan pengingat sekolah berhenti. Streak tidak putus. Ujian dan tugas tetap diingatkan."), 13, Modifier.padding(top = 12.dp))
        }
    }
}

/* ---------- Poin & level ---------- */
@Composable
private fun PoinSec() {
    val scope = rememberCoroutineScope()
    live()
    var eb by remember { mutableStateOf("${RS.i("examBonus", 20)}") }
    var lp by remember { mutableStateOf("${RS.i("latePct")}") }
    Card {
        H2(tx("Aturan poin")); Sub(tx("Berapa nilai usaha Anda."))
        FormRow(520, listOf(
            1f to { m -> Field(tx("Bonus belajar sebelum ujian"), eb, { eb = it; it.toIntOrNull()?.let { v -> RS.put("examBonus", maxOf(0, v)); Store.persist() } }, m, number = true) },
            1f to { m -> Field(tx("Potongan poin jika telat (%)"), lp, { lp = it; it.toIntOrNull()?.let { v -> RS.put("latePct", v.coerceIn(0, 100)); Store.persist() } }, m, number = true) }))
    }
    Card {
        CardHead(tx("Tingkat kesulitan")) { Btn(tx("Tambah"), { S.arr("diff").put(JSONObject().put("n", tx("Baru")).put("p", 30)); Store.persist() }, kind = "soft", icon = "plus", small = true) }
        diffs().forEachIndexed { i, d ->
            androidx.compose.runtime.key(i, S.arr("diff").length()) {
                var n by remember { mutableStateOf(d.s("n")) }; var pp by remember { mutableStateOf("${d.i("p")}") }
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Field(null, n, { n = it; d.put("n", it.trim().ifEmpty { tx("Tanpa nama") }); Store.persist() }, Modifier.weight(1f)); Spacer(Modifier.width(8.dp))
                    Field(null, pp, { pp = it; it.toIntOrNull()?.let { v -> d.put("p", maxOf(1, v)); Store.persist() } }, Modifier.width(90.dp), number = true); Spacer(Modifier.width(8.dp))
                    IconBtn("x", { if (S.arr("diff").length() <= 1) Store.toast(T("Minimal {0} item", 1)) else { S.arr("diff").remove(i); Store.persist() } }, danger = true)
                }
            }
        }
    }
    Card {
        CardHead(tx("Level")) { Btn(tx("Tambah"), { val mx = levels().maxOf { it.i("min") }; S.arr("levels").put(JSONObject().put("n", tx("Level baru")).put("min", mx + 5000)); Store.persist() }, kind = "soft", icon = "plus", small = true) }
        levels().forEachIndexed { i, l ->
            androidx.compose.runtime.key(i, S.arr("levels").length()) {
                var n by remember { mutableStateOf(l.s("n")) }; var mn by remember { mutableStateOf("${l.i("min")}") }
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Field(null, n, { n = it; l.put("n", it.trim().ifEmpty { "Level" }); Store.persist() }, Modifier.weight(1f)); Spacer(Modifier.width(8.dp))
                    if (i == 0) Box(Modifier.width(90.dp).height(48.dp).clip(RBtn).background(P.surface3), contentAlignment = Alignment.Center) { Faint("0", 15) }
                    else Field(null, mn, { mn = it; it.toIntOrNull()?.let { v -> l.put("min", maxOf(1, v)); Store.persist() } }, Modifier.width(90.dp), number = true)
                    Spacer(Modifier.width(8.dp))
                    if (i == 0) Spacer(Modifier.width(38.dp)) else IconBtn("x", { S.arr("levels").remove(i); Store.persist() }, danger = true)
                }
            }
        }
        Faint(tx("Angka = total poin yang dibutuhkan untuk mencapai level."), 13, Modifier.padding(top = 10.dp))
    }
    var kp by remember { mutableStateOf("") }; var ka by remember { mutableStateOf("") }
    Card {
        H2(tx("Koreksi poin")); Sub(tx("Bonus atau potongan manual."))
        FormRow(640, listOf(
            1f to { m -> Field(tx("Poin (+/−)"), kp, { kp = it }, m, placeholder = "50 / -30") },
            1.4f to { m -> Field(tx("Alasan"), ka, { ka = it }, m, placeholder = tx("Opsional")) },
            0f to { m -> Btn(tx("Terapkan"), {
                val v = kp.replace("−", "-").trim().toIntOrNull() ?: 0
                if (v != 0) scope.launch {
                    if (v < 0 && -v > balance && !ask("Saldo jadi minus", "Lanjutkan koreksi ini?", "Lanjutkan")) return@launch
                    addPoints(v, "Koreksi: " + ka.trim().ifEmpty { "manual" }, "koreksi"); kp = ""; ka = ""; Store.toast(tx("Saldo diperbarui"))
                }
            }, m, kind = "ghost") }))
    }
}

/* ---------- Pencapaian ---------- */
@Composable
private fun AchSec() {
    val p = P
    live()
    val st = achStats(); val got = S.optJSONObject("ach") ?: JSONObject(); val n = achCount()
    Card {
        H2(T("{0} dari {1} terbuka", n, ACH.size))
        Bar(n.toFloat() / ACH.size, Modifier.padding(top = 12.dp, bottom = 16.dp))
        BoxWithConstraints {
            Grid(if (maxWidth >= 700.dp) 4 else if (maxWidth >= 420.dp) 3 else 2, 10.dp, content = ACH.map { a -> @Composable { m: Modifier ->
                val on = got.has(a.id); val v = minOf(a.goal, a.f(st))
                Column(m.heightIn(min = 150.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.brandSoft else p.surface2).border(1.dp, if (on) p.brandLine else p.line, RoundedCornerShape(16.dp)).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text2(if (on) a.e else "🔒", 30)
                    Txt(tx(a.name), 14, FontWeight.Bold, if (on) p.text else p.text2, modifier = Modifier.padding(top = 6.dp), max = 2)
                    Faint(tx(a.desc), 12, max = 3)
                    Spacer(Modifier.weight(1f))
                    if (on) Faint(fdShort(ymdOf(isoMs(got.optString(a.id)))) + " " + ld(ymdOf(isoMs(got.optString(a.id)))).year, 11)
                    else if (a.goal > 1) { Bar(v.toFloat() / a.goal, Modifier.padding(top = 8.dp), 5.dp); Faint(fmt(v) + " / " + fmt(a.goal), 11) }
                }
            } })
        }
    }
}

/* ---------- Widget & cuaca ---------- */
private val WX_ERR = mapOf("perm" to "Izin lokasi ditolak. Izinkan lokasi untuk remind+ di Pengaturan tablet, atau pilih kota.", "off" to "Lokasi tablet sedang mati. Nyalakan lokasi, lalu coba lagi.",
    "none" to "Lokasi belum ditemukan. Coba lagi sebentar lagi.", "net" to "Lokasi tersimpan, tapi cuaca belum bisa diambil. Cek internet.", "bad" to "Gagal menyimpan lokasi")
data class GeoR(val name: String, val sub: String, val lat: Double, val lon: Double)

@Composable
private fun WidgetSec() {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    live()
    var tick by remember { mutableIntStateOf(0) }
    tick
    val l = Native.wxLoc()
    var mode by remember { mutableStateOf(l.optString("mode", "auto").let { if (it == "city" || it == "off") it else "auto" }) }
    var busy by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    var res by remember { mutableStateOf<List<GeoR>>(emptyList()) }
    var demo by remember { mutableStateOf(false) }
    val done = { err: String? -> busy = false; tick++; Store.toast(if (err != null) tx(WX_ERR[err] ?: "Gagal memperbarui cuaca") else tx("Widget diperbarui")) }
    val locate = {
        busy = true
        Perm.request(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) { Native.wxSetMode("auto"); Native.wxLocate(done) }
    }
    Card {
        H2(tx("Widget besar")); Sub(tx("Cuaca, pelajaran sekarang, dan sisa jadwal hari ini. Bisa dipasang di layar utama, dan di layar kunci kalau tabletmu mendukung."))
        Seg(listOf("0" to tx("Saat ini"), "1" to tx("Contoh saat pelajaran")), if (demo) "1" else "0", { demo = it == "1" })
        Spacer(Modifier.height(12.dp))
        WidgetPreview(demo)
    }
    Card {
        H2(tx("Screensaver")); Sub(tx("Saat tablet diisi daya, remind+ bisa tampil di layar penuh: jam, cuaca, pelajaran sekarang dengan progres, sisa jadwal, agenda, hitung mundur, dan poin."))
        Row(verticalAlignment = Alignment.CenterVertically) { Lead("monitor", "brand", 32.dp); Spacer(Modifier.width(10.dp)); Muted(tx("Aktifkan: Pengaturan tablet → Tampilan → Screen saver → pilih remind+. Atur juga kapan mulai, misalnya saat mengisi daya."), 13) }
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(tx("Lihat screensaver"), { openDreamPreview() }, kind = "soft", icon = "play", small = true)
            Btn(tx("Buka pengaturan screen saver"), { Native.dreamSettings(ctx) }, kind = "ghost", icon = "monitor", small = true)
        }
    }
    Card {
        H2(tx("Lokasi cuaca"))
        Seg(listOf("auto" to tx("Otomatis"), "city" to tx("Pilih kota"), "off" to tx("Mati")), mode, {
            mode = it; res = emptyList()
            if (it == "off") { Native.wxSetMode("off"); tick++ } else if (it == "auto") locate()
        }, Modifier.padding(top = 10.dp), full = true)
        Muted(wxLine(), 14, Modifier.padding(top = 12.dp))
        when (mode) {
            "auto" -> {
                Faint(tx("Memakai lokasi tablet, diperbarui saat aplikasi dibuka. Lokasi tidak dikirim ke server remind+."), 13, Modifier.padding(top = 6.dp, bottom = 12.dp))
                Btn(tx(if (busy) "Mencari lokasi…" else "Perbarui lokasi"), { locate() }, kind = "soft", icon = "refresh", small = true, enabled = !busy)
            }
            "city" -> {
                val search = {
                    val v = q.trim()
                    if (v.length >= 2) scope.launch {
                        res = try {
                            withContext(Dispatchers.IO) {
                                val u = URL("https://geocoding-api.open-meteo.com/v1/search?count=6&format=json&language=" + (if (I18n.lang == "en") "en" else "id") + "&name=" + URLEncoder.encode(v, "UTF-8"))
                                val c = u.openConnection() as HttpURLConnection; c.connectTimeout = 10000; c.readTimeout = 10000
                                val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                                j.optJSONArray("results")?.objs()?.map { x -> GeoR(x.s("name"), listOf(x.s("admin1"), x.s("country")).filter { it.isNotEmpty() }.joinToString(", "), x.dbl("latitude"), x.dbl("longitude")) } ?: emptyList()
                            }
                        } catch (_: Exception) { Store.toast(tx("Tidak bisa mencari. Cek internet.")); emptyList() }
                        if (res.isEmpty()) Store.toast(tx("Kota tidak ditemukan"))
                    }
                }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Field(null, q, { q = it }, Modifier.weight(1f), placeholder = tx("Cari kota, mis. Bandung"), onDone = { search() }); Spacer(Modifier.width(8.dp))
                    Btn(tx("Cari"), { search() }, kind = "grad", small = true)
                }
                res.forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(p.surface2).clickable {
                        Native.wxSetPlace(r.lat, r.lon, r.name); res = emptyList(); Store.toast(T("Lokasi: {0}", r.name)); busy = true; Native.wxRefresh(done)
                    }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Txt(r.name, 15, FontWeight.Bold); Faint(r.sub, 12) }; Ic("chevr", 18.dp, p.text3)
                    }
                }
            }
            else -> Faint(tx("Widget hanya menampilkan tanggal dan jadwal."), 13, Modifier.padding(top = 6.dp))
        }
        Faint(tx("Data cuaca dari Open-Meteo, diperbarui tiap 30 menit."), 12, Modifier.padding(top = 14.dp))
    }
    Card {
        H2(tx("Cara memasang")); Spacer(Modifier.height(10.dp))
        listOf(Triple("home", "brand", "Layar utama: tekan lama layar → Widget → remind+ → \"Jadwal hari ini + cuaca\"."),
            Triple("lock", "mint", "Layar kunci: tekan lama layar kunci → Widget. Kalau remind+ tidak ada di daftar, versi One UI tabletmu belum mengizinkan widget aplikasi lain di layar kunci."),
            Triple("clock", "warn", "Widget kecil \"Jadwal berikutnya\" tetap ada dan bisa dipakai bersamaan.")).forEach { (ic, t, s) ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Lead(ic, t, 32.dp); Spacer(Modifier.width(12.dp)); Txt(tx(s), 14) }
        }
    }
}

/** Pratinjau widget besar (sama dengan WidgetLogic). */
@Composable
fun WidgetPreview(demo: Boolean) {
    val l = Native.wxLoc(); val w = Native.wx(); val off = l.optString("mode", "auto") == "off"
    val fresh = !off && w.has("t") && l.has("lat") && now() - w.optLong("at") < 3 * 3_600_000L
    var date = today(); var nm = nowMin()
    if (demo) for (k in 0..7) { val d = addDays(today(), k); if (!ttHas(d) || vacOf(d) != null) continue; val ls = slotsOf(d).filter { !it.brk }; if (ls.isEmpty()) continue; val x = ls[minOf(1, ls.size - 1)]; date = d; nm = Math.round(x.a + (x.b - x.a) * .6f); break }
    val md = wxModel(date, nm); val m = md.main
    val dark = Color(0xFF151827)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1E2238), dark))).padding(18.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Txt(fdS(date), 16, FontWeight.ExtraBold, Color.White)
                if (!off) Txt("📍 " + if (!l.has("lat")) tx("Ketuk untuk atur lokasi cuaca") else l.optString("name").ifEmpty { tx("Lokasi saat ini") }, 12, c = Color.White.copy(alpha = .7f), max = 1)
            }
            if (fresh) Column(horizontalAlignment = Alignment.End) {
                Txt(Native.wxIcon(w.optInt("code"), w.optInt("day", 1) != 0) + " " + Math.round(w.optDouble("t")) + "°", 22, FontWeight.ExtraBold, Color.White)
                Txt((WX_L()[Native.wxKey(w.optInt("code"))] ?: "") + if (w.has("hi")) " · " + Math.round(w.optDouble("lo")) + "°/" + Math.round(w.optDouble("hi")) + "°" else "", 11, c = Color.White.copy(alpha = .7f))
            }
        }
        if (m == null) Txt(tx("Isi jadwal pelajaran agar pelajaran berikutnya tampil di sini."), 13, c = Color.White.copy(alpha = .7f), modifier = Modifier.padding(top = 14.dp))
        else {
            val brk = m.k == "brk"; val live = m.k == "now" || brk
            val col = if (brk) Color.White.copy(alpha = .35f) else Color.hsl(subjHue(m.s.it.s).toFloat(), .72f, .58f)
            Row(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .08f)).padding(12.dp)) {
                Box(Modifier.width(4.dp).height(56.dp).clip(RoundedCornerShape(99.dp)).background(col)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row {
                        Txt((if (live) "● " else "") + when (m.k) { "now", "brk" -> tx("Sekarang"); "next" -> tx("Berikutnya"); "first" -> tx("Pelajaran pertama"); else -> m.lbl }, 11, FontWeight.ExtraBold, if (live) Color(0xFFFF8A8A) else Color.White.copy(alpha = .75f), modifier = Modifier.weight(1f))
                        Txt(if (brk) T("sampai {0}", fromMin(m.s.b)) else fromMin(m.s.a) + "–" + fromMin(m.s.b), 11, FontWeight.Bold, Color.White.copy(alpha = .75f))
                    }
                    Txt(if (brk) tx(m.s.it.l).ifEmpty { tx("Istirahat") } else subjName(m.s.it.s), 17, FontWeight.ExtraBold, Color.White, max = 1)
                    if (!brk) subjOf(m.s.it.s)?.t?.takeIf { it.isNotEmpty() }?.let { Txt(it, 12, c = Color.White.copy(alpha = .7f), max = 1) }
                    m.p?.let { pr -> Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = .15f))) { Box(Modifier.fillMaxWidth(pr).height(5.dp).background(Color.White)) } }
                    if (m.extra.isNotEmpty()) Txt(m.extra, 11, c = Color.White.copy(alpha = .7f), modifier = Modifier.padding(top = 4.dp))
                }
            }
            val n = md.rest.count { !it.brk }
            if (md.rest.isEmpty()) Txt(tx("Tidak ada pelajaran lagi setelah ini"), 12, c = Color.White.copy(alpha = .6f), modifier = Modifier.padding(top = 12.dp))
            else {
                Row(Modifier.padding(top = 12.dp, bottom = 4.dp)) { Txt(md.rt, 11, FontWeight.Bold, Color.White.copy(alpha = .6f), modifier = Modifier.weight(1f)); Txt(if (n == 1) tx("1 pelajaran") else T("{0} pelajaran", n), 11, FontWeight.Bold, Color.White.copy(alpha = .6f)) }
                md.rest.take(5).forEach { x ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(fromMin(x.a), 12, FontWeight.Bold, Color.White.copy(alpha = .8f), modifier = Modifier.width(48.dp))
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (x.brk) Color.White.copy(alpha = .3f) else Color.hsl(subjHue(x.it.s).toFloat(), .72f, .58f))); Spacer(Modifier.width(8.dp))
                        Txt(if (x.brk) tx(x.it.l).ifEmpty { tx("Istirahat") } else subjName(x.it.s), 13, if (x.brk) FontWeight.Normal else FontWeight.SemiBold, Color.White.copy(alpha = if (x.brk) .55f else .95f), modifier = Modifier.weight(1f), max = 1)
                        Txt(fromMin(x.b), 11, c = Color.White.copy(alpha = .5f))
                    }
                }
                if (md.rest.size > 5) Txt(T("+{0} lagi", md.rest.size - 5), 11, c = Color.White.copy(alpha = .5f))
            }
        }
    }
    if (!demo && m != null && m.k == "day") Faint(tx("Di luar jam sekolah, widget menampilkan pelajaran pertama besok. Progres dan sisa menit muncul saat pelajaran sedang berlangsung."), 12, Modifier.padding(top = 8.dp))
}

/* ---------- Data & cadangan ---------- */
@Composable
private fun DataSec() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var box by remember { mutableStateOf(false) }
    var txt by remember { mutableStateOf("") }
    Card {
        H2(tx("Cadangan")); Sub(tx(if (Store.U.local) "Data hanya tersimpan di perangkat ini. Buat cadangan secara rutin." else "Data tersimpan di akun dan di perangkat ini."))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(tx("Salin cadangan"), { val d = S.deepCopy(); d.remove("meta"); Native.copy(ctx, d.toString(), "Cadangan disalin. Simpan di catatan Anda.") }, kind = "ghost", icon = "copy")
            Btn(tx("Bagikan cadangan"), { val d = S.deepCopy(); d.remove("meta"); Native.share(ctx, d.toString(), "remind+ backup") }, kind = "ghost", icon = "share")
            Btn(tx("Pulihkan cadangan"), { box = true; txt = "" }, kind = "ghost", icon = "upload")
        }
        if (box) {
            Field(null, txt, { txt = it }, Modifier.padding(top = 12.dp), singleLine = false, minLines = 4, placeholder = tx("Tempel teks cadangan di sini"))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(tx("Tempel"), { txt = Native.paste(ctx) }, kind = "ghost", small = true)
                Btn(tx("Pulihkan"), {
                    val d = try { JSONObject(txt.trim()).takeIf { it.optJSONArray("log") != null } } catch (_: Exception) { null }
                    if (d == null) Store.toast(tx("Teks cadangan tidak valid"))
                    else scope.launch { if (ask("Pulihkan cadangan?", "Semua data sekarang diganti dengan isi cadangan.", "Pulihkan", "danger")) { Store.replace(d); box = false; Store.toast(tx("Data dipulihkan")) } }
                }, kind = "brand", small = true)
            }
        }
    }
    Card {
        H2(tx("Reset")); Sub(tx("Poin, tugas, ujian, riwayat, dan pengaturan kembali ke awal. Tidak bisa dibatalkan."))
        Btn(tx("Reset data"), {
            scope.launch {
                if (ask("Reset semua data?", "Poin, tugas, ujian, riwayat, dan pengaturan kembali ke awal. Tidak bisa dibatalkan.", "Reset", "danger")) {
                    val prof = S.obj("profile"); val d = JSONObject(DEF_JSON); d.put("profile", prof); Store.replace(d); Store.toast(tx("Data direset"))
                }
            }
        }, kind = "danger", icon = "reset")
    }
}

/* ---------- Tentang + telur paskah ---------- */
@Composable
private fun TentangSec() {
    val p = P
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var taps by remember { mutableIntStateOf(0) }
    val spin = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(taps) { if (taps in 1..4) { kotlinx.coroutines.delay(1600); taps = 0 } }
    Card {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.rotate(spin.value).scale(pop.value).clickable {
                taps++
                scope.launch { pop.snapTo(.82f); pop.animateTo(1f, androidx.compose.animation.core.spring(.4f, 500f)) }
                if (taps == 3) Store.toast(tx("2 kali lagi…")); if (taps == 4) Store.toast(tx("Sekali lagi…"))
                if (taps >= 5) { taps = 0; scope.launch { spin.animateTo(720f, tween(1100)); spin.snapTo(0f) }; scope.launch { kotlinx.coroutines.delay(900); openEgg() }; Confetti.fire() }
            }) { Logo(72.dp) }
            Row(Modifier.padding(top = 12.dp)) { Txt("remind", 26, FontWeight.ExtraBold); Txt("+", 26, FontWeight.ExtraBold, p.brand) }
            Muted(T("remind+ versi {0}", BuildConfig.VERSION_NAME), 14)
            FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(tx("Lihat changelog"), { openChangelog(ctx) }, kind = "soft", icon = "history", small = true)
                Btn(tx("Lihat panduan"), { openGuide() }, kind = "soft", icon = "info", small = true)
            }
            Faint(tx("Aplikasi Android native. Tambahkan widget: tekan lama layar utama → Widget → remind+."), 13, Modifier.padding(top = 16.dp))
            Btn(tx("Cek pembaruan aplikasi"), { Native.open(ctx, "https://github.com/vanoofiahkahi/poin-mandiri/releases/latest") }, Modifier.padding(top = 10.dp), kind = "ghost", icon = "refresh", small = true)
        }
    }
}

fun openChangelog(ctx: android.content.Context) {
    val md = try { ctx.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } } catch (_: Exception) { "" }
    if (md.isEmpty()) { Store.toast(tx("Changelog belum bisa dimuat. Coba lagi saat online.")); return }
    Pop.open { close ->
        val p = P
        Modal("Changelog", close, wide = true, actions = { Btn(tx("Tutup"), close, kind = "grad") }) {
            md.lines().take(400).forEach { ln ->
                val l = ln.trim()
                when {
                    l.startsWith("## ") -> { val parts = l.substring(3).split(" — "); Row(Modifier.padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { Chip("v" + parts[0], "brand"); Spacer(Modifier.width(8.dp)); Faint(parts.getOrElse(1) { "" }, 12) } }
                    l.startsWith("### ") -> Txt(l.substring(4).replace("**", ""), 14, FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp))
                    l.startsWith("- ") -> Row(Modifier.padding(vertical = 2.dp)) { Txt("•", 14, c = p.brand); Spacer(Modifier.width(8.dp)); Txt(l.substring(2).replace("**", ""), 14, c = p.text2) }
                }
            }
        }
    }
}

fun openEgg() {
    if (!S.b("eggFound")) { S.put("eggFound", true); Store.persist() }
    Pop.open { close ->
        val p = P
        val done = tasks().count { it.done }
        val first = logs().minOfOrNull { isoMs(it.t) } ?: now()
        val days = maxOf(1, Math.round((sod(now()) - sod(first)).toDouble() / DAY).toInt() + 1)
        Modal(tx("🥚 Kamu menemukan rahasia!"), close, actions = { Btn(tx("Tutup"), close, kind = "grad") }) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Logo(88.dp)
                Txt(T("remind+ dibuat khusus oleh {0}, untuk belajar lebih mandiri.", displayName()), 15, c = p.text2, modifier = Modifier.padding(vertical = 14.dp))
            }
            WeekStats(listOf(fmt(earned) to tx("poin total"), "$done" to tx("tugas selesai"), "${bestStreak()}" to tx("streak terbaik"), "$days" to tx("hari bersama")))
            SwitchRow(tx("Mode rahasia: aurora pelangi"), Look.aurora.value, { Look.setAurora(it); Store.toast(tx(if (it) "Aurora pelangi aktif 🌈" else "Aurora pelangi dimatikan")) }, Modifier.padding(top = 12.dp))
        }
    }
}

/** Konfeti sederhana di atas segalanya (dipicu telur paskah). */
object Confetti {
    val at = mutableStateOf(0L)
    fun fire() { if (Look.motion.value) at.value = now() }
}
@Composable
fun ConfettiHost() {
    val t0 = Confetti.at.value
    if (t0 == 0L) return
    val parts = remember(t0) {
        val r = java.util.Random(t0)
        List(140) { i -> val a = r.nextDouble() * Math.PI * 2; val v = 5 + r.nextDouble() * 9; floatArrayOf(Math.cos(a).toFloat() * v.toFloat(), (Math.sin(a) * v - 5).toFloat(), (3 + r.nextDouble() * 5).toFloat(), i.toFloat(), (r.nextDouble() * 6).toFloat(), ((r.nextDouble() - .5) * .4).toFloat()) }
    }
    val prog = remember(t0) { Animatable(0f) }
    LaunchedEffect(t0) { prog.animateTo(1f, tween(2600, easing = androidx.compose.animation.core.LinearEasing)); Confetti.at.value = 0L }
    val cols = listOf(Color(0xFF7B5CFF), Color(0xFF4E6BFF), Color(0xFF1FC9A2), Color(0xFFFFB547), Color(0xFFFF5C8A), Color.White)
    Canvas(Modifier.fillMaxSize()) {
        val frames = prog.value * 156f
        val cx = size.width / 2; val cy = size.height / 2.6f
        parts.forEach { pt ->
            var x = cx; var y = cy; var vx = pt[0] * density / 1.5f; var vy = pt[1] * density / 1.5f
            val n = frames.toInt()
            for (k in 0 until n) { vy += .28f * density / 1.5f; vx *= .985f; vy *= .985f; x += vx; y += vy }
            val rr = pt[2] * density
            drawRect(cols[pt[3].toInt() % cols.size].copy(alpha = 1f - prog.value), Offset(x - rr, y - rr / 2), androidx.compose.ui.geometry.Size(rr * 2, rr))
        }
    }
}
