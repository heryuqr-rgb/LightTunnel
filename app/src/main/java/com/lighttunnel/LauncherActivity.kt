package com.lighttunnel

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.lighttunnel.core.CrashGuard

/**
 * Lightweight launcher. It uses plain Android views only, so it can still open
 * and show the last crash report when the main screen cannot start.
 */
class LauncherActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val crash = CrashGuard.last(this)
        if (crash == null) {
            openMain()
            return
        }
        showCrash(crash)
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showCrash(crash: String) {
        val pad = (16 * resources.displayMetrics.density).toInt()

        val title = TextView(this).apply {
            text = "Aplikasi berhenti saat dibuka"
            setTextColor(Color.parseColor("#22D3EE"))
            textSize = 17f
            setPadding(0, 0, 0, pad)
        }

        val body = TextView(this).apply {
            text = crash
            setTextColor(Color.parseColor("#E7EEF8"))
            textSize = 10f
            typeface = Typeface.MONOSPACE
            movementMethod = ScrollingMovementMethod()
        }

        val scroll = ScrollView(this).apply { addView(body) }

        val copy = Button(this).apply {
            text = "Salin teks"
            setOnClickListener {
                val manager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                manager.setPrimaryClip(ClipData.newPlainText("crash", crash))
            }
        }

        val clear = Button(this).apply {
            text = "Hapus dan coba lagi"
            setOnClickListener {
                CrashGuard.clear(this@LauncherActivity)
                openMain()
            }
        }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(
                copy,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(
                clear,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B1220"))
            setPadding(pad, pad, pad, pad)
            addView(title)
            addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(buttons)
        }

        setContentView(root)
    }
}
