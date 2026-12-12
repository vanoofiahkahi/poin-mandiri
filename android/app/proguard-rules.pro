# remind+ memakai org.json bawaan Android dan tidak memakai refleksi; aturan bawaan sudah cukup.
-keep class io.github.vanoofiahkahi.remindplus.** extends android.appwidget.AppWidgetProvider
-keep class io.github.vanoofiahkahi.remindplus.** extends android.content.BroadcastReceiver
-keep class io.github.vanoofiahkahi.remindplus.** extends android.service.dreams.DreamService
