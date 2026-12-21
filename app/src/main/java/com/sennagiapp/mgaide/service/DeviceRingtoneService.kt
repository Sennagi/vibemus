package com.sennagiapp.mgaide.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.tools.DeviceRingtoneStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import com.sennagiapp.mgaide.data.network.AppHttp

class DeviceRingtoneService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    private val scope = CoroutineScope(Dispatchers.Main)
    private val httpClient = AppHttp.client
    private var player: MediaPlayer? = null
    private var currentJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy")
        currentJob?.cancel()
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action.orEmpty()
        Log.d(TAG, "onStartCommand: action=$action startId=$startId")
        val event = when (action) {
            ActionPlayCharge -> Event.Charge
            ActionPlayUnplug -> Event.Unplug
            else -> null
        }
        if (event == null) {
            Log.d(TAG, "未知 action，停止服务")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        // 同事件 600ms 去抖（系统可能连续广播同状态）；
        // 不同事件不互斥：快速充电断电时新事件覆盖旧事件，只播最新的提示音。
        val now = System.currentTimeMillis()
        val last = lastTriggerMs.get()
        val lastEvt = lastTriggerEvent.get()
        if (event.name == lastEvt && now - last < 600L) {
            Log.d(TAG, "同事件触发太频繁（${now - last}ms），跳过")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        lastTriggerMs.set(now)
        lastTriggerEvent.set(event.name)

        // 新事件覆盖旧事件：取消正在进行的旧播放任务（防止两个音效叠加）
        currentJob?.cancel()

        currentJob = scope.launch {
            if (!DeviceRingtoneStore.getEnabled(this@DeviceRingtoneService)) {
                Log.d(TAG, "总开关关闭，停止服务")
                stopSelf(startId)
                return@launch
            }

            val enabled = when (event) {
                Event.Charge -> DeviceRingtoneStore.getChargeEnabled(this@DeviceRingtoneService)
                Event.Unplug -> DeviceRingtoneStore.getUnplugEnabled(this@DeviceRingtoneService)
            }
            if (!enabled) {
                Log.d(TAG, "${event}开关关闭，停止服务")
                stopSelf(startId)
                return@launch
            }

            val notifText = if (event == Event.Charge) {
            tr("播放充电提示音", ja = "充電音を再生中", en = "Playing charging sound", hk = "播放充電提示音")
        } else {
            tr("播放断电提示音", ja = "電源切断音を再生中", en = "Playing unplug sound", hk = "播放斷電提示音")
        }

            // 音效来源只有一种：用户在「音效选择」里亲手挑的素材 URL（按 URL 哈希缓存文件）。
            //
            // 2026-12-02 用户口径「现在没有内置音效的说法，如果有的话你得帮我删掉，
            // 现在要用户自己去选择后缓存」：内置 CDN 那两条兜底音频已删除。
            // 未选择（空）时**不播任何声音**，直接停服务 —— 不再替用户悄悄下一段内置音频。
            val customUrl = when (event) {
                Event.Charge -> DeviceRingtoneStore.getChargeSound(this@DeviceRingtoneService)
                Event.Unplug -> DeviceRingtoneStore.getUnplugSound(this@DeviceRingtoneService)
            }
            if (customUrl.isNullOrBlank()) {
                Log.d(TAG, "${event} 未选择音效，不播放")
                stopSelf(startId)
                return@launch
            }
            val file = File(
                DeviceRingtoneStore.ringtoneDir(this@DeviceRingtoneService),
                "custom_${Integer.toHexString(customUrl.hashCode())}"
            )
            val url = customUrl

            Log.d(TAG, "前台服务准备就绪: $notifText")
            startForegroundInternal(notifText)

            val ready = ensureFile(file, url)
            if (!ready) {
                Log.e(TAG, "文件不存在且下载失败: $file")
                stopSelf(startId)
                return@launch
            }

            Log.d(TAG, "文件已就绪，开始播放: $file (size=${file.length()})")
            playFile(file) {
                Log.d(TAG, "播放结束，停止服务")
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun ensureFile(file: File, url: String): Boolean {
        if (file.exists() && file.length() > 0L) {
            Log.d(TAG, "本地文件已存在: $file (size=${file.length()})")
            return true
        }
        Log.d(TAG, "本地文件不存在，开始下载: $url")
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            try {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "${file.name}.tmp")
                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        Log.e(TAG, "下载失败: HTTP ${resp.code}")
                        return@withContext false
                    }
                    val body = resp.body ?: return@withContext false
                    FileOutputStream(tmp).use { out ->
                        body.byteStream().use { input -> input.copyTo(out) }
                    }
                }
                if (tmp.length() <= 0L) {
                    Log.e(TAG, "下载文件为空")
                    tmp.delete()
                    return@withContext false
                }
                if (file.exists()) file.delete()
                tmp.renameTo(file)
                Log.d(TAG, "下载完成: $file (size=${file.length()})")
            } catch (e: Throwable) {
                Log.e(TAG, "下载异常", e)
                return@withContext false
            }
            true
        }
    }

    private fun playFile(file: File, onDone: () -> Unit) {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null

        val mp = MediaPlayer()
        player = mp
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            mp.setAudioAttributes(attrs)
        }
        mp.setOnCompletionListener {
            Log.d(TAG, "MediaPlayer 播放完成")
            onDone()
        }
        mp.setOnErrorListener { _, what, extra ->
            Log.e(TAG, "MediaPlayer 播放错误: what=$what extra=$extra")
            onDone()
            true
        }
        runCatching {
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            mp.start()
            Log.d(TAG, "MediaPlayer start() 调用成功")
        }.onFailure { e ->
            Log.e(TAG, "MediaPlayer 启动失败", e)
            onDone()
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val existing = nm.getNotificationChannel(ChannelId)
        if (existing != null) return
        val ch = NotificationChannel(
                ChannelId,
                tr("响铃音效", ja = "着信音", en = "Ringtone", hk = "鈴聲音效"),
                NotificationManager.IMPORTANCE_MIN,
            )
        ch.setSound(null, null)
        ch.enableVibration(false)
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)
    }

    private fun startForegroundInternal(text: String) {
        val notif = NotificationCompat.Builder(this, ChannelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(tr("响铃音效", ja = "着信音", en = "Ringtone", hk = "鈴聲音效"))
            .setContentText(text)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
        startForeground(NotificationId, notif)
    }

    private enum class Event { Charge, Unplug }

    companion object {
        private const val TAG = "Ringtone"
        private const val ChannelId = "device_ringtone"
        private const val NotificationId = 30021
        private const val ActionPlayCharge = "com.sennagiapp.mgaide.action.DEVICE_RINGTONE_CHARGE"
        private const val ActionPlayUnplug = "com.sennagiapp.mgaide.action.DEVICE_RINGTONE_UNPLUG"

        private val lastTriggerMs = AtomicLong(0L)
        private val lastTriggerEvent = AtomicReference<String?>(null)

        fun startCharge(context: Context) {
            start(context, ActionPlayCharge)
        }

        fun startUnplug(context: Context) {
            start(context, ActionPlayUnplug)
        }

        private fun start(context: Context, action: String) {
            val intent = Intent(context, DeviceRingtoneService::class.java).apply { this.action = action }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

