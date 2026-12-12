package com.lighttunnel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lighttunnel.core.Mode
import com.lighttunnel.core.Profile
import com.lighttunnel.core.TunnelState

@Composable
fun HomeScreen(
    initial: Profile,
    onConnect: (Profile) -> Unit,
    onDisconnect: () -> Unit
) {
    var profile by remember { mutableStateOf(initial) }
    val running by TunnelState.running.collectAsStateWithLifecycle()
    val status by TunnelState.status.collectAsStateWithLifecycle()
    val logs by TunnelState.logs.collectAsStateWithLifecycle()
    var showLog by remember { mutableStateOf(logs.isNotEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "LightTunnel",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "v1.2",
            color = Color(0xFF6F819B),
            fontSize = 11.sp
        )
        Text(
            text = status,
            color = Color(0xFF8FA6C4),
            fontSize = 13.sp
        )

        ModeSwitch(
            mode = profile.mode,
            onMode = { profile = profile.copy(mode = it) }
        )

        if (profile.mode == Mode.SSH) {
            Field("Nama profil", profile.name, singleLine = true) {
                profile = profile.copy(name = it)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Host SSH", profile.server, Modifier.weight(2f), singleLine = true) {
                    profile = profile.copy(server = it)
                }
                Field(
                    "Port",
                    profile.port.toString(),
                    Modifier.weight(1f),
                    number = true
                ) {
                    profile = profile.copy(port = it.toIntOrNull() ?: 0)
                }
            }
            Field("Username", profile.username, singleLine = true) {
                profile = profile.copy(username = it)
            }
            Field("Password", profile.password, singleLine = true, password = true) {
                profile = profile.copy(password = it)
            }

            Text("Proxy HTTP (opsional)", color = Color(0xFF8FA6C4), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Host proxy", profile.proxyHost, Modifier.weight(2f), singleLine = true) {
                    profile = profile.copy(proxyHost = it)
                }
                Field(
                    "Port",
                    profile.proxyPort.toString(),
                    Modifier.weight(1f),
                    number = true
                ) {
                    profile = profile.copy(proxyPort = it.toIntOrNull() ?: 0)
                }
            }

            Field(
                "Payload / SNI",
                profile.payload,
                minLines = 4,
                hint = "Token: [host] [port] [host_port] [crlf]"
            ) {
                profile = profile.copy(payload = it)
            }
        } else {
            Field(
                "Link Xray",
                profile.xrayLink,
                minLines = 4,
                hint = "vless://, trojan:// atau vmess://"
            ) {
                profile = profile.copy(xrayLink = it)
            }
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = { if (running) onDisconnect() else onConnect(profile) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = if (running) {
                ButtonDefaults.buttonColors(containerColor = Color(0xFFE5484D))
            } else {
                ButtonDefaults.buttonColors()
            }
        ) {
            Text(
                text = if (running) "Putuskan" else "Sambungkan",
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = { showLog = !showLog },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (showLog) "Sembunyikan log" else "Lihat log")
        }

        if (showLog) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Column(
                    modifier = Modifier
                        .height(220.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    if (logs.isEmpty()) {
                        Text("Belum ada log.", color = Color(0xFF7C8CA5), fontSize = 12.sp)
                    }
                    logs.forEach { line ->
                        Text(
                            text = line,
                            color = Color(0xFFA5C8E4),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        Text(
            text = "Lalu lintas aplikasi lain lewat tunnel. Aplikasi ini sendiri " +
                "dikecualikan agar tidak terjadi loop.",
            color = Color(0xFF6F819B),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun ModeSwitch(mode: Mode, onMode: (Mode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF121C2E), RoundedCornerShape(14.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeTab("SSH + Payload", mode == Mode.SSH, Modifier.weight(1f)) {
            onMode(Mode.SSH)
        }
        ModeTab("Xray", mode == Mode.XRAY, Modifier.weight(1f)) {
            onMode(Mode.XRAY)
        }
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
        )
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else Color(0xFF9FB2CC)
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    singleLine: Boolean = false,
    minLines: Int = 1,
    number: Boolean = false,
    password: Boolean = false,
    hint: String? = null,
    onChange: (String) -> Unit
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(label) },
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = if (password) {
                PasswordVisualTransformation()
            } else {
                androidx.compose.ui.text.input.VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (number) KeyboardType.Number else KeyboardType.Text
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (hint != null && hint.isNotBlank()) {
            Text(
                text = hint,
                color = Color(0xFF6F819B),
                fontSize = 10.sp,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
    }
}
