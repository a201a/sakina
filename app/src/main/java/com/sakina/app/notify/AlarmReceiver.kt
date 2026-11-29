package com.sakina.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.sakina.app.data.Cfg
import com.sakina.app.widget.NextPrayerWidget

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Cfg.init(context)
        val type = intent.getStringExtra("type") ?: return
        val k = intent.getIntExtra("k", 0).coerceIn(0, 5)
        val at = intent.getLongExtra("at", 0L)
        val now = System.currentTimeMillis()

        if (type == "snoozeReq") {
            Scheduler.snooze(context, k)
            try {
                NotificationManagerCompat.from(context).cancel(Notifier.ADHAN_ID)
            } catch (e: Exception) {
            }
            return
        }
        if (type == "snooze") {
            Notifier.handle(context, "snooze", k)
            return
        }

        // تجنّب التكرار، وتجاهل الأحداث القديمة (أكثر من ١٠ دقائق)
        val key = "$type:$k:$at"
        if (Cfg.str("lastEv", "") != key && now - at < 10 * 60_000L) {
            Cfg.put("lastEv", key)
            Notifier.handle(context, type, k)
        }
        Scheduler.scheduleNext(context, at)
        NextPrayerWidget.refresh(context)
    }
}
