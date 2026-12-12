package com.lighttunnel.core

import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import java.util.Properties

/**
 * SSH tunnel engine: optional HTTP proxy payload handshake, then an SSH
 * session that feeds a local SOCKS5 port.
 */
class SshTunnel(
    private val profile: Profile,
    private val logger: (String) -> Unit
) {

    private var session: Session? = null
    private var bridge: PayloadBridge? = null
    private var socks: Socks5Server? = null

    /** Connects and returns the local SOCKS5 port. */
    fun start(): Int {
        if (profile.server.isBlank()) error("Server SSH belum diisi")
        if (profile.username.isBlank()) error("Username SSH belum diisi")

        var connectHost = profile.server
        var connectPort = profile.port

        if (profile.proxyHost.isNotBlank()) {
            val payloadBridge = PayloadBridge(
                proxyHost = profile.proxyHost,
                proxyPort = profile.proxyPort,
                payloadTemplate = profile.payload,
                targetHost = profile.server,
                targetPort = profile.port,
                logger = logger
            )
            payloadBridge.start()
            bridge = payloadBridge
            connectHost = "127.0.0.1"
            connectPort = payloadBridge.port
        }

        logger("Menyambung SSH ${profile.server}:${profile.port}...")
        val jsch = JSch()
        val sshSession = jsch.getSession(profile.username, connectHost, connectPort)
        sshSession.setPassword(profile.password)
        val config = Properties()
        config["StrictHostKeyChecking"] = "no"
        config["PreferredAuthentications"] = "password,keyboard-interactive"
        config["ServerAliveInterval"] = "30"
        sshSession.setConfig(config)
        sshSession.connect(20000)
        session = sshSession
        logger("SSH tersambung")

        val socksServer = Socks5Server(sshSession) { logger(it) }
        socksServer.start()
        socks = socksServer
        return socksServer.port
    }

    fun stop() {
        runCatching { socks?.stop() }
        socks = null
        runCatching { session?.disconnect() }
        session = null
        runCatching { bridge?.stop() }
        bridge = null
    }
}
