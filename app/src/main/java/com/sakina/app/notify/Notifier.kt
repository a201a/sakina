package com.sakina.app.notify

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sakina.app.MainActivity
import com.sakina.app.R
import com.sakina.app.core.PrayerTimes
import com.sakina.app.core.ar
import com.sakina.app.core.fmtMin
import com.sakina.app.data.Cfg
import java.time.LocalDate

object Notifier {
    const val ADHAN_ID = 1

    const val STATE_PLAYING = 0
    const val STATE_STOPPED = 1
    const val STATE_DONE = 2

    private val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun openApp(ctx: Context): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(ctx, 0, i, FLAGS)
    }

    private fun stopPi(ctx: Context): PendingIntent {
        val i = Intent(ctx, AdhanService::class.java).setAction(AdhanService.ACTION_STOP)
        return PendingIntent.getService(ctx, 11, i, FLAGS)
    }

    private fun snoozePi(ctx: Context, k: Int): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .putExtra("type", "snoozeReq")
            .putExtra("k", k)
        return PendingIntent.getBroadcast(ctx, 20 + k, i, FLAGS)
    }

    private fun timeText(k: Int): String {
        val t = PrayerTimes.compute(LocalDate.now())
        return Cfg.str("city", "بغداد") + " · " + fmtMin(t[k])
    }

    private fun visibility(): Int =
        if (Cfg.bool("lockN", true)) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE

    fun notify(ctx: Context, id: Int, n: Notification) {
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (e: SecurityException) {
            // لا يوجد إذن الإشعارات
        }
    }

    /** إشعار الأذان بحالاته: يعمل الصوت / أُوقف / انتهى */
    fun adhanNotification(ctx: Context, k: Int, state: Int): Notification {
        val channel = if (Cfg.bool("heads", true)) Channels.LOUD else Channels.QUIET
        val name = PrayerTimes.NAMES[k]
        val b = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentIntent(openApp(ctx))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(visibility())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setShowWhen(true)
        if (state == STATE_PLAYING) {
            b.setContentTitle("حان الآن وقت أذان $name")
                .setContentText(timeText(k))
                .setOngoing(true)
            if (Cfg.bool("stopB", true)) b.addAction(0, "إيقاف الأذان", stopPi(ctx))
        } else {
            val head = if (state == STATE_STOPPED) "تم إيقاف الأذان" else "حان وقت صلاة $name"
            b.setContentTitle("صلاة $name · " + timeText(k))
                .setContentText("$head — لا تنسَ الصلاة في أول وقتها")
                .setOngoing(false)
                .setAutoCancel(true)
                .addAction(0, "ذكّرني بعد ١٠ د", snoozePi(ctx, k))
        }
        return b.build()
    }

    private fun post(ctx: Context, id: Int, title: String, text: String, channel: String, high: Boolean = false) {
        val b = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .setVisibility(visibility())
            .setPriority(if (high) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
        notify(ctx, id, b.build())
    }

    /** يعالج حدثاً مجدولاً عند وقته */
    fun handle(ctx: Context, type: String, k: Int) {
        Channels.ensure(ctx)
        val remind = if (Cfg.bool("snd", true)) Channels.REMIND else Channels.REMIND_MUTE
        val name = PrayerTimes.NAMES[k]
        when (type) {
            "adhan" -> adhan(ctx, k)
            "snooze" -> post(ctx, 130 + k, "حان وقت صلاة $name", timeText(k), remind, true)
            "pre" -> post(
                ctx, 100 + k,
                "بقي " + ar(Cfg.int("before", 10)) + " دقائق على أذان $name",
                timeText(k), remind
            )
            "after" -> post(ctx, 110 + k, "هل صلّيتَ $name؟", "لا تؤخّر الصلاة عن وقتها", remind)
            "duha" -> post(ctx, 120, "حان وقت صلاة الضحى", Cfg.str("city", "بغداد"), remind)
            "adkM" -> post(ctx, 121, "أذكار الصباح", "حان وقت أذكار الصباح", remind)
            "adkE" -> post(ctx, 122, "أذكار المساء", "حان وقت أذكار المساء", remind)
            "witr" -> post(ctx, 123, "صلاة الوتر", "لا تنسَ الوتر قبل النوم", remind)
        }
    }

    private fun adhan(ctx: Context, k: Int) {
        val name = PrayerTimes.NAMES[k]
        val heads = Cfg.bool("heads", true)
        when (Cfg.str("m$k", "full")) {
            "full" -> startAdhan(ctx, k)
            "note" -> post(
                ctx, ADHAN_ID, "حان الآن وقت أذان $name", timeText(k),
                if (heads) Channels.NOTE else Channels.REMIND, true
            )
            else -> post(
                ctx, ADHAN_ID, "حان الآن وقت أذان $name", timeText(k),
                if (heads) Channels.LOUD else Channels.QUIET, true
            )
        }
    }

    fun startAdhan(ctx: Context, k: Int) {
        try {
            val i = Intent(ctx, AdhanService::class.java).putExtra("k", k)
            ContextCompat.startForegroundService(ctx, i)
        } catch (e: Exception) {
            // إن منع النظام الخدمة نعرض الإشعار على الأقل
            notify(ctx, ADHAN_ID, adhanNotification(ctx, k, STATE_DONE))
        }
    }
}
