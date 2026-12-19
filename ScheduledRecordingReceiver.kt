package com.bestestimes.voxnote

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ScheduledRecordingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val bitrate = intent.getIntExtra("bitrate_kbps", 192)
        val title = intent.getStringExtra("title") ?: "Scheduled #Bestestimes Note"
        RecordingForegroundService.start(
            context,
            RecordingConfig(bitrateKbps = bitrate, title = title)
        )
    }

    companion object {
        fun schedule(context: Context, triggerAtMillis: Long, bitrateKbps: Int, title: String) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ScheduledRecordingReceiver::class.java).apply {
                putExtra("bitrate_kbps", bitrateKbps)
                putExtra("title", title)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                (triggerAtMillis % Int.MAX_VALUE).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}
