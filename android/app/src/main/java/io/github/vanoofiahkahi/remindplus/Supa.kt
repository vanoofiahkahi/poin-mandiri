package io.github.vanoofiahkahi.remindplus

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Klien Supabase ringan (Auth + REST), tanpa library luar. Sama dengan js/supa.js. */
class SupaError(msg: String, val code: String = "", val status: Int = 0) : Exception(msg)

object Supa {
    const val URL_ = "https://bacszzkyyomjqsybvxho.supabase.co"
    const val KEY = "sb_publishable_Jkl6mf8QzjpsCJ2GYxifJA_fekNmG-j"
    const val REDIRECT = "remindplus://auth"
    private lateinit var app: Context
    private val refreshLock = Mutex()
    var session: JSONObject? = null; private set

    fun init(c: Context) {
        app = c.applicationContext
        session = try { prefs().getString("session", null)?.let { JSONObject(it) } } catch (_: Exception) { null }
    }
    private fun prefs() = app.getSharedPreferences("remind", Context.MODE_PRIVATE)
    fun save(s: JSONObject?) {
        session = s
        prefs().edit().apply { if (s == null) remove("session") else putString("session", s.toString()) }.apply()
    }
    val user: JSONObject? get() = session?.optJSONObject("user")

    private fun withExpiry(s: JSONObject): JSONObject {
        if (!s.has("expires_at") && s.has("expires_in")) s.put("expires_at", now() / 1000 + s.l("expires_in"))
        return s
    }
    private fun msgOf(j: Any?): String {
        if (j !is JSONObject) return ""
        for (k in listOf("msg", "error_description", "message", "error_msg")) if (j.s(k).isNotEmpty()) return j.s(k)
        return if (j.opt("error") is String) j.s("error") else ""
    }

    suspend fun fetch(path: String, method: String = "GET", body: Any? = null, token: String? = null, headers: Map<String, String> = emptyMap()): Any? = withContext(Dispatchers.IO) {
        val h = (URL(URL_ + path).openConnection() as HttpURLConnection)
        try {
            h.requestMethod = method
            h.connectTimeout = 15000; h.readTimeout = 20000
            h.setRequestProperty("apikey", KEY)
            h.setRequestProperty("Content-Type", "application/json")
            if (token != null) h.setRequestProperty("Authorization", "Bearer $token")
            headers.forEach { (k, v) -> h.setRequestProperty(k, v) }
            if (body != null) { h.doOutput = true; h.outputStream.use { it.write(body.toString().toByteArray()) } }
            val code = h.responseCode
            val txt = (if (code in 200..299) h.inputStream else h.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            val j: Any? = try { if (txt.isBlank()) null else if (txt.trimStart().startsWith("[")) JSONArray(txt) else JSONObject(txt) } catch (_: Exception) { null }
            if (code !in 200..299) {
                val jo = j as? JSONObject
                throw SupaError(msgOf(j).ifEmpty { "Kesalahan server ($code)" }, jo?.let { it.s("error_code").ifEmpty { it.s("code").ifEmpty { it.s("error") } } } ?: code.toString(), code)
            }
            j
        } catch (e: IOException) {
            throw SupaError("Tidak ada koneksi internet.", "offline", 0)
        } finally { h.disconnect() }
    }

    /** Token akses yang masih berlaku; diperbarui otomatis bila hampir habis. */
    suspend fun token(): String? {
        val s = session ?: return null
        if (s.l("expires_at") * 1000 - now() > 60000) return s.s("access_token")
        return refreshLock.withLock {
            val cur = session ?: return@withLock null
            if (cur.l("expires_at") * 1000 - now() > 60000) return@withLock cur.s("access_token")
            try {
                val n = withExpiry(fetch("/auth/v1/token?grant_type=refresh_token", "POST", JSONObject().put("refresh_token", cur.s("refresh_token"))) as JSONObject)
                if (!n.has("user")) n.put("user", cur.optJSONObject("user"))
                save(n); n.s("access_token")
            } catch (e: SupaError) {
                if (e.code == "offline") return@withLock cur.s("access_token")
                if (e.status in listOf(400, 401, 403)) { save(null); Store.onSignedOut(); throw SupaError("Sesi berakhir. Silakan masuk lagi.", "no_session", 401) }
                throw e
            }
        }
    }
    private suspend fun authed(path: String, method: String = "GET", body: Any? = null, headers: Map<String, String> = emptyMap()): Any? {
        val t = token() ?: throw SupaError("Sesi berakhir. Silakan masuk lagi.", "no_session", 401)
        return fetch(path, method, body, t, headers)
    }

    suspend fun signUp(email: String, password: String, name: String): Boolean {
        val j = fetch("/auth/v1/signup?redirect_to=" + Uri.encode("https://vanoofiahkahi.github.io/poin-mandiri/"), "POST",
            JSONObject().put("email", email).put("password", password).put("data", JSONObject().put("name", name))) as? JSONObject
        if (j != null && j.has("access_token")) { save(withExpiry(j)); return true }
        return false // perlu konfirmasi email
    }
    suspend fun signIn(email: String, password: String) {
        save(withExpiry(fetch("/auth/v1/token?grant_type=password", "POST", JSONObject().put("email", email).put("password", password)) as JSONObject))
    }
    fun oauthUrl(provider: String) = "$URL_/auth/v1/authorize?provider=" + Uri.encode(provider) + "&redirect_to=" + Uri.encode(REDIRECT)
    suspend fun providers(): JSONObject {
        val cached = try { prefs().getString("providers", null)?.let { JSONObject(it) } } catch (_: Exception) { null }
        return try {
            val p = (fetch("/auth/v1/settings") as? JSONObject)?.optJSONObject("external") ?: JSONObject()
            prefs().edit().putString("providers", p.toString()).apply(); p
        } catch (_: Exception) { cached ?: JSONObject() }
    }
    suspend fun recover(email: String) { fetch("/auth/v1/recover?redirect_to=" + Uri.encode("https://vanoofiahkahi.github.io/poin-mandiri/"), "POST", JSONObject().put("email", email)) }
    suspend fun updateUser(attrs: JSONObject): JSONObject {
        val u = authed("/auth/v1/user", "PUT", attrs) as JSONObject
        session?.let { it.put("user", u); save(it) }
        return u
    }
    suspend fun signOut() {
        try { session?.s("access_token")?.let { fetch("/auth/v1/logout", "POST", null, it) } } catch (_: Exception) {}
        save(null)
    }
    /** remindplus://auth#access_token=…&refresh_token=… (dari login Google di browser) */
    suspend fun handleRedirect(uri: Uri): String? {
        val frag = uri.fragment ?: uri.query ?: return null
        val h = Uri.parse("x://x?$frag")
        h.getQueryParameter("error_description")?.let { return it.replace('+', ' ') }
        h.getQueryParameter("error")?.let { return it }
        val at = h.getQueryParameter("access_token") ?: return null
        val s = JSONObject().put("access_token", at).put("refresh_token", h.getQueryParameter("refresh_token"))
            .put("expires_in", h.getQueryParameter("expires_in")?.toLongOrNull() ?: 3600).put("token_type", "bearer")
        h.getQueryParameter("expires_at")?.toLongOrNull()?.let { s.put("expires_at", it) }
        withExpiry(s)
        s.put("user", fetch("/auth/v1/user", token = at))
        save(s)
        return null
    }

    suspend fun getState(uid: String): JSONObject? {
        val rows = authed("/rest/v1/app_state?select=data,updated_at&user_id=eq." + Uri.encode(uid)) as? JSONArray
        return rows?.optJSONObject(0)
    }
    suspend fun putState(uid: String, data: JSONObject, updatedAt: String) {
        authed("/rest/v1/app_state?on_conflict=user_id", "POST", JSONObject().put("user_id", uid).put("data", data).put("updated_at", updatedAt),
            mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"))
    }
    suspend fun rpc(name: String) = authed("/rest/v1/rpc/$name", "POST", JSONObject())
}

/** Pesan galat yang ramah (sama dengan tr() di web). */
fun trErr(e: Throwable): String {
    val m = e.message ?: ""
    val map = listOf(
        Regex("invalid login credentials|invalid_credentials", RegexOption.IGNORE_CASE) to "Email atau password salah.",
        Regex("email not confirmed", RegexOption.IGNORE_CASE) to "Email belum dikonfirmasi. Buka email Anda dan ketuk tautan konfirmasi.",
        Regex("already registered|already been registered|user_already_exists", RegexOption.IGNORE_CASE) to "Email ini sudah terdaftar. Silakan masuk.",
        Regex("password should be|weak.?password|at least 6", RegexOption.IGNORE_CASE) to "Password terlalu lemah. Minimal 6 karakter.",
        Regex("unable to validate email|invalid format|email.*invalid|invalid.*email", RegexOption.IGNORE_CASE) to "Format email tidak valid.",
        Regex("rate limit|too many|over_.*rate", RegexOption.IGNORE_CASE) to "Terlalu banyak percobaan. Tunggu beberapa menit lalu coba lagi.",
        Regex("same.?password|should be different", RegexOption.IGNORE_CASE) to "Password baru harus berbeda dari password lama.",
        Regex("expired|otp_expired|invalid.*(link|token)", RegexOption.IGNORE_CASE) to "Tautan sudah kedaluwarsa atau tidak valid. Minta tautan baru.",
        Regex("signups? not allowed|signup.*disabled", RegexOption.IGNORE_CASE) to "Pendaftaran akun sedang dinonaktifkan di server."
    )
    for ((r, x) in map) if (r.containsMatchIn(m)) return tx(x)
    return tx(m.ifEmpty { "Terjadi kesalahan. Coba lagi." })
}
