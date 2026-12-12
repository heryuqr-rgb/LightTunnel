package com.lighttunnel.core

import kotlinx.coroutines.flow.MutableStateFlow

/** Shared state between the VPN service and the UI. */
object TunnelState {

    val running = MutableStateFlow(false)
    val status = MutableStateFlow("Terputus")
    val logs = MutableStateFlow<List<String>>(emptyList())

    fun setRunning(value: Boolean) {
        running.value = value
        if (!value) status.value = "Terputus"
    }

    fun setStatus(text: String) {
        status.value = text
        log(text)
    }

    fun setLogs(lines: List<String>) {
        logs.value = lines.takeLast(250)
    }

    fun log(line: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
            .format(java.util.Date())
        logs.value = (logs.value + "$time  $line").takeLast(250)
    }
}
