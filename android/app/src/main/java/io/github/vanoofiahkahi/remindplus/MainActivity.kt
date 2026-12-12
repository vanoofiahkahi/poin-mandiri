package io.github.vanoofiahkahi.remindplus

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import io.github.vanoofiahkahi.remindplus.ui.AppRoot
import io.github.vanoofiahkahi.remindplus.ui.ConfettiHost
import io.github.vanoofiahkahi.remindplus.ui.Imports
import io.github.vanoofiahkahi.remindplus.ui.Nav
import io.github.vanoofiahkahi.remindplus.ui.P
import io.github.vanoofiahkahi.remindplus.ui.Perm
import io.github.vanoofiahkahi.remindplus.ui.Pop
import io.github.vanoofiahkahi.remindplus.ui.RemindTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val ready = mutableStateOf(false)
    private var permDone: ((Boolean) -> Unit)? = null
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        val cb = permDone; permDone = null; cb?.invoke(r.values.any { it })
    }
    private var lastPull = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        Perm.request = { perms, done ->
            if (perms.all { checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }) done(true)
            else { permDone = done; permLauncher.launch(perms) }
        }
        val start = {
            Store.boot()
            ready.value = true
            handle(intent)
        }
        if (Migration.needed(this)) Migration.run(this) { start() } else start()
        setContent {
            if (!ready.value) Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF090A0F)))
            else RemindTheme {
                val p = P
                LaunchedEffect(p.dark) {
                    val c = Color.TRANSPARENT
                    enableEdgeToEdge(if (p.dark) SystemBarStyle.dark(c) else SystemBarStyle.light(c, c), if (p.dark) SystemBarStyle.dark(c) else SystemBarStyle.light(c, p.bg.toArgb()))
                }
                // jadwal dari link/QR yang dibuka sebelum masuk akun
                LaunchedEffect(Store.user.value) {
                    val pl = Imports.pending.value
                    if (Store.user.value != null && pl != null) { Imports.pending.value = null; Imports.open(pl) }
                }
                AppRoot()
                ConfettiHost()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (ready.value) handle(intent)
    }

    private fun handle(i: Intent?) {
        i ?: return
        val data = i.data
        // kembali dari login Google di browser: remindplus://auth#access_token=…
        if (data != null && data.scheme == "remindplus") {
            Store.scope.launch {
                try {
                    val err = Supa.handleRedirect(data)
                    if (err != null) Store.authMsg.value = err to true
                    else if (Supa.session != null) { Store.prefs.edit().remove("localMode").apply(); Store.enter(Store.userFromSession()) }
                } catch (e: Exception) { Store.authMsg.value = trErr(e) to true }
            }
            i.data = null; return
        }
        // link jadwal teman (https://vanoofiahkahi.github.io/poin-mandiri/#tt=…) atau teks yang dibagikan ke remind+
        val txt = when (i.action) {
            Intent.ACTION_SEND -> i.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_VIEW -> data?.toString()
            else -> null
        }
        TtShare.payloadOf(txt)?.let { pl ->
            if (Store.user.value != null) Imports.open(pl) else { Imports.pending.value = pl; Store.toast(tx("Masuk dulu untuk menerima jadwal")) }
            i.action = null; i.data = null; return
        }
        if (i.action == Intent.ACTION_VIEW && data?.host == "vanoofiahkahi.github.io") { i.data = null; return }
        // dari notifikasi/widget: buka halaman tertentu
        i.getStringExtra("go")?.let { g -> Pop.stack.clear(); Nav.go(g); i.removeExtra("go") }
    }

    override fun onResume() {
        super.onResume()
        if (!ready.value) return
        io.github.vanoofiahkahi.remindplus.ui.Clock.tick.longValue = now()
        Native.wxOnOpen()
        val u = Store.user.value
        if (u != null && !u.local && now() - lastPull > 5 * 60_000) { lastPull = now(); Store.scope.launch { Store.pull() } }
        Store.nativeSync()
    }

    override fun onPause() {
        super.onPause()
        val u = Store.user.value ?: return
        if (!u.local && S.obj("meta").b("dirty")) Store.scope.launch { Store.pushNow() }
    }
}
