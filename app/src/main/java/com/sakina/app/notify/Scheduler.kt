package com.sakina.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.sakina.app.MainActivity
import com.sakina.app.core.PrayerTimes
import com.sakina.app.data.Cfg
import java.time.LocalDate

/**
 * يجدول "الحدث القادم" فقط بمنبّه دقيق (setAlarmClock) لا يوقفه توفير الطاقة.
 * عند حدوثه يستلمه AlarmReceiver ثم يجدول الذي بعده، وهكذا بلا توقف.
 */
object Scheduler {
    private const val REQ_NEXT = 7001
    private const val REQ_SNOOZE = 7002
    private val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    data class Ev(val type: String, val k: Int, val at: Long)

    fun events(): List<Ev> {
        val today = LocalDate.now()
        val out = ArrayList<Ev>()
        for (off in -1..2) {
            val date = today.plusDays(off.toLong())
            val t = PrayerTimes.compute(date)
            fun ms(k: Int, plusMin: Double = 0.0): Long = PrayerTimes.millis(date, t[k] + plusMin)

            for (k in PrayerTimes.PRAYERS) {
                if (t[k].isNaN()) continue
                if (!Cfg.bool("a$k", true)) continue
                val before = Cfg.int("before", 10)
                if (before > 0) out.add(Ev("pre", k, ms(k, -before.toDouble())))
                if (Cfg.bool("atime", true)) out.add(Ev("adhan", k, ms(k)))
                if (Cfg.bool("after", false)) out.add(Ev("after", k, ms(k, 20.0)))
            }
            if (Cfg.bool("duha", false) && !t[1].isNaN()) out.add(Ev("duha", 1, ms(1, 15.0)))
            if (Cfg.bool("rmM", true) && !t[0].isNaN()) out.add(Ev("adkM", 0, ms(0, 30.0)))
            if (Cfg.bool("rmE", true) && !t[3].isNaN()) out.add(Ev("adkE", 3, ms(3, 30.0)))
            if (Cfg.bool("wit", false) && !t[4].isNaN()) {
                val f = PrayerTimes.compute(date.plusDays(1))[0] + 1440
                if (!f.isNaN()) out.add(Ev("witr", 4, PrayerTimes.millis(date, t[4] + (f - t[4]) / 2)))
            }
        }
        out.sortBy { it.at }
        return out
    }

    private fun showPi(ctx: Context): PendingIntent =
        PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), FLAGS)

    private fun set(ctx: Context, req: Int, type: String, k: Int, at: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val i = Intent(ctx, AlarmReceiver::class.java)
            .putExtra("type", type)
            .putExtra("k", k)
            .putExtra("at", at)
        val pi = PendingIntent.getBroadcast(ctx, req, i, FLAGS)
        val trigger = maxOf(at, System.currentTimeMillis() + 1000)
        try {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, showPi(ctx)), pi)
        } catch (e: Exception) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            } catch (e2: Exception) {
                // لا شيء آخر يمكن فعله
            }
        }
    }

    /** after > 0: متابعة السلسلة بعد حدث وقع للتو. وإلا: من الآن. */
    fun scheduleNext(ctx: Context, after: Long = 0L) {
        val app = ctx.applicationContext
        Cfg.init(app)
        val base = if (after > 0) after else System.currentTimeMillis()
        val ev = events().firstOrNull { it.at > base }
        if (ev == null) {
            cancel(app)
            return
        }
        set(app, REQ_NEXT, ev.type, ev.k, ev.at)
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val i = Intent(ctx, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(ctx, REQ_NEXT, i, FLAGS)
        am.cancel(pi)
    }

    /** تذكير بعد ١٠ دقائق (لا يمس سلسلة الأذان) */
    fun snooze(ctx: Context, k: Int) {
        val app = ctx.applicationContext
        set(app, REQ_SNOOZE, "snooze", k, System.currentTimeMillis() + 10 * 60_000L)
    }
}
