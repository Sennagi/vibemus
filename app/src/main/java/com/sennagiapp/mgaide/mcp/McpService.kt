package com.sennagiapp.mgaide.mcp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.sennagiapp.mgaide.R

class McpService : Service() {

    companion object {
        const val TAG = "McpService"
        const val CHANNEL_ID = "mcp_server"
        const val NOTIFICATION_ID = 8848
        const val ACTION_START = "com.sennagiapp.mgaide.mcp.START"
        const val ACTION_STOP = "com.sennagiapp.mgaide.mcp.STOP"

        var isRunning = false
            private set
        var currentPort = -1
            private set

        fun start(context: Context) {
            val intent = Intent(context, McpService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, McpService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private var server: McpHttpServer? = null
    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): McpService = this@McpService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startServer()
            ACTION_STOP -> stopServer()
        }
        return START_STICKY
    }

    private fun startServer() {
        if (server != null) {
            Log.d(TAG, "Server already running on port $currentPort")
            return
        }

        try {
            val httpServer = McpHttpServer(
                context = this,
                musicViewModel = null,
                port = McpHttpServer.DEFAULT_PORT
            )
            httpServer.start()
            server = httpServer
            currentPort = httpServer.listeningPort
            isRunning = true
            Log.d(TAG, "MCP server started on port $currentPort")

            val notification = buildMinimalNotification()
            startForeground(NOTIFICATION_ID, notification)
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start server", e)
            stopSelf()
        }
    }

    private fun stopServer() {
        try {
            server?.stop()
            server = null
            currentPort = -1
            isRunning = false
            Log.d(TAG, "MCP server stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping server", e)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopServer()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MCP 服务器",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "MCP AI 服务器运行状态"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildMinimalNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("MCP Server")
            .setContentText("运行中")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setShowWhen(false)
            .build()
    }
}
