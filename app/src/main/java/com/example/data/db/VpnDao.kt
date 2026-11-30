package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VpnDao {
    @Query("SELECT * FROM vpn_servers ORDER BY isFavorite DESC, pingMs ASC")
    fun getAllServers(): Flow<List<VpnServerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServers(servers: List<VpnServerEntity>)

    @Query("UPDATE vpn_servers SET isFavorite = :isFavorite WHERE id = :serverId")
    suspend fun updateFavorite(serverId: String, isFavorite: Boolean)

    @Query("SELECT * FROM vpn_servers WHERE id = :serverId LIMIT 1")
    suspend fun getServerById(serverId: String): VpnServerEntity?

    @Query("UPDATE vpn_servers SET vlessUuid = :uuid, wsPath = :wsPath WHERE id = :serverId")
    suspend fun updateServerCredentials(serverId: String, uuid: String, wsPath: String)

    @Query("SELECT * FROM speed_test_records ORDER BY timestamp DESC LIMIT 20")
    fun getSpeedHistory(): Flow<List<SpeedTestRecordEntity>>

    @Insert
    suspend fun insertSpeedRecord(record: SpeedTestRecordEntity)

    @Query("SELECT * FROM split_tunnel_apps ORDER BY appName ASC")
    fun getSplitTunnelApps(): Flow<List<SplitTunnelAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplitTunnelApps(apps: List<SplitTunnelAppEntity>)

    @Query("UPDATE split_tunnel_apps SET isBypassed = :isBypassed WHERE packageName = :packageName")
    suspend fun updateSplitTunnelApp(packageName: String, isBypassed: Boolean)

    @Query("SELECT * FROM vpn_settings WHERE id = 1")
    fun getSettings(): Flow<VpnSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: VpnSettingsEntity)
}
