package com.sakina.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sakina.app.data.Cfg
import com.sakina.app.widget.NextPrayerWidget

/** يعيد جدولة الأذان بعد إعادة تشغيل الهاتف أو تغيير الوقت/المنطقة الزمنية/تحديث التطبيق */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Cfg.init(context)
        Channels.ensure(context)
        Scheduler.scheduleNext(context)
        NextPrayerWidget.refresh(context)
    }
}
