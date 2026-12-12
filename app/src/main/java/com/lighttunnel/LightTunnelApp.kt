package com.lighttunnel

import android.app.Application
import com.lighttunnel.core.CrashGuard

class LightTunnelApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Installed as early as possible, so a crash in the UI is still recorded.
        CrashGuard.install(this)
    }
}
