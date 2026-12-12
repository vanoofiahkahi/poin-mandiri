package io.github.vanoofiahkahi.remindplus

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import org.json.JSONObject
import java.time.Instant

/** Jembatan publik ke kode Java lama (widget, cuaca, alarm) dan intent sistem Android. */
object Native {
    private val c: Context get() = Store.app

    /* ---------- cuaca (widget besar & screensaver) ---------- */
    fun wxLoc(): JSONObject = Weather.loc(c)
    fun wx(): JSONObject = Weather.wx(c)
    fun wxMode(): String = Weather.mode(c)
    fun wxState(): String = Weather.state(c)
    fun wxPermitted() = Weather.locPermitted(c)
    fun wxSetMode(m: String) = Weather.setMode(c, m)
    fun wxSetPlace(lat: Double, lon: Double, name: String) = Weather.setPlace(c, "city", lat, lon, name)
    fun wxLocate(done: (String?) -> Unit) = Weather.locate(c) { err -> Store.scope.launch2(0) { done(err) } }
    fun wxRefresh(done: (String?) -> Unit) = Weather.refreshNow(c) { err -> Store.scope.launch2(0) { done(err) } }
    fun wxOnOpen() = try { Weather.onAppOpen(c) } catch (_: Exception) {}
    fun wxIcon(code: Int, day: Boolean): String = Weather.icon(code, day)
    fun wxKey(code: Int): String = Weather.key(code)

    /* ---------- notifikasi ---------- */
    fun notifPermission(): String = try { Alarms.permission(c) } catch (_: Throwable) { "default" }
    fun testAlarm(soft: Boolean) = Alarms.show(c, tx(if (soft) "Tes pengingat" else "Tes alarm remind+"), tx("Pengingat sudah berfungsi."), soft, 4242)
    fun refreshWidgets() = WidgetProvider.updateAll(c)

    /* ---------- intent sistem ---------- */
    private fun start(ctx: Context, i: Intent): Boolean = try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }

    /** Pasang alarm di aplikasi Jam (seperti tombol "Alarm" di versi web). */
    fun alarm(ctx: Context, ms: Long, msg: String): Boolean {
        val z = Instant.ofEpochMilli(ms).atZone(ZONE)
        val i = Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, z.hour).putExtra(AlarmClock.EXTRA_MINUTES, z.minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, ("remind+ · $msg").take(60)).putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        if (ymdOf(ms) != today()) { /* aplikasi Jam hanya memasang jam, jadi beri tahu harinya */ }
        val ok = start(ctx, i)
        if (!ok) Store.toast(tx("Aplikasi Jam tidak ditemukan"))
        return ok
    }
    fun canAlarm(ms: Long) = ms > now() && ms - now() < DAY

    /** Tambah ke kalender (aplikasi Kalender bawaan). rrule opsional, contoh "FREQ=WEEKLY". */
    fun calendar(ctx: Context, title: String, start: Long, end: Long, details: String = "", rrule: String = "") {
        val i = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            .putExtra(CalendarContract.Events.TITLE, title).putExtra(CalendarContract.Events.DESCRIPTION, details.ifEmpty { tx("Dari remind+") })
        if (rrule.isNotEmpty()) i.putExtra(CalendarContract.Events.RRULE, rrule)
        if (!start(ctx, i)) Store.toast(tx("Aplikasi Kalender tidak ditemukan"))
    }
    fun share(ctx: Context, text: String, title: String = "remind+") {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).putExtra(Intent.EXTRA_SUBJECT, title)
        start(ctx, Intent.createChooser(i, title))
    }
    fun copy(ctx: Context, text: String, msg: String = "Disalin") {
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("remind+", text))
        Store.toast(tx(msg))
    }
    fun paste(ctx: Context): String = try {
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString() ?: ""
    } catch (_: Exception) { "" }
    fun open(ctx: Context, url: String) { start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    fun dreamSettings(ctx: Context) { if (!start(ctx, Intent(Settings.ACTION_DREAM_SETTINGS))) start(ctx, Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
    fun appNotifSettings(ctx: Context) {
        start(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
    }
    fun appSettings(ctx: Context) { start(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) }
    fun exactAlarmSettings(ctx: Context) {
        if (android.os.Build.VERSION.SDK_INT >= 31) start(ctx, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
    }
}
