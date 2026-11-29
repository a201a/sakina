package com.sakina.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.sakina.app.MainActivity
import com.sakina.app.R
import com.sakina.app.core.PrayerTimes
import com.sakina.app.core.fmtMin
import com.sakina.app.data.Cfg
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class NextPrayerWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Cfg.init(context)
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, build(context))
        }
    }

    companion object {
        fun refresh(ctx: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(ctx)
                val ids = mgr.getAppWidgetIds(ComponentName(ctx, NextPrayerWidget::class.java))
                if (ids.isEmpty()) return
                Cfg.init(ctx)
                val rv = build(ctx)
                for (id in ids) mgr.updateAppWidget(id, rv)
            } catch (e: Exception) {
            }
        }

        private fun build(ctx: Context): RemoteViews {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_next)
            val now = System.currentTimeMillis()
            val next = PrayerTimes.surrounding(now)
            val k = next.first
            val local = Instant.ofEpochMilli(next.second).atZone(ZoneId.systemDefault())
            rv.setTextViewText(R.id.w_name, PrayerTimes.NAMES[k])
            rv.setTextViewText(R.id.w_time, fmtMin((local.hour * 60 + local.minute).toDouble()))

            val t = PrayerTimes.compute(LocalDate.now())
            val ids = intArrayOf(R.id.w_t0, R.id.w_t1, R.id.w_t2, R.id.w_t3, R.id.w_t4)
            for (i in 0..4) {
                val p = PrayerTimes.PRAYERS[i]
                rv.setTextViewText(ids[i], PrayerTimes.NAMES[p] + "\n" + fmtMin(t[p]))
            }

            val pi = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.w_root, pi)
            return rv
        }
    }
}
