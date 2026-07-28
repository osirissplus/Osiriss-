package com.example.data.repository

import com.example.data.db.*
import kotlinx.coroutines.flow.Flow

class VpnRepository(private val dao: VpnDao) {

    val allServers: Flow<List<VpnServerEntity>> = dao.getAllServers()
    val speedHistory: Flow<List<SpeedTestRecordEntity>> = dao.getSpeedHistory()
    val splitTunnelApps: Flow<List<SplitTunnelAppEntity>> = dao.getSplitTunnelApps()
    val settings: Flow<VpnSettingsEntity?> = dao.getSettings()

    suspend fun seedDefaultDataIfEmpty() {
        val defaultServers = listOf(
            VpnServerEntity("us_east_1", "United States", "US", "New York", "104.28.16.88", 18, 32, true, "wg_key_us_east_1", true),
            VpnServerEntity("us_west_1", "United States", "US", "Los Angeles", "104.28.19.102", 34, 45, false, "wg_key_us_west_1"),
            VpnServerEntity("sg_central", "Singapore", "SG", "Singapore City", "139.99.120.4", 24, 28, true, "wg_key_sg_central", true),
            VpnServerEntity("jp_tokyo", "Japan", "JP", "Tokyo", "153.122.0.12", 29, 38, true, "wg_key_jp_tokyo"),
            VpnServerEntity("mm_yangon", "Myanmar", "MM", "Yangon", "103.88.22.10", 12, 18, true, "wg_key_mm_yangon", true),
            VpnServerEntity("de_frankfurt", "Germany", "DE", "Frankfurt", "185.220.101.5", 42, 52, false, "wg_key_de_frankfurt"),
            VpnServerEntity("uk_london", "United Kingdom", "GB", "London", "185.220.102.8", 48, 61, false, "wg_key_uk_london"),
            VpnServerEntity("au_sydney", "Australia", "AU", "Sydney", "139.99.145.22", 65, 41, false, "wg_key_au_sydney"),
            VpnServerEntity("nl_amsterdam", "Netherlands", "NL", "Amsterdam", "185.220.103.11", 39, 29, true, "wg_key_nl_amsterdam"),
            VpnServerEntity("ca_toronto", "Canada", "CA", "Toronto", "142.44.200.19", 26, 35, false, "wg_key_ca_toronto"),
            VpnServerEntity("fr_paris", "France", "FR", "Paris", "185.220.104.20", 44, 48, false, "wg_key_fr_paris"),
            VpnServerEntity("in_mumbai", "India", "IN", "Mumbai", "103.21.126.9", 31, 55, false, "wg_key_in_mumbai")
        )
        dao.insertServers(defaultServers)

        // Seed initial settings if none exists
        val defaultSettings = VpnSettingsEntity(
            id = 1,
            selectedServerId = "us_east_1",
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

    suspend fun updateSettings(settings: VpnSettingsEntity) {
        dao.saveSettings(settings)
    }
}
