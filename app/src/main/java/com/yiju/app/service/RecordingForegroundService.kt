package com.yiju.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.yiju.app.MainActivity
import com.yiju.app.R
import com.yiju.app.data.HouseAudio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class RecordingUiState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val zoneLabel: String = "",
    val elapsedMs: Long = 0L,
    val outputFilePath: String = ""
)

/**
 * 全局看房现场录音留证管理器
 * 配合 RecordingForegroundService 实现：调起系统相机拍照片、锁屏放口袋走路期间均稳定不断录
 */
object AudioRecordManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var timerJob: Job? = null
    private var accumulatedMs: Long = 0L
    private var lastResumeRealtime: Long = 0L
    private var recordCreatedAt: Long = 0L

    private val _state = MutableStateFlow(RecordingUiState())
    val state: StateFlow<RecordingUiState> = _state.asStateFlow()

    /**
     * 开始一段新的现场看房录音
     */
    @Synchronized
    fun startRecording(context: Context, zoneLabel: String): Result<Unit> {
        if (_state.value.isRecording) {
            return Result.success(Unit)
        }

        val appCtx = context.applicationContext
        val dir = File(appCtx.filesDir, "house_audios").apply { mkdirs() }
        val outFile = File(
            dir,
            "yiju_rec_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}.m4a"
        )

        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appCtx)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(96000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            accumulatedMs = 0L
            lastResumeRealtime = SystemClock.elapsedRealtime()
            recordCreatedAt = System.currentTimeMillis()

            _state.value = RecordingUiState(
                isRecording = true,
                isPaused = false,
                zoneLabel = zoneLabel,
                elapsedMs = 0L,
                outputFilePath = outFile.absolutePath
            )

            // 启动前台麦克风保活服务，防止拍照或锁屏时被杀
            runCatching {
                val svcIntent = Intent(appCtx, RecordingForegroundService::class.java)
                ContextCompat.startForegroundService(appCtx, svcIntent)
            }

            startTicker()
            Result.success(Unit)
        } catch (e: Throwable) {
            safeReleaseRecorder()
            runCatching { outFile.delete() }
            Result.failure(e)
        }
    }

    /**
     * 暂停 / 继续当前录音
     */
    @Synchronized
    fun togglePause() {
        val current = _state.value
        val mr = recorder ?: return
        if (!current.isRecording) return

        runCatching {
            if (!current.isPaused) {
                mr.pause()
                accumulatedMs += (SystemClock.elapsedRealtime() - lastResumeRealtime).coerceAtLeast(0L)
                _state.value = current.copy(isPaused = true, elapsedMs = accumulatedMs)
            } else {
                mr.resume()
                lastResumeRealtime = SystemClock.elapsedRealtime()
                _state.value = current.copy(isPaused = false)
            }
        }
    }

    /**
     * 结束当前录音并生成 HouseAudio 存档对象
     */
    @Synchronized
    fun stopAndFinalize(context: Context, existingCount: Int): HouseAudio? {
        val current = _state.value
        if (!current.isRecording) return null

        timerJob?.cancel()
        timerJob = null

        val totalMs = if (current.isPaused) {
            accumulatedMs
        } else {
            accumulatedMs + (SystemClock.elapsedRealtime() - lastResumeRealtime).coerceAtLeast(0L)
        }

        val stoppedCleanly = runCatching {
            recorder?.stop()
            true
        }.getOrDefault(false)

        safeReleaseRecorder()
        stopServiceSafe(context.applicationContext)

        _state.value = RecordingUiState()

        val outFile = File(current.outputFilePath)
        if (!stoppedCleanly || !outFile.exists() || outFile.length() < 256L) {
            runCatching { outFile.delete() }
            return null
        }

        val timeTag = SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(recordCreatedAt))
        val defaultTitle = "看房录音 #${existingCount + 1}（${current.zoneLabel} $timeTag）"

        return HouseAudio(
            zoneLabel = current.zoneLabel,
            title = defaultTitle,
            filePath = outFile.absolutePath,
            durationMs = totalMs.coerceAtLeast(1000L),
            createdAt = recordCreatedAt
        )
    }

    /**
     * 放弃未保存表单时取消并删除临时录音
     */
    @Synchronized
    fun cancelAndDiscard(context: Context) {
        val current = _state.value
        if (!current.isRecording) return
        timerJob?.cancel()
        timerJob = null
        runCatching { recorder?.stop() }
        safeReleaseRecorder()
        stopServiceSafe(context.applicationContext)
        runCatching { File(current.outputFilePath).delete() }
        _state.value = RecordingUiState()
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive && _state.value.isRecording) {
                val cur = _state.value
                if (!cur.isPaused) {
                    val elapsed = accumulatedMs + (SystemClock.elapsedRealtime() - lastResumeRealtime).coerceAtLeast(0L)
                    _state.value = cur.copy(elapsedMs = elapsed)
                }
                delay(250L)
            }
        }
    }

    private fun safeReleaseRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }

    private fun stopServiceSafe(appCtx: Context) {
        runCatching {
            appCtx.stopService(Intent(appCtx, RecordingForegroundService::class.java))
        }
    }
}

/**
 * Android 前台麦克风保活服务（适配 Android 8.0 ~ Android 15 foregroundServiceType="microphone"）
 */
class RecordingForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val notification = buildForegroundNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            stopSelf()
        }
        return START_STICKY
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "意居现场看房录音留证",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持看房拍照与锁屏期间现场录音不中断"
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("意居 · 正在现场录音留证")
            .setContentText("调起相机拍照或锁屏走路期间录音持续受保护")
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "yiju_recording_channel"
        private const val NOTIFICATION_ID = 20261
    }
}
