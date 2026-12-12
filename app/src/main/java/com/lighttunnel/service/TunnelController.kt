package com.lighttunnel.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

object TunnelController {

    fun start(context: Context) {
        val intent = Intent(context, TunnelVpnService::class.java)
            .setAction(TunnelVpnService.ACTION_START)
        ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
        val intent = Intent(context, TunnelVpnService::class.java)
            .setAction(TunnelVpnService.ACTION_STOP)
        context.startService(intent)
    }
}
