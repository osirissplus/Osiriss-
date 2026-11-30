package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.core.content.ContextCompat
import com.example.data.db.VpnServerEntity
import com.example.service.OsirissVpnService
import core.Core
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class VpnStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING
}

/**
 * v1 telemetry is honest on purpose: only the connection duration is real.
 * Speeds and IPs are unknown to the app in this version, so they stay 0/blank
 * instead of the fake numbers the old demo showed.
 */
data class VpnSessionStats(
    val durationSeconds: Long = 0,
    val currentDownloadKbps: Float = 0f,
    val currentUploadKbps: Float = 0f,
    val totalDownloadedMB: Float = 0f,
    val totalUploadedMB: Float = 0f,
    val packetsEncrypted: Long = 0,
    val handshakeAgeSeconds: Int = 0,
    val virtualIp: String = "10.8.0.2",
    val externalMaskedIp: String = ""
)

class VpnConnectionEngine {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var telemetryJob: Job? = null
    private var connectJob: Job? = null

    private val _status = MutableStateFlow(VpnStatus.DISCONNECTED)
    val status: StateFlow<VpnStatus> = _status.asStateFlow()

    private val _activeServer = MutableStateFlow<VpnServerEntity?>(null)
    val activeServer: StateFlow<VpnServerEntity?> = _activeServer.asStateFlow()

    private val _stats = MutableStateFlow(VpnSessionStats())
    val stats: StateFlow<VpnSessionStats> = _stats.asStateFlow()

    /** Set when VpnService.prepare() returns an intent the UI must launch. */
    private val _permissionIntent = MutableStateFlow<Intent?>(null)
    val permissionIntent: StateFlow<Intent?> = _permissionIntent.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun connect(context: Context, server: VpnServerEntity) {
        if (_status.value != VpnStatus.DISCONNECTED) return
        _error.value = null
        if (server.vlessUuid.isBlank() || server.wsPath.isBlank()) {
            _error.value = "Server key not set — enter the UUID and path in Settings first."
            return
        }
        _activeServer.value = server
        _status.value = VpnStatus.CONNECTING

        connectJob = scope.launch {
            // First run (or after a revoke) Android shows a system consent dialog.
            val prepareIntent = VpnService.prepare(context)
            if (prepareIntent != null) {
                _permissionIntent.value = prepareIntent
                return@launch
            }
            startService(context, server)
            var waitedMs = 0
            while (waitedMs < 20_000) {
                delay(500)
                waitedMs += 500
                if (Core.isRunning()) {
                    _status.value = VpnStatus.CONNECTED
                    startTelemetry()
                    return@launch
                }
                if (_status.value != VpnStatus.CONNECTING) return@launch
            }
            _error.value = "Connection timed out — the server may be asleep (it wakes on request, try again)."
            disconnect(context)
        }
    }

    /** Called by the UI after the user accepts the system VPN dialog. */
    fun onPermissionGranted(context: Context) {
        _permissionIntent.value = null
        val server = _activeServer.value ?: return
        _status.value = VpnStatus.DISCONNECTED
        connect(context, server)
    }

    fun clearPermissionRequest() {
        _permissionIntent.value = null
        if (_status.value == VpnStatus.CONNECTING) {
            _status.value = VpnStatus.DISCONNECTED
        }
    }

    private fun startService(context: Context, server: VpnServerEntity) {
        val intent = Intent(context, OsirissVpnService::class.java).apply {
            action = OsirissVpnService.ACTION_START
            putExtra(OsirissVpnService.EXTRA_HOST, server.host)
            putExtra(OsirissVpnService.EXTRA_PORT, server.port)
            putExtra(OsirissVpnService.EXTRA_UUID, server.vlessUuid)
            putExtra(OsirissVpnService.EXTRA_WS_PATH, server.wsPath)
            putExtra(OsirissVpnService.EXTRA_USE_TLS, server.useTls)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun disconnect(context: Context? = null) {
        connectJob?.cancel()
        telemetryJob?.cancel()
        if (_status.value == VpnStatus.DISCONNECTED) return
        _status.value = VpnStatus.DISCONNECTING
        scope.launch {
            context?.let {
                val intent = Intent(it, OsirissVpnService::class.java).apply {
                    action = OsirissVpnService.ACTION_STOP
                }
                it.stopService(intent)
            }
            delay(300)
            _status.value = VpnStatus.DISCONNECTED
            _stats.value = VpnSessionStats()
        }
    }

    private fun startTelemetry() {
        telemetryJob?.cancel()
        var seconds = 0L
        telemetryJob = scope.launch {
            while (_status.value == VpnStatus.CONNECTED) {
                delay(1000)
                seconds++
                _stats.value = VpnSessionStats(durationSeconds = seconds)
            }
        }
    }
}
