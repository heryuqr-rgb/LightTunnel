package com.lighttunnel.core

import android.content.Context
import android.content.SharedPreferences

enum class Mode { SSH, XRAY }

data class Profile(
    val mode: Mode = Mode.SSH,
    val name: String = "Server 1",
    val server: String = "",
    val port: Int = 22,
    val username: String = "",
    val password: String = "",
    val sni: String = "",
    val payload: String = "",
    val proxyHost: String = "",
    val proxyPort: Int = 8080,
    val xrayLink: String = ""
)

class ProfileStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("lighttunnel", Context.MODE_PRIVATE)

    fun load(): Profile = Profile(
        mode = runCatching { Mode.valueOf(prefs.getString(KEY_MODE, Mode.SSH.name)!!) }
            .getOrDefault(Mode.SSH),
        name = prefs.getString(KEY_NAME, "Server 1") ?: "Server 1",
        server = prefs.getString(KEY_SERVER, "") ?: "",
        port = prefs.getInt(KEY_PORT, 22),
        username = prefs.getString(KEY_USER, "") ?: "",
        password = prefs.getString(KEY_PASS, "") ?: "",
        sni = prefs.getString(KEY_SNI, "") ?: "",
        payload = prefs.getString(KEY_PAYLOAD, DEFAULT_PAYLOAD) ?: DEFAULT_PAYLOAD,
        proxyHost = prefs.getString(KEY_PROXY_HOST, "") ?: "",
        proxyPort = prefs.getInt(KEY_PROXY_PORT, 8080),
        xrayLink = prefs.getString(KEY_XRAY, "") ?: ""
    )

    fun save(profile: Profile) {
        prefs.edit()
            .putString(KEY_MODE, profile.mode.name)
            .putString(KEY_NAME, profile.name)
            .putString(KEY_SERVER, profile.server)
            .putInt(KEY_PORT, profile.port)
            .putString(KEY_USER, profile.username)
            .putString(KEY_PASS, profile.password)
            .putString(KEY_SNI, profile.sni)
            .putString(KEY_PAYLOAD, profile.payload)
            .putString(KEY_PROXY_HOST, profile.proxyHost)
            .putInt(KEY_PROXY_PORT, profile.proxyPort)
            .putString(KEY_XRAY, profile.xrayLink)
            .apply()
    }

    companion object {
        private const val KEY_MODE = "mode"
        private const val KEY_NAME = "name"
        private const val KEY_SERVER = "server"
        private const val KEY_PORT = "port"
        private const val KEY_USER = "user"
        private const val KEY_PASS = "pass"
        private const val KEY_SNI = "sni"
        private const val KEY_PAYLOAD = "payload"
        private const val KEY_PROXY_HOST = "proxy_host"
        private const val KEY_PROXY_PORT = "proxy_port"
        private const val KEY_XRAY = "xray"

        const val DEFAULT_PAYLOAD =
            "CONNECT [host]:[port] HTTP/1.1[crlf]" +
                "Host: [host][crlf]" +
                "Connection: keep-alive[crlf][crlf]"
    }
}
