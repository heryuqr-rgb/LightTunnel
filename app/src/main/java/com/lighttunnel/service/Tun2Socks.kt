package com.lighttunnel.service

/**
 * JNI bridge to hev-socks5-tunnel.
 * [start] blocks until the tunnel stops, so call it from a worker thread.
 */
object Tun2Socks {

    init {
        System.loadLibrary("tun2socks")
    }

    external fun start(tunFd: Int, config: String): Int

    external fun stop()
}
