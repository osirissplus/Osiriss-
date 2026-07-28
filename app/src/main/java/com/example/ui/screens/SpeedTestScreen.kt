package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.SpeedTestRecordEntity
import com.example.ui.theme.*
import com.example.ui.viewmodels.VpnViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpeedTestScreen(viewModel: VpnViewModel) {
    val speedState by viewModel.speedTestState.collectAsState()
    val speedHistory by viewModel.speedHistory.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = viewModel.getString("speed_test"),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Speed Test Gauge Container
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Arc Gauge Canvas
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(220.dp)
                ) {
                    SpeedGaugeCanvas(
                        value = if (speedState.stage == "DOWNLOAD") speedState.currentDownloadMbps else speedState.currentUploadMbps,
                        maxVal = 100f
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = speedState.stage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = VibrantTeal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (speedState.stage) {
                                "DOWNLOAD" -> "${speedState.currentDownloadMbps.format(1)}"
                                "UPLOAD" -> "${speedState.currentUploadMbps.format(1)}"
                                else -> if (speedState.currentDownloadMbps > 0) "${speedState.currentDownloadMbps.format(1)}" else "0.0"
                            },
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mbps",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Ping & Jitter Summary Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricBadge(
                        label = viewModel.getString("latency"),
                        value = "${speedState.latencyMs} ms",
                        icon = Icons.Default.Speed
                    )
                    MetricBadge(
                        label = viewModel.getString("jitter"),
                        value = "${speedState.jitterMs} ms",
                        icon = Icons.Default.NetworkCheck
                    )
                    MetricBadge(
                        label = viewModel.getString("download"),
                        value = "${speedState.currentDownloadMbps.format(1)} M",
                        icon = Icons.Default.ArrowDownward
                    )
                    MetricBadge(
                        label = viewModel.getString("upload"),
                        value = "${speedState.currentUploadMbps.format(1)} M",
                        icon = Icons.Default.ArrowUpward
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Start Test Action Button
                Button(
                    onClick = { viewModel.runSpeedTest() },
                    enabled = !speedState.isTesting,
                    colors = ButtonDefaults.buttonColors(containerColor = VibrantTeal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_speed_test_button")
                ) {
                    if (speedState.isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = TextDark,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(viewModel.getString("testing"), color = TextDark, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run Test", tint = TextDark)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(viewModel.getString("start_speed_test"), color = TextDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // History Log Section
        Text(
            text = "Test Records History",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (speedHistory.isEmpty()) {
            Text(
                text = "No speed test records yet. Tap 'Start Performance Test' above.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 16.dp)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(speedHistory) { record ->
                    SpeedHistoryCard(record = record)
                }
            }
        }
    }
}

@Composable
fun SpeedGaugeCanvas(value: Float, maxVal: Float = 100f) {
    val progress = (value / maxVal).coerceIn(0f, 1f)
    val sweepAngle = 240f
    val startAngle = 150f

    val transition = rememberInfiniteTransition(label = "needle")
    val needleAngle by transition.animateFloat(
        initialValue = startAngle + (progress * sweepAngle),
        targetValue = startAngle + (progress * sweepAngle),
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "needleAngle"
    )

    val activeColor = VibrantTeal
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 16.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
        val arcSize = Size(diameter, diameter)

        // Background Track Arc
        drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Progress Arc
        drawArc(
            brush = Brush.sweepGradient(
                listOf(VibrantTeal, ElectricBlue, CyanGlow)
            ),
            startAngle = startAngle,
            sweepAngle = sweepAngle * progress,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun MetricBadge(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = VibrantTeal,
            modifier = Modifier.size(16.dp)
        )
        Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun SpeedHistoryCard(record: SpeedTestRecordEntity) {
    val dateStr = remember(record.timestamp) {
        val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        sdf.format(Date(record.timestamp))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = record.serverName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$dateStr • Ping: ${record.pingMs}ms",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                Text(
                    text = "⬇ ${record.downloadMbps.format(1)}M",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = StatusGreen,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "⬆ ${record.uploadMbps.format(1)}M",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ElectricBlue
                )
            }
        }
    }
}
