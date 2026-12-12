package com.lighttunnel.service

/**
 * JNI bridge to hev-socks5-tunnel.
 * [start] blocks until the tunnel stops, so call it from a worker thread.
 */
object Tun2Socks {

    @Volatile
    private var loaded = false

    private fun load() {
        if (loaded) return
        try {
            System.loadLibrary("tun2socks")
            loaded = true
        } catch (t: Throwable) {
            throw IllegalStateException(
                "Library tun2socks gagal dimuat: ${t.message}. " +
                    "Pastikan HP mendukung arm64-v8a.",
                t
            )
        }
    }

    fun start(tunFd: Int, config: String): Int {
        load()
        return nativeStart(tunFd, config)
    }

    fun stop() {
        if (!loaded) return
        runCatching { nativeStop() }
    }

    private external fun nativeStart(tunFd: Int, config: String): Int

    private external fun nativeStop()
}
