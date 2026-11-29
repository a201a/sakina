package com.sakina.app.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager

object Channels {
    const val LOUD = "adhan_loud_v1"
    const val QUIET = "adhan_quiet_v1"
    const val NOTE = "adhan_note_v1"
    const val REMIND = "remind_v1"
    const val REMIND_MUTE = "remind_mute_v1"

    fun ensure(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val soundAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val defSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val loud = NotificationChannel(LOUD, "الأذان (يظهر من أعلى الشاشة)", NotificationManager.IMPORTANCE_HIGH)
        loud.description = "إشعار الأذان؛ الصوت يشغّله التطبيق نفسه"
        loud.setSound(null, null)
        loud.enableVibration(false)
        loud.lockscreenVisibility = Notification.VISIBILITY_PUBLIC

        val quiet = NotificationChannel(QUIET, "الأذان (بدون ظهور منبثق)", NotificationManager.IMPORTANCE_DEFAULT)
        quiet.setSound(null, null)
        quiet.enableVibration(false)
        quiet.lockscreenVisibility = Notification.VISIBILITY_PUBLIC

        val note = NotificationChannel(NOTE, "الأذان (إشعار بنغمة قصيرة)", NotificationManager.IMPORTANCE_HIGH)
        note.setSound(defSound, soundAttrs)
        note.lockscreenVisibility = Notification.VISIBILITY_PUBLIC

        val remind = NotificationChannel(REMIND, "التذكيرات", NotificationManager.IMPORTANCE_DEFAULT)
        remind.setSound(defSound, soundAttrs)

        val mute = NotificationChannel(REMIND_MUTE, "التذكيرات (صامتة)", NotificationManager.IMPORTANCE_DEFAULT)
        mute.setSound(null, null)
        mute.enableVibration(false)

        nm.createNotificationChannels(listOf(loud, quiet, note, remind, mute))
    }
}
