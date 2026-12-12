package io.github.vanoofiahkahi.remindplus

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File

/**
 * Pindahan sekali jalan dari aplikasi lama (versi 3.x berbasis web).
 * Data lama tersimpan di localStorage WebView dengan origin https://vanoofiahkahi.github.io.
 * WebView tak terlihat ini hanya membaca localStorage itu lalu langsung dibuang — tidak ada tampilan web di aplikasi.
 */
object Migration {
    private const val DONE = "migratedWeb"
    private const val ORIGIN = "https://vanoofiahkahi.github.io/poin-mandiri/"
    private const val PAGE = "<!doctype html><meta charset=utf-8><script>var o={};try{for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);" +
        "if(k&&k.indexOf('remindplus:')===0)o[k]=localStorage.getItem(k);}}catch(e){}RP.put(JSON.stringify(o));</script>"

    fun needed(a: Activity): Boolean {
        val p = Store.prefs
        if (p.getBoolean(DONE, false)) return false
        val has = File(a.applicationInfo.dataDir, "app_webview").exists()
        if (!has) p.edit().putBoolean(DONE, true).apply()
        return has
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun run(a: Activity, done: () -> Unit) {
        val main = Handler(Looper.getMainLooper())
        var finished = false
        lateinit var wv: WebView
        val finish = { data: String? ->
            if (!finished) {
                finished = true
                if (data != null) try { apply(JSONObject(data)) } catch (_: Exception) {}
                Store.prefs.edit().putBoolean(DONE, data != null).apply()
                try { wv.destroy() } catch (_: Exception) {}
                done()
            }
        }
        try {
            wv = WebView(a)
            wv.settings.javaScriptEnabled = true
            wv.settings.domStorageEnabled = true
            wv.addJavascriptInterface(object { @JavascriptInterface fun put(s: String) { main.post { finish(s) } } }, "RP")
            wv.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, req: WebResourceRequest): WebResourceResponse? =
                    if (req.url.host == "vanoofiahkahi.github.io") WebResourceResponse("text/html", "utf-8", ByteArrayInputStream(PAGE.toByteArray()))
                    else WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            }
            wv.loadUrl(ORIGIN + "migrate.html")
            main.postDelayed({ finish(null) }, 6000)
        } catch (_: Throwable) { finished = true; Store.prefs.edit().putBoolean(DONE, true).apply(); done() }
    }

    /** Nilai lsSet di web disimpan sebagai JSON; tema/aksen/bahasa disimpan mentah. */
    private fun raw(v: String): String = try { if (v.startsWith("\"")) JSONObject("{\"v\":$v}").getString("v") else v } catch (_: Exception) { v }

    private fun apply(o: JSONObject) {
        val p = Store.prefs.edit()
        o.optString("remindplus:session").takeIf { it.isNotEmpty() && it != "null" }?.let { s ->
            if (Supa.session == null) try { Supa.save(JSONObject(s)) } catch (_: Exception) {}
        }
        for (k in o.keys()) {
            val v = o.optString(k)
            when {
                k.startsWith("remindplus:state:") -> Store.writeStateFile(k.removePrefix("remindplus:state:"), v)
                k == "remindplus:local-mode" -> if (v == "true") p.putBoolean("localMode", true)
                k == "remindplus:theme" -> raw(v).takeIf { it in listOf("light", "dark", "auto") }?.let { p.putString("theme", it) }
                k == "remindplus:accent" -> p.putString("accent", raw(v))
                k == "remindplus:geminiKey" -> raw(v).takeIf { it.isNotBlank() }?.let { p.putString("geminiKey", it) }
                k == "remindplus:pdfKelas" -> raw(v).takeIf { it.isNotBlank() }?.let { p.putString("pdfKelas", it) }
                k == "remindplus:hometab" -> p.putString("hometab", raw(v))
                k == "remindplus:egg" -> p.putBoolean("egg", v == "true")
                k == "remindplus:fx" -> try { val f = JSONObject(v); if (f.has("motion")) p.putBoolean("motion", f.optBoolean("motion")); if (f.has("lite")) p.putBoolean("lite", f.optBoolean("lite")) } catch (_: Exception) {}
            }
        }
        p.apply()
        o.optString("remindplus:lang").let { raw(it) }.takeIf { it == "en" || it == "id" }?.let { I18n.set(Store.app, it) }
    }
}
