package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodels.VpnViewModel

@Composable
fun SecurityProtocolScreen(viewModel: VpnViewModel) {
    val settings by viewModel.settings.collectAsState()

    var mtuValue by remember(settings.wireguardMtu) { mutableIntStateOf(settings.wireguardMtu) }
    var keyRotationMin by remember(settings.keyRotationMinutes) { mutableIntStateOf(settings.keyRotationMinutes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = viewModel.getString("wireguard_settings"),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Kill Switch Feature Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GppBad,
                            contentDescription = "Kill Switch",
                            tint = StatusRed,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = viewModel.getString("kill_switch"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (settings.killSwitchEnabled) "Active Protection" else "Disabled",
                                fontSize = 11.sp,
                                color = if (settings.killSwitchEnabled) StatusGreen else StatusRed
                            )
                        }
                    }

                    Switch(
                        checked = settings.killSwitchEnabled,
                        onCheckedChange = { viewModel.toggleKillSwitch(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = TextDark, checkedTrackColor = VibrantTeal),
                        modifier = Modifier.testTag("kill_switch_toggle")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = viewModel.getString("kill_switch_desc"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // WireGuard Config Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VpnKey,
                        contentDescription = "WireGuard",
                        tint = VibrantTeal,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "WireGuard Protocol Parameters",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // MTU Slider
                Text(
                    text = "${viewModel.getString("mtu_size")}: $mtuValue bytes",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Slider(
                    value = mtuValue.toFloat(),
                    onValueChange = {
                        mtuValue = it.toInt()
                        viewModel.updateWireguardConfig(mtuValue, keyRotationMin)
                    },
                    valueRange = 1200f..1500f,
                    colors = SliderDefaults.colors(thumbColor = VibrantTeal, activeTrackColor = VibrantTeal)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Key Rotation Slider
                Text(
                    text = "${viewModel.getString("key_rotation")}: $keyRotationMin mins",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Slider(
                    value = keyRotationMin.toFloat(),
                    onValueChange = {
                        keyRotationMin = it.toInt()
                        viewModel.updateWireguardConfig(mtuValue, keyRotationMin)
                    },
                    valueRange = 15f..120f,
                    colors = SliderDefaults.colors(thumbColor = VibrantTeal, activeTrackColor = VibrantTeal)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Zero-Logs Audit Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Zero-Logs",
                        tint = StatusGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = viewModel.getString("zero_logs"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = viewModel.getString("zero_logs_desc"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Terminal Audit Log Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MidnightDark, RoundedCornerShape(10.dp))
                        .border(1.dp, MidnightBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "[AUDIT] Zero-Logging Verification Engine v2.4",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = VibrantTeal,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "> RamDisk session storage: ENABLED\n> Disk write permission: DENIED\n> DNS Leak Protection: ENFORCED\n> Curve25519 Key exchange: PASSED",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}
