package com.lighttunnel.core

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * HTTP proxy pre-handshake bridge, HTTP Custom style.
 *
 * The app listens on 127.0.0.1. Every incoming connection is dialed to the
 * proxy, the payload (with [host], [port], [host_port], [crlf] tokens) is
 * written first, the proxy answer is skipped, then bytes are piped both ways.
 * JSch then connects to the local port and sees a plain TCP stream.
 */
class PayloadBridge(
    private val proxyHost: String,
    private val proxyPort: Int,
    private val payloadTemplate: String,
    private val targetHost: String,
    private val targetPort: Int,
    private val logger: (String) -> Unit
) {

    private val server = ServerSocket(0, 20, InetAddress.getByName("127.0.0.1"))
    private val sockets = mutableListOf<Socket>()
    @Volatile private var running = true

    val port: Int get() = server.localPort

    fun start() {
        logger("Payload bridge aktif di 127.0.0.1:$port")
        thread(name = "payload-bridge", isDaemon = true) {
            while (running) {
                val client = try {
                    server.accept()
                } catch (e: Exception) {
                    break
                }
                thread(isDaemon = true) { pipe(client) }
            }
        }
    }

    private fun pipe(client: Socket) {
        val upstream = Socket()
        try {
            upstream.connect(InetSocketAddress(proxyHost, proxyPort), 15000)
            upstream.soTimeout = 15000

            val script = renderPayload()
            upstream.getOutputStream().write(script.toByteArray(Charsets.ISO_8859_1))
            upstream.getOutputStream().flush()
            logger("Payload dikirim ke proxy $proxyHost:$proxyPort")

            // Skip the proxy response headers, byte by byte, to avoid over-read.
            val input = upstream.getInputStream()
            var state = 0
            while (state < 4 && running) {
                val b = input.read()
                if (b < 0) throw java.io.IOException("Proxy menutup koneksi")
                state = when {
                    b == 13 && (state == 0 || state == 2) -> state + 1
                    b == 10 && (state == 1 || state == 3) -> state + 1
                    else -> 0
                }
            }
            upstream.soTimeout = 0

            synchronized(sockets) {
                sockets += client
                sockets += upstream
            }

            val up = thread(isDaemon = true) {
                try {
                    client.getInputStream().copyTo(upstream.getOutputStream())
                } catch (_: Exception) {
                } finally {
                    closeQuietly(upstream)
                }
            }
            try {
                upstream.getInputStream().copyTo(client.getOutputStream())
            } catch (_: Exception) {
            } finally {
                up.interrupt()
                closeQuietly(client)
            }
        } catch (e: Exception) {
            logger("Payload bridge: ${e.message}")
            closeQuietly(upstream)
            closeQuietly(client)
        }
    }

    private fun renderPayload(): String {
        val template = payloadTemplate.ifBlank { ProfileStore.DEFAULT_PAYLOAD }
        return template
            .replace("[host_port]", "$targetHost:$targetPort")
            .replace("[host]", targetHost)
            .replace("[port]", targetPort.toString())
            .replace("[crlf]", "\r\n")
            .replace("[lf]", "\n")
    }

    private fun closeQuietly(socket: Socket?) {
        try {
            socket?.close()
        } catch (_: Exception) {
        }
    }

    fun stop() {
        running = false
        try {
            server.close()
        } catch (_: Exception) {
        }
        synchronized(sockets) {
            sockets.forEach { closeQuietly(it) }
            sockets.clear()
        }
    }
}
