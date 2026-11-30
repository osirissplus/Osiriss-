package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vpn_servers")
data class VpnServerEntity(
    @PrimaryKey val id: String,
    val country: String,
    val countryCode: String,
    val city: String,
    val ipAddress: String,
    val pingMs: Int,
    val loadPercentage: Int,
    val isRecommended: Boolean = false,
    val wireguardPublicKey: String,
    val isFavorite: Boolean = false,
    // Real tunnel fields (Xray VLESS over WebSocket). The UUID and WS path are
    // secrets: they are entered once in Settings, never baked into the repo.
    val host: String = "",
    val port: Int = 443,
    val vlessUuid: String = "",
    val wsPath: String = "",
    val useTls: Boolean = true
)

@Entity(tableName = "speed_test_records")
data class SpeedTestRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val serverName: String,
    val downloadMbps: Float,
    val uploadMbps: Float,
    val pingMs: Int,
    val jitterMs: Int
)

@Entity(tableName = "split_tunnel_apps")
data class SplitTunnelAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isBypassed: Boolean = false
)

@Entity(tableName = "vpn_settings")
data class VpnSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val selectedServerId: String = "weeny_xray",
    val killSwitchEnabled: Boolean = true,
    val autoConnectBoot: Boolean = false,
    val wireguardMtu: Int = 1420,
    val keyRotationMinutes: Int = 60,
    val languageCode: String = "en", // "en" or "my" for Burmese
    val isDarkMode: Boolean = true,
    val blockTrackers: Boolean = true
)
