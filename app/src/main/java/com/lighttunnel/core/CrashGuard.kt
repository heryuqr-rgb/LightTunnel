package com.lighttunnel.core

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Menyimpan jejak crash terakhir ke file, lalu menampilkannya di layar log
 * saat aplikasi dibuka lagi. Berguna di HP yang tidak punya adb.
 */
object CrashGuard {

    private const val FILE_NAME = "last-crash.txt"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { save(app, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    fun save(context: Context, error: Throwable) {
        val buffer = StringWriter()
        error.printStackTrace(PrintWriter(buffer))
        runCatching {
            File(context.filesDir, FILE_NAME).writeText(buffer.toString())
        }
    }

    fun last(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        return runCatching { if (file.exists()) file.readText() else null }.getOrNull()
    }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }
}
