package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import core.Core

/**
 * Real VPN tunnel service. Builds the TUN interface, hands its file
 * descriptor to the Go tunnel core (Xray VLESS + tun2socks), and keeps
 * the tunnel alive as a foreground service.
 *
 * The app's own package is disallowed from the TUN so the Go core's own
 * sockets (Xray -> server) bypass the tunnel and cannot loop back into it.
 */
class OsirissVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.example.action.START_VPN"
        const val ACTION_STOP = "com.example.action.STOP_VPN"
        const val EXTRA_HOST = "extra_host"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_UUID = "extra_uuid"
        const val EXTRA_WS_PATH = "extra_ws_path"
        const val EXTRA_USE_TLS = "extra_use_tls"

        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "osiriss_vpn"
    }

    private var tunFd: ParcelFileDescriptor? = null
    private var worker: Thread? = null

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Osiriss VPN",
            NotificationManager.IMPORTANCE_LOW
        )
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                stopSelf()
            }
            ACTION_START -> {
                if (intent != null) startTunnelAsync(intent)
            }
        }
        return START_NOT_STICKY
    }

    private fun startTunnelAsync(intent: Intent) {
        val host = intent.getStringExtra(EXTRA_HOST).orEmpty()
        val port = intent.getIntExtra(EXTRA_PORT, 443)
        val uuid = intent.getStringExtra(EXTRA_UUID).orEmpty()
        val wsPath = intent.getStringExtra(EXTRA_WS_PATH).orEmpty()
        val useTls = intent.getBooleanExtra(EXTRA_USE_TLS, true)
        if (host.isBlank() || uuid.isBlank() || wsPath.isBlank()) {
            stopSelf()
            return
        }

        worker = Thread {
            try {
                startForeground(NOTIFICATION_ID, buildNotification("Osiriss VPN — connecting…"))
                val builder = Builder()
                    .setSession("Osiriss VPN")
                    .addAddress("10.8.0.2", 24)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer("8.8.8.8")
                    .addDnsServer("1.1.1.1")
                try {
                    builder.addDisallowedApplication(packageName)
                } catch (_: Exception) {
                    // Some devices refuse this; the tunnel still works, the
                    // Go core's own traffic just also enters the TUN.
                }
                val pfd = builder.establish()
                if (pfd == null) {
                    stopSelf()
                    return@Thread
                }
                tunFd = pfd
                val fd = pfd.detachFd()
                val error = Core.startVpn(fd.toLong(), buildXrayJson(host, port, uuid, wsPath, useTls))
                if (error.isNotEmpty()) {
                    stopTunnel()
                    stopSelf()
                    return@Thread
                }
                startForeground(NOTIFICATION_ID, buildNotification("Osiriss VPN — connected"))
            } catch (_: Exception) {
                stopTunnel()
                stopSelf()
            }
        }.also { it.start() }
    }

    private fun stopTunnel() {
        try {
            Core.stopVpn()
        } catch (_: Exception) {
        }
        try {
            tunFd?.close()
        } catch (_: Exception) {
        }
        tunFd = null
        worker?.interrupt()
        worker = null
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    /** Phone-side Xray config: local SOCKS in, VLESS+WebSocket out. */
    private fun buildXrayJson(
        host: String,
        port: Int,
        uuid: String,
        wsPath: String,
        useTls: Boolean
    ): String {
        fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"")
        val security = if (useTls) "\"tls\"" else "\"none\""
        return """
            {
              "log": {"loglevel": "warning"},
              "inbounds": [{
                "port": 10808,
                "listen": "127.0.0.1",
                "protocol": "socks",
                "settings": {"auth": "noauth", "udp": true},
                "sniffing": {"enabled": true, "destOverride": ["http", "tls"]}
              }],
              "outbounds": [{
                "protocol": "vless",
                "settings": {"vnext": [{
                  "address": "${esc(host)}",
                  "port": $port,
                  "users": [{"id": "${esc(uuid)}", "encryption": "none"}]
                }]},
                "streamSettings": {
                  "network": "ws",
                  "security": $security,
                  "tlsSettings": {"serverName": "${esc(host)}"},
                  "wsSettings": {
                    "path": "${esc(wsPath)}",
                    "headers": {"Host": "${esc(host)}"}
                  }
                }
              }]
            }
        """.trimIndent()
    }

    private fun buildNotification(text: String): Notification {
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Osiriss VPN")
            .setContentText(text)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }
}
