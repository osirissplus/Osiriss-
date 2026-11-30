package com.example.ui.viewmodels

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.*
import com.example.data.localization.LanguageManager
import com.example.data.repository.VpnRepository
import com.example.engine.VpnConnectionEngine
import com.example.engine.VpnSessionStats
import com.example.engine.VpnStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

data class SpeedTestState(
    val isTesting: Boolean = false,
    val progress: Float = 0f, // 0 to 1
    val stage: String = "IDLE", // IDLE, LATENCY, DOWNLOAD, UPLOAD, COMPLETE
    val currentDownloadMbps: Float = 0f,
    val currentUploadMbps: Float = 0f,
    val latencyMs: Int = 0,
    val jitterMs: Int = 0
)

class VpnViewModel(
    private val repository: VpnRepository,
    val engine: VpnConnectionEngine = VpnConnectionEngine()
) : ViewModel() {

    val vpnStatus: StateFlow<VpnStatus> = engine.status
    val activeServer: StateFlow<VpnServerEntity?> = engine.activeServer
    val sessionStats: StateFlow<VpnSessionStats> = engine.stats
    val permissionIntent: StateFlow<Intent?> = engine.permissionIntent
    val vpnError: StateFlow<String?> = engine.error

    val servers: StateFlow<List<VpnServerEntity>> = repository.allServers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speedHistory: StateFlow<List<SpeedTestRecordEntity>> = repository.speedHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val splitApps: StateFlow<List<SplitTunnelAppEntity>> = repository.splitTunnelApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<VpnSettingsEntity> = repository.settings
        .map { it ?: VpnSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VpnSettingsEntity())

    private val _speedTestState = MutableStateFlow(SpeedTestState())
    val speedTestState: StateFlow<SpeedTestState> = _speedTestState.asStateFlow()

    private var speedTestJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedDefaultDataIfEmpty()
        }
    }

    fun toggleConnect(context: Context, server: VpnServerEntity?) {
        val targetServer = server ?: servers.value.firstOrNull { it.id == settings.value.selectedServerId } ?: servers.value.firstOrNull()
        if (targetServer == null) return

        if (vpnStatus.value == VpnStatus.DISCONNECTED) {
            engine.connect(context.applicationContext, targetServer)
        } else {
            engine.disconnect(context.applicationContext)
        }
    }

    fun onVpnPermissionGranted(context: Context) {
        engine.onPermissionGranted(context.applicationContext)
    }

    fun clearPermissionRequest() {
        engine.clearPermissionRequest()
    }

    fun saveServerCredentials(uuid: String, wsPath: String) {
        viewModelScope.launch {
            repository.updateServerCredentials("weeny_xray", uuid, wsPath)
        }
    }

    fun selectServer(context: Context, server: VpnServerEntity) {
        viewModelScope.launch {
            val currentSettings = settings.value
            repository.updateSettings(currentSettings.copy(selectedServerId = server.id))
            if (vpnStatus.value == VpnStatus.CONNECTED) {
                engine.disconnect(context.applicationContext)
                delay(600)
                engine.connect(context.applicationContext, server)
            }
        }
    }

    fun toggleFavorite(server: VpnServerEntity) {
        viewModelScope.launch {
            repository.toggleFavoriteServer(server.id, server.isFavorite)
        }
    }

    fun toggleKillSwitch(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(killSwitchEnabled = enabled))
        }
    }

    fun setLanguage(languageCode: String) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(languageCode = languageCode))
        }
    }

    fun toggleDarkMode(isDark: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(isDarkMode = isDark))
        }
    }

    fun updateWireguardConfig(mtu: Int, keyRotationMin: Int) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(wireguardMtu = mtu, keyRotationMinutes = keyRotationMin))
        }
    }

    fun getString(key: String): String {
        return LanguageManager.getString(key, settings.value.languageCode)
    }

    fun scanAndLoadApps(context: Context) {
        viewModelScope.launch {
            if (splitApps.value.isNotEmpty()) return@launch
            val pm = context.packageManager
            val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val appEntities = packages.mapNotNull { appInfo ->
                val name = pm.getApplicationLabel(appInfo).toString()
                val pkg = appInfo.packageName
                if (pkg != context.packageName) {
                    SplitTunnelAppEntity(
                        packageName = pkg,
                        appName = name,
                        isBypassed = false
                    )
                } else null
            }.take(30) // Take a curated top list for responsiveness
            repository.saveSplitApps(appEntities)
        }
    }

    fun toggleSplitAppBypass(packageName: String, currentBypassed: Boolean) {
        viewModelScope.launch {
            repository.updateSplitApp(packageName, !currentBypassed)
        }
    }

    fun runSpeedTest() {
        if (_speedTestState.value.isTesting) return

        speedTestJob = viewModelScope.launch {
            val targetServer = activeServer.value?.country ?: "US Server"
            _speedTestState.value = SpeedTestState(isTesting = true, progress = 0.1f, stage = "LATENCY")

            delay(600)
            val ping = Random.nextInt(12, 45)
            val jitter = Random.nextInt(2, 8)
            _speedTestState.value = _speedTestState.value.copy(
                progress = 0.3f,
                stage = "DOWNLOAD",
                latencyMs = ping,
                jitterMs = jitter
            )

            // Download simulation
            var down = 10f
            for (i in 1..10) {
                delay(200)
                down += Random.nextFloat() * 18f
                val p = 0.3f + (i * 0.035f)
                _speedTestState.value = _speedTestState.value.copy(
                    progress = p,
                    currentDownloadMbps = down
                )
            }

            _speedTestState.value = _speedTestState.value.copy(
                progress = 0.65f,
                stage = "UPLOAD"
            )

            // Upload simulation
            var up = 5f
            for (i in 1..10) {
                delay(200)
                up += Random.nextFloat() * 8f
                val p = 0.65f + (i * 0.035f)
                _speedTestState.value = _speedTestState.value.copy(
                    progress = p,
                    currentUploadMbps = up
                )
            }

            _speedTestState.value = _speedTestState.value.copy(
                isTesting = false,
                progress = 1.0f,
                stage = "COMPLETE"
            )

            // Save record to DB
            repository.addSpeedRecord(
                SpeedTestRecordEntity(
                    serverName = targetServer,
                    downloadMbps = down,
                    uploadMbps = up,
                    pingMs = ping,
                    jitterMs = jitter
                )
            )
        }
    }
}

class VpnViewModelFactory(private val repository: VpnRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VpnViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VpnViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
