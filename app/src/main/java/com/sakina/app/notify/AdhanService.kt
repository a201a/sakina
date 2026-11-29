package com.sakina.app.notify

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.ServiceCompat
import com.sakina.app.R
import com.sakina.app.data.Cfg
import java.io.File

/**
 * خدمة تشغيل الأذان. تعمل في المقدمة بإشعار فيه زر «إيقاف الأذان».
 * الصوت يُشغَّل كمنبّه (USAGE_ALARM) فيُسمع حتى لو كان الهاتف على الصامت.
 */
class AdhanService : Service() {
    companion object {
        const val ACTION_STOP = "com.sakina.app.STOP_ADHAN"
        const val ADHAN_GEN = "adhan_gen"
        const val ADHAN_FAJR = "adhan_fajr"
    }

    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var oldVolume = -1
    private var focus: AudioFocusRequest? = null
    private var k = 0
    private var active = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Cfg.init(this)
        if (intent?.action == ACTION_STOP) {
            if (active) finish(Notifier.STATE_STOPPED) else stopSelf()
            return START_NOT_STICKY
        }
        k = (intent?.getIntExtra("k", 0) ?: 0).coerceIn(0, 5)
        Channels.ensure(this)

        val n = Notifier.adhanNotification(this, k, Notifier.STATE_PLAYING)
        try {
            ServiceCompat.startForeground(
                this, Notifier.ADHAN_ID, n,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } catch (e: Exception) {
            Notifier.notify(this, Notifier.ADHAN_ID, n)
            stopSelf()
            return START_NOT_STICKY
        }

        releasePlayer()
        active = true
        acquireWakeLock()
        boostVolume()
        vibrate()
        if (!play()) finish(Notifier.STATE_DONE)
        return START_NOT_STICKY
    }

    private fun attrs(): AudioAttributes {
        val usage = if (Cfg.bool("byp", true)) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION
        return AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }

    private fun customFile(): File? {
        val fajr = File(filesDir, ADHAN_FAJR)
        val gen = File(filesDir, ADHAN_GEN)
        if (k == 0 && Cfg.bool("fajrAdn", true) && fajr.exists() && fajr.length() > 0) return fajr
        if (gen.exists() && gen.length() > 0) return gen
        return null
    }

    private fun play(): Boolean {
        return try {
            val a = attrs()
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val fr = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(a)
                .build()
            am.requestAudioFocus(fr)
            focus = fr

            val file = customFile()
            val mp: MediaPlayer
            if (file != null) {
                mp = MediaPlayer()
                mp.setAudioAttributes(a)
                mp.setDataSource(file.absolutePath)
                mp.prepare()
            } else {
                val created = MediaPlayer.create(this, R.raw.adhan_default, a, am.generateAudioSessionId())
                    ?: return false
                mp = created
            }
            val v = Cfg.int("vol", 80).coerceIn(0, 100) / 100f
            mp.setVolume(v, v)
            mp.setOnCompletionListener { finish(Notifier.STATE_DONE) }
            mp.setOnErrorListener { _, _, _ -> finish(Notifier.STATE_DONE); true }
            player = mp
            mp.start()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun boostVolume() {
        oldVolume = -1
        if (!Cfg.bool("boost", true) || !Cfg.bool("byp", true)) return
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val cur = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val target = (max * 0.7).toInt().coerceAtLeast(1)
            if (cur < target) {
                am.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
                oldVolume = cur
            }
        } catch (e: Exception) {
            oldVolume = -1
        }
    }

    private fun restoreVolume() {
        if (oldVolume < 0) return
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.setStreamVolume(AudioManager.STREAM_ALARM, oldVolume, 0)
        } catch (e: Exception) {
        }
        oldVolume = -1
    }

    private fun vibrate() {
        if (!Cfg.bool("vibn", true)) return
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), -1))
        } catch (e: Exception) {
        }
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sakina:adhan")
            wl.acquire(10 * 60 * 1000L)
            wakeLock = wl
        } catch (e: Exception) {
        }
    }

    private fun releasePlayer() {
        try {
            player?.stop()
        } catch (e: Exception) {
        }
        try {
            player?.release()
        } catch (e: Exception) {
        }
        player = null
    }

    /** إنهاء الأذان: نوقف الصوت ونُبقي الإشعار في القائمة بحالة «أُوقف/انتهى» */
    private fun finish(state: Int) {
        if (!active) return
        active = false
        releasePlayer()
        restoreVolume()
        try {
            focus?.let {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.abandonAudioFocusRequest(it)
            }
        } catch (e: Exception) {
        }
        focus = null
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (e: Exception) {
        }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_DETACH)
        Notifier.notify(this, Notifier.ADHAN_ID, Notifier.adhanNotification(this, k, state))
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        restoreVolume()
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (e: Exception) {
        }
        super.onDestroy()
    }
}
