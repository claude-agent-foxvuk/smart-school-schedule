package ru.smartschedule.app

import android.app.Application
import android.content.Context

class ScheduleApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        AppLogger.install(this)
    }

    override fun onCreate() {
        super.onCreate()
        AppLogger.info("Application", "Process started")
    }
}
