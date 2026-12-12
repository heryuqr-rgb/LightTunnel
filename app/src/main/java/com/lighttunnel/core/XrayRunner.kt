package com.lighttunnel.core

import android.content.Context
import java.io.File
import kotlin.concurrent.thread

/**
 * Runs the Xray core as a native executable.
 *
 * The binary is shipped as jniLibs/<abi>/libxray.so so Android extracts it
 * for us and it can be executed from the app native library directory.
 */
class XrayRunner(private val context: Context) {

    private var process: Process? = null
    private var configFile: File? = null

    fun start(profile: Profile): Int {
        if (profile.xrayLink.isBlank()) error("Link Xray belum diisi")

        val socksPort = 10808
        val config = XrayConfig.build(profile, socksPort)
        val file = File(context.filesDir, "xray-config.json")
        file.writeText(config)
        configFile = file

        val binary = File(context.applicationInfo.nativeLibraryDir, "libxray.so")
        if (!binary.exists()) {
            error("Core Xray tidak ada. Taruh libxray.so di app/src/main/jniLibs/<abi>/")
        }
        binary.setExecutable(true)

        val builder = ProcessBuilder(
            binary.absolutePath,
            "run",
            "-config",
            file.absolutePath
        )
        builder.redirectErrorStream(true)
        val proc = builder.start()
        process = proc

        thread(name = "xray-log", isDaemon = true) {
            try {
                proc.inputStream.bufferedReader().forEachLine { line ->
                    if (line.isNotBlank()) TunnelState.log("xray: $line")
                }
            } catch (_: Exception) {
            }
        }

        // Wait until the SOCKS port answers, at most 8 seconds.
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline) {
            if (!proc.isAlive) error("Core Xray berhenti. Cek log.")
            val ready = runCatching {
                java.net.Socket("127.0.0.1", socksPort).use { true }
            }.getOrDefault(false)
            if (ready) return socksPort
            Thread.sleep(250)
        }
        error("Core Xray tidak membuka port $socksPort")
    }

    fun stop() {
        runCatching { process?.destroy() }
        process = null
        runCatching { configFile?.delete() }
        configFile = null
    }
}
