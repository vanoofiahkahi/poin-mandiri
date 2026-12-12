package io.github.vanoofiahkahi.remindplus

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

data class User(val id: String, val email: String, val name: String, val local: Boolean)
data class Toast(val msg: String, val action: String? = null, val fn: (() -> Unit)? = null)
data class SyncSt(val st: String, val txt: String)

/** Semua data aplikasi + simpan lokal + sinkron akun (sama dengan persist/push/pull di web). */
object Store {
    lateinit var app: Context; private set
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    var S: JSONObject = mergeState(null); private set
    /** Naik setiap data berubah; layar Compose membaca nilai ini supaya ikut digambar ulang. */
    val rev = mutableIntStateOf(0)
    val user = mutableStateOf<User?>(null)
    val sync = mutableStateOf(SyncSt("local", "Mode lokal · di perangkat ini"))
    val toasts = MutableSharedFlow<Toast>(extraBufferCapacity = 8)
    val nav = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val authMsg = mutableStateOf<Pair<String, Boolean>?>(null) // (pesan, galat?)
    val prefs: SharedPreferences get() = app.getSharedPreferences("remind", Context.MODE_PRIVATE)

    fun init(c: Context) {
        app = c.applicationContext
        I18n.init(app); Supa.init(app)
    }

    /** Pulihkan sesi saat aplikasi dibuka: akun (kalau ada sesi), mode lokal, atau layar masuk. */
    fun boot(sync: Boolean = true) {
        if (user.value != null) return
        val u = when {
            prefs.getBoolean("localMode", false) -> User("local", "", "", true)
            Supa.session != null && Supa.user != null -> userFromSession()
            else -> null
        } ?: return
        if (sync) enter(u) else { user.value = u; S = mergeState(loadState(u.id)); rev.intValue++ }
    }
    /** Screensaver: baca ulang data terbaru dari file (aplikasi bisa saja sudah mengubahnya). */
    fun reloadForDream() { val u = user.value ?: return; loadState(u.id)?.let { S = mergeState(it); rev.intValue++ } }
    fun writeStateFile(id: String, json: String) { try { val f = file(id); if (!f.exists()) f.writeText(json) } catch (_: Exception) {} }

    val U: User get() = user.value ?: User("local", "", "", true)
    private fun file(id: String) = File(app.filesDir, "state-${id.replace(Regex("[^A-Za-z0-9_-]"), "_")}.json")
    fun loadState(id: String): JSONObject? = try { file(id).takeIf { it.exists() }?.readText()?.let { JSONObject(it) } } catch (_: Exception) { null }
    fun saveLocal() {
        val u = user.value ?: return
        val txt = S.toString()
        scope.launch(Dispatchers.IO) { try { val f = file(u.id); val tmp = File(f.path + ".tmp"); tmp.writeText(txt); tmp.renameTo(f) } catch (_: Exception) {} }
    }
    fun deleteLocal(id: String) { try { file(id).delete() } catch (_: Exception) {} }

    fun toast(msg: String, action: String? = null, fn: (() -> Unit)? = null) { toasts.tryEmit(Toast(msg, action, fn)) }
    fun go(v: String) { nav.tryEmit(v) }

    /* ---------- masuk / keluar ---------- */
    fun userFromSession(): User {
        val u = Supa.user ?: JSONObject()
        val md = u.optJSONObject("user_metadata") ?: JSONObject()
        return User(u.s("id"), u.s("email"), md.s("name").ifEmpty { md.s("full_name") }, false)
    }
    fun enter(u: User) {
        user.value = u
        S = mergeState(loadState(u.id))
        if (u.local) setSync("local", "Mode lokal · di perangkat ini") else setSync("busy", "Menyinkronkan…")
        rev.intValue++
        nativeSync()
        if (!u.local) scope.launch { pull(true) }
    }
    fun startLocal() { prefs.edit().putBoolean("localMode", true).apply(); enter(User("local", "", "", true)) }
    fun onSignedOut() {
        scope.launch {
            if (user.value?.local == false && !loggingOut) { user.value = null; authMsg.value = tx("Sesi berakhir. Silakan masuk lagi.") to true }
        }
    }
    var loggingOut = false

    /* ---------- simpan ---------- */
    private var pushJob: Job? = null
    private var natJob: Job? = null
    fun persist() {
        val u = user.value ?: return
        val meta = S.obj("meta")
        meta.put("modifiedAt", now())
        if (!u.local) meta.put("dirty", true)
        saveLocal()
        rev.intValue++
        natJob?.cancel(); natJob = scope.launch { delay(500); nativeSync() }
        if (u.local) return
        pushJob?.cancel(); pushJob = scope.launch { delay(1200); push() }
        setSync("busy", "Menyimpan…")
    }
    /** Ganti seluruh data (pulihkan cadangan / reset), meta dipertahankan. */
    fun replace(d: JSONObject) { val meta = S.obj("meta"); S = mergeState(d); S.put("meta", meta); persist() }

    fun setSync(st: String, txt: String) { sync.value = SyncSt(st, tx(txt)) }

    private var pushing = false
    private var pushAgain = false
    suspend fun push() {
        val u = user.value ?: return
        if (u.local) return
        if (pushing) { pushAgain = true; return }
        pushing = true
        val meta = S.obj("meta")
        val startedMod = meta.l("modifiedAt")
        val at = nowIso()
        try {
            val snap = S.deepCopy()
            snap.obj("meta").put("dirty", false).put("syncedAt", at)
            Supa.putState(u.id, snap, at)
            meta.put("syncedAt", at)
            if (meta.l("modifiedAt") == startedMod) meta.put("dirty", false)
            saveLocal()
            sync.value = SyncSt("ok", T("Tersinkron · {0}", timeShort(now())))
        } catch (e: SupaError) {
            when (e.code) { "offline" -> setSync("warn", "Offline · disimpan di perangkat"); "no_session" -> {}; else -> sync.value = SyncSt("err", T("Gagal sinkron: {0}", trErr(e))) }
        } finally {
            pushing = false
            if (pushAgain || (meta.b("dirty") && meta.l("modifiedAt") != startedMod)) { pushAgain = false; pushJob?.cancel(); pushJob = scope.launch { delay(400); push() } }
        }
    }
    suspend fun pushNow() { pushJob?.cancel(); push() }

    private var pulling = false
    suspend fun pull(first: Boolean = false) {
        val u = user.value ?: return
        if (u.local || pulling) return
        pulling = true
        if (first) setSync("busy", "Menyinkronkan…")
        try {
            val row = Supa.getState(u.id)
            val meta = S.obj("meta")
            if (row == null) {
                if (meta.l("modifiedAt") == 0L) meta.put("modifiedAt", now())
                meta.put("dirty", true); saveLocal(); push(); rev.intValue++; return
            }
            val cloudAt = isoMs(row.s("updated_at"))
            val syncedAt = isoMs(meta.s("syncedAt"))
            if (meta.b("dirty") && meta.l("modifiedAt") > cloudAt) push()
            else if (cloudAt != syncedAt || meta.b("dirty")) {
                S = mergeState(row.optJSONObject("data"))
                S.obj("meta").put("syncedAt", row.s("updated_at")).put("dirty", false)
                saveLocal(); rev.intValue++; nativeSync()
                sync.value = SyncSt("ok", T("Tersinkron · {0}", timeShort(now())))
            } else sync.value = SyncSt("ok", T("Tersinkron · {0}", timeShort(now())))
        } catch (e: SupaError) {
            if (e.code == "offline") setSync("warn", "Offline · disimpan di perangkat")
            else if (e.code != "no_session") sync.value = SyncSt("err", T("Gagal sinkron: {0}", trErr(e)))
        } finally { pulling = false }
    }

    /** Pengingat terjadwal (AlarmManager) & widget memakai data terbaru. */
    fun nativeSync() {
        if (user.value == null) return
        try {
            val t = now()
            val rem = org.json.JSONArray()
            reminderList().filter { it.at > t }.forEach { rem.put(JSONObject().put("id", it.id).put("at", it.at).put("title", it.title).put("body", it.body).put("soft", it.soft)) }
            val rs = rem.toString(); val ws = widgetData().toString()
            val p = prefs
            if (p.getString("reminders", "") != rs) { p.edit().putString("reminders", rs).apply(); Alarms.scheduleAll(app) }
            if (p.getString("widget", "") != ws) { p.edit().putString("widget", ws).apply(); WidgetProvider.updateAll(app) }
        } catch (_: Exception) {}
    }
}
