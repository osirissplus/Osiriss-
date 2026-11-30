package com.example.data.repository

import com.example.data.db.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class VpnRepository(private val dao: VpnDao) {

    val allServers: Flow<List<VpnServerEntity>> = dao.getAllServers()
    val speedHistory: Flow<List<SpeedTestRecordEntity>> = dao.getSpeedHistory()
    val splitTunnelApps: Flow<List<SplitTunnelAppEntity>> = dao.getSplitTunnelApps()
    val settings: Flow<VpnSettingsEntity?> = dao.getSettings()

    suspend fun seedDefaultDataIfEmpty() {
        // Seed ONLY when the table is empty. Re-seeding on every launch would
        // wipe the server key (UUID / WS path) the user entered in Settings.
        val existing = dao.getAllServers().first()
        if (existing.isEmpty()) {
            dao.insertServers(
                listOf(
                    VpnServerEntity(
                        id = "weeny_xray",
                        country = "Personal Server",
                        countryCode = "PS",
                        city = "weeny cloud",
                        ipAddress = "xray-7qkh.onweeny.com",
                        pingMs = 0,
                        loadPercentage = 0,
                        isRecommended = true,
                        wireguardPublicKey = "",
                        isFavorite = true,
                        host = "xray-7qkh.onweeny.com",
                        port = 443,
                        // vlessUuid + wsPath stay EMPTY here on purpose: they are
                        // secrets, entered once in Settings, never in the repo.
                        vlessUuid = "",
                        wsPath = "",
                        useTls = true
                    )
                )
            )
        }

        // Seed initial settings only if none exists (never overwrite the
        // user's language / server choice on later launches).
        if (dao.getSettings().first() == null) {
            val defaultSettings = VpnSettingsEntity(
                id = 1,
                selectedServerId = "weeny_xray",
                killSwitchEnabled = true,
                autoConnectBoot = false,
                wireguardMtu = 1420,
                keyRotationMinutes = 60,
                languageCode = "en",
                isDarkMode = true,
                blockTrackers = true
            )
            dao.saveSettings(defaultSettings)
        }
    }

    suspend fun toggleFavoriteServer(serverId: String, currentFavorite: Boolean) {
        dao.updateFavorite(serverId, !currentFavorite)
    }

    suspend fun addSpeedRecord(record: SpeedTestRecordEntity) {
        dao.insertSpeedRecord(record)
    }

    suspend fun saveSplitApps(apps: List<SplitTunnelAppEntity>) {
        dao.insertSplitTunnelApps(apps)
    }

    suspend fun updateSplitApp(packageName: String, isBypassed: Boolean) {
        dao.updateSplitTunnelApp(packageName, isBypassed)
    }

    suspend fun updateServerCredentials(serverId: String, uuid: String, wsPath: String) {
        dao.updateServerCredentials(serverId, uuid.trim(), wsPath.trim())
    }

    suspend fun updateSettings(settings: VpnSettingsEntity) {
        dao.saveSettings(settings)
    }
}
