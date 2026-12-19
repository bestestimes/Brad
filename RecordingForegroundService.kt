package com.bestestimes.voxnote

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecordingForegroundService : Service() {

    private var recorder: MediaRecorder? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentFile: File? = null

    companion object {
        const val CHANNEL_ID = "voxnote_rec_channel"
        const val NOTIF_ID = 1001
        const val ACTION_START = "com.bestestimes.voxnote.START"
        const val ACTION_STOP = "com.bestestimes.voxnote.STOP"
        const val EXTRA_BITRATE = "bitrate_kbps"
        const val EXTRA_MIC_SOURCE = "mic_source"
        const val EXTRA_PROFILE = "voice_profile"
        const val EXTRA_TITLE = "title"

        @Volatile var isRecording = false
        @Volatile var currentAmplitude = 0f
        @Volatile var lastRecordedFile: File? = null
        @Volatile var activeRecorder: MediaRecorder? = null

        fun start(context: Context, config: RecordingConfig) {
            val intent = Intent(context, RecordingForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_BITRATE, config.bitrateKbps.coerceIn(46, 328))
                putExtra(EXTRA_MIC_SOURCE, config.micSource.name)
                putExtra(EXTRA_PROFILE, config.voiceProfile.name)
                putExtra(EXTRA_TITLE, config.title)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, RecordingForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val bitrate = intent.getIntExtra(EXTRA_BITRATE, 192).coerceIn(46, 328)
                val micSource = MicSource.valueOf(intent.getStringExtra(EXTRA_MIC_SOURCE) ?: MicSource.BUILTIN.name)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Voice Note"
                startForeground(NOTIF_ID, buildNotification("Recording • ${bitrate} kbps • #Bestestimes"))
                acquireWakeLock()
                routeMicrophone(micSource)
                startRecorder(bitrate, title)
            }
            ACTION_STOP -> {
                stopRecorder()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VoxNotePro::MicWakeLock").apply {
            acquire(6 * 60 * 60 * 1000L)
        }
    }

    private fun routeMicrophone(source: MicSource) {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val devices = am.availableCommunicationDevices
            val target = when (source) {
                MicSource.BLUETOOTH -> devices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
                MicSource.WIRED -> devices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
                }
                MicSource.BUILTIN -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
            }
            if (target != null) am.setCommunicationDevice(target)
        }
    }

    private fun startRecorder(bitrateKbps: Int, title: String) {
        val dir = File(filesDir, "recordings").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "note" }
        val outFile = File(dir, "${safeTitle}_${bitrateKbps}kbps_$stamp.m4a")
        currentFile = outFile

        recorder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()).apply {
            setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(48000)
            setAudioEncodingBitRate(bitrateKbps * 1000)
            setOutputFile(outFile.absolutePath)
            prepare()
            start()
        }
        activeRecorder = recorder
        isRecording = true
    }

    private fun stopRecorder() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            recorder?.release()
            recorder = null
            activeRecorder = null
            isRecording = false
            currentAmplitude = 0f
            lastRecordedFile = currentFile
            wakeLock?.let { if (it.isHeld) it.release() }
        }
    }

    private fun buildNotification(text: String): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "VoxNote Recording", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val stopIntent = Intent(this, RecordingForegroundService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE)
        val openPi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("VoxNote Pro • #Bestestimes")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openPi)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPi)
            .build()
    }
}
