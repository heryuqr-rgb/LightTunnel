package com.lighttunnel.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.lighttunnel.MainActivity
import com.lighttunnel.R
import com.lighttunnel.core.Mode
import com.lighttunnel.core.Profile
import com.lighttunnel.core.ProfileStore
import com.lighttunnel.core.SshTunnel
import com.lighttunnel.core.TunnelState
import com.lighttunnel.core.XrayRunner
import kotlin.concurrent.thread

/**
 * One foreground service for both modes:
 * engine (SSH or Xray) -> local SOCKS5 -> hev-socks5-tunnel -> TUN device.
 */
class TunnelVpnService : VpnService() {

    private var sshTunnel: SshTunnel? = null
    private var xray: XrayRunner? = null
    private var descriptor: ParcelFileDescriptor? = null
    private var worker: Thread? = null

    @Volatile private var running = false
    @Volatile private var stopping = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTunnel("Dihentikan pengguna")
            return START_NOT_STICKY
        }

        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Menyambung..."))

        if (!running) {
            running = true
            stopping = false
            val profile = ProfileStore(this).load()
            worker = thread(name = "vpn-worker") { connect(profile) }
        }
        return START_STICKY
    }

    private fun connect(profile: Profile) {
        try {
            validate(profile)
            TunnelState.setStatus("Mode ${profile.mode.name}")

            val socksPort = when (profile.mode) {
                Mode.SSH -> SshTunnel(profile) { TunnelState.log(it) }
                    .also { sshTunnel = it }
                    .start()

                Mode.XRAY -> XrayRunner(this)
                    .also { xray = it }
                    .start(profile)
            }

            TunnelState.setStatus("Membuka VPN...")
            val builder = Builder()
                .setSession("LightTunnel")
                .setMtu(1500)
                .addAddress("10.8.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer(if (profile.mode == Mode.SSH) MAPPED_DNS else "1.1.1.1")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }
            // Our own sockets must not enter the tunnel, or they would loop.
            runCatching { builder.addDisallowedApplication(packageName) }

            val tun = builder.establish() ?: error("Izin VPN ditolak")
            descriptor = tun

            TunnelState.setRunning(true)
            TunnelState.setStatus("Tersambung")
            updateNotification(
                if (profile.mode == Mode.SSH) "SSH $profile.server" else "Xray aktif"
            )

            // Blocks on this thread until hev_socks5_tunnel_quit().
            Tun2Socks.start(tun.fd, hevConfig(profile, socksPort))
            if (running) stopTunnel("Tun2Socks berhenti")
        } catch (e: Exception) {
            TunnelState.log("Gagal: ${e.message}")
            stopTunnel("Gagal: ${e.message}")
        }
    }

    private fun validate(profile: Profile) {
        when (profile.mode) {
            Mode.SSH -> {
                if (profile.server.isBlank()) error("Server SSH kosong")
                if (profile.username.isBlank()) error("Username SSH kosong")
                if (profile.port !in 1..65535) error("Port SSH tidak valid")
            }

            Mode.XRAY -> if (profile.xrayLink.isBlank()) error("Link Xray kosong")
        }
    }

    private fun hevConfig(profile: Profile, port: Int): String = buildString {
        appendLine("tunnel:")
        appendLine("  name: tun0")
        appendLine("  mtu: 8500")
        appendLine("socks5:")
        appendLine("  address: 127.0.0.1")
        appendLine("  port: $port")
        appendLine("  udp: 'udp'")
        if (profile.mode == Mode.SSH) {
            // SSH SOCKS is TCP only, so DNS is mapped to TCP through the tunnel.
            appendLine("mapdns:")
            appendLine("  address: $MAPPED_DNS")
            appendLine("  port: 53")
            appendLine("  network: 100.64.0.0")
            appendLine("  netmask: 255.192.0.0")
        }
    }

    private fun stopTunnel(reason: String) {
        synchronized(this) {
            if (stopping) return
            stopping = true
            running = false
        }

        TunnelState.log(reason)
        runCatching { Tun2Socks.stop() }
        runCatching { sshTunnel?.stop() }
        sshTunnel = null
        runCatching { xray?.stop() }
        xray = null
        runCatching { descriptor?.close() }
        descriptor = null
        worker = null

        TunnelState.setRunning(false)
        TunnelState.setStatus("Terputus")

        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onRevoke() {
        stopTunnel("VPN dicabut sistem")
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel("Service dihentikan")
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Status tunnel",
            NotificationManager.IMPORTANCE_LOW
        )
        channel.setShowBadge(false)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("LightTunnel")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .build()

    private fun updateNotification(text: String) {
        runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, buildNotification(text))
        }
    }

    companion object {
        const val ACTION_START = "com.lighttunnel.action.START"
        const val ACTION_STOP = "com.lighttunnel.action.STOP"
        private const val MAPPED_DNS = "198.18.0.2"
        private const val CHANNEL_ID = "lighttunnel"
        private const val NOTIFICATION_ID = 1001
    }
}
