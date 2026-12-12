package com.lighttunnel.core

import com.jcraft.jsch.ChannelDirectTCPIP
import com.jcraft.jsch.Session
import java.io.EOFException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Small SOCKS5 server (no auth, CONNECT only).
 * Every accepted connection is forwarded through an SSH direct-tcpip channel,
 * so the SSH host sees the traffic as a normal port forward.
 */
class Socks5Server(
    private val session: Session,
    private val logger: (String) -> Unit
) {

    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val channels = mutableListOf<ChannelDirectTCPIP>()
    @Volatile private var running = true

    val port: Int get() = server.localPort

    fun start() {
        logger("SOCKS5 lokal di 127.0.0.1:$port")
        thread(name = "socks5-accept", isDaemon = true) {
            while (running) {
                val client = try {
                    server.accept()
                } catch (e: Exception) {
                    break
                }
                thread(isDaemon = true) { handle(client) }
            }
        }
    }

    private fun handle(client: Socket) {
        var channel: ChannelDirectTCPIP? = null
        try {
            client.soTimeout = 30000
            val input = client.getInputStream()
            val output = client.getOutputStream()

            val version = input.read()
            val methodCount = input.read()
            if (version != 5 || methodCount < 1) return
            skipFully(input, methodCount)
            output.write(byteArrayOf(5, 0))
            output.flush()

            val header = ByteArray(4)
            readFully(input, header)
            if (header[0].toInt() != 5) return
            val command = header[1].toInt()

            val host = when (header[3].toInt()) {
                1 -> {
                    val raw = ByteArray(4)
                    readFully(input, raw)
                    InetAddress.getByAddress(raw).hostAddress!!
                }
                3 -> {
                    val length = input.read()
                    if (length <= 0) return
                    val raw = ByteArray(length)
                    readFully(input, raw)
                    String(raw, Charsets.UTF_8)
                }
                4 -> {
                    val raw = ByteArray(16)
                    readFully(input, raw)
                    InetAddress.getByAddress(raw).hostAddress!!
                }
                else -> return
            }

            val portBytes = ByteArray(2)
            readFully(input, portBytes)
            val port = ((portBytes[0].toInt() and 0xff) shl 8) or (portBytes[1].toInt() and 0xff)

            if (command != 1) {
                output.write(byteArrayOf(5, 7, 0, 1, 0, 0, 0, 0, 0, 0))
                output.flush()
                return
            }

            channel = session.openChannel("direct-tcpip") as ChannelDirectTCPIP
            channel.setHost(host)
            channel.setPort(port)
            channel.setOrgIPAddress(client.inetAddress.hostAddress)
            channel.setOrgPort(client.port)
            channel.connect(15000)
            synchronized(channels) { channels += channel }

            client.soTimeout = 0
            output.write(byteArrayOf(5, 0, 0, 1, 0, 0, 0, 0, 0, 0))
            output.flush()

            val targetIn = channel.inputStream
            val targetOut = channel.outputStream
            val up = thread(isDaemon = true) {
                try {
                    input.copyTo(targetOut)
                } catch (_: Exception) {
                } finally {
                    runCatching { channel.disconnect() }
                }
            }
            try {
                targetIn.copyTo(output)
            } catch (_: Exception) {
            } finally {
                up.interrupt()
                runCatching { channel.disconnect() }
            }
        } catch (e: Exception) {
            logger("SOCKS5: ${e.message}")
            runCatching { channel?.disconnect() }
        } finally {
            runCatching { client.close() }
        }
    }

    private fun readFully(input: InputStream, buffer: ByteArray) {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read < 0) throw EOFException()
            offset += read
        }
    }

    private fun skipFully(input: InputStream, count: Int) {
        var left = count
        val buffer = ByteArray(32)
        while (left > 0) {
            val read = input.read(buffer, 0, minOf(left, buffer.size))
            if (read < 0) throw EOFException()
            left -= read
        }
    }

    fun stop() {
        running = false
        runCatching { server.close() }
        synchronized(channels) {
            channels.forEach { runCatching { it.disconnect() } }
            channels.clear()
        }
    }
}
