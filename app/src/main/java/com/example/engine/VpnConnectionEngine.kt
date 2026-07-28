package com.example.engine

import com.example.data.db.VpnServerEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class VpnStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING
}

data class VpnSessionStats(
    val durationSeconds: Long = 0,
    val currentDownloadKbps: Float = 0f,
    val currentUploadKbps: Float = 0f,
    val totalDownloadedMB: Float = 0f,
    val totalUploadedMB: Float = 0f,
    val packetsEncrypted: Long = 0,
    val handshakeAgeSeconds: Int = 0,
    val virtualIp: String = "10.200.0.4",
    val externalMaskedIp: String = "185.220.101.44"
)

class VpnConnectionEngine {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var telemetryJob: Job? = null

    private val _status = MutableStateFlow(VpnStatus.DISCONNECTED)
    val status: StateFlow<VpnStatus> = _status.asStateFlow()

    private val _activeServer = MutableStateFlow<VpnServerEntity?>(null)
    val activeServer: StateFlow<VpnServerEntity?> = _activeServer.asStateFlow()

    private val _stats = MutableStateFlow(VpnSessionStats())
    val stats: StateFlow<VpnSessionStats> = _stats.asStateFlow()

    fun connect(server: VpnServerEntity) {
        if (_status.value != VpnStatus.DISCONNECTED) return
        _activeServer.value = server

        scope.launch {
            _status.value = VpnStatus.CONNECTING
            delay(1200) // Simulate WireGuard Handshake & Key Exchange
            _status.value = VpnStatus.CONNECTED
            startTelemetry(server)
        }
    }

    fun disconnect() {
        if (_status.value != VpnStatus.CONNECTED && _status.value != VpnStatus.CONNECTING) return

        scope.launch {
            _status.value = VpnStatus.DISCONNECTING
            telemetryJob?.cancel()
            delay(800)
            _status.value = VpnStatus.DISCONNECTED
            _stats.value = VpnSessionStats()
        }
    }

    private fun startTelemetry(server: VpnServerEntity) {
        telemetryJob?.cancel()
        var seconds = 0L
        var totalDownMB = 0f
        var totalUpMB = 0f
        var totalPackets = 1000L

        telemetryJob = scope.launch {
            val baseIp = server.ipAddress
            val externalIp = "185.${Random.nextInt(100, 250)}.${Random.nextInt(10, 200)}.${Random.nextInt(2, 250)}"

            while (_status.value == VpnStatus.CONNECTED) {
                delay(1000)
                seconds++
                val downRate = Random.nextFloat() * 18000f + 5000f // 5MB/s - 23MB/s
                val upRate = Random.nextFloat() * 4000f + 1000f // 1MB/s - 5MB/s

                totalDownMB += (downRate / 8000f)
                totalUpMB += (upRate / 8000f)
                totalPackets += Random.nextLong(150, 450)

                _stats.value = VpnSessionStats(
                    durationSeconds = seconds,
                    currentDownloadKbps = downRate,
                    currentUploadKbps = upRate,
                    totalDownloadedMB = totalDownMB,
                    totalUploadedMB = totalUpMB,
                    packetsEncrypted = totalPackets,
                    handshakeAgeSeconds = (seconds % 120).toInt(),
                    virtualIp = "10.200.0.${Random.nextInt(2, 250)}",
                    externalMaskedIp = externalIp
                )
            }
        }
    }
}
