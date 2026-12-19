package com.neondialer.app

import android.app.Application
import com.neondialer.app.data.AppSettingsStore

class NeonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        AppSettingsStore.init(this)
    }
}
