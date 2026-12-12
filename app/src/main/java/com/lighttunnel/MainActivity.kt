package com.lighttunnel

import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.lighttunnel.core.CrashGuard
import com.lighttunnel.core.ProfileStore
import com.lighttunnel.core.TunnelState
import com.lighttunnel.service.TunnelController
import com.lighttunnel.ui.HomeScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashGuard.install(this)

        val store = ProfileStore(this)

        // Show the previous crash inside the log panel, so it can be copied.
        val lastCrash = CrashGuard.last(this)
        if (lastCrash != null) {
            TunnelState.setLogs(lastCrash.lines())
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF22D3EE),
                    onPrimary = Color(0xFF06222B),
                    background = Color(0xFF0B1220),
                    onBackground = Color(0xFFE7EEF8),
                    surface = Color(0xFF121C2E),
                    onSurface = Color(0xFFE7EEF8)
                )
            ) {
                val context = LocalContext.current
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        TunnelController.start(context)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HomeScreen(
                        initial = remember { store.load() },
                        onConnect = { profile ->
                            store.save(profile)
                            val prepare = VpnService.prepare(context)
                            if (prepare == null) {
                                TunnelController.start(context)
                            } else {
                                permissionLauncher.launch(prepare)
                            }
                        },
                        onDisconnect = { TunnelController.stop(context) }
                    )
                }
            }
        }
    }
}
