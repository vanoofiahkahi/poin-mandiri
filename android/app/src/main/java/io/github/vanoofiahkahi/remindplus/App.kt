package io.github.vanoofiahkahi.remindplus

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Alarms.channels(this)
    }
}
