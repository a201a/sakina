package com.sakina.app.core

import com.sakina.app.data.Cfg
import com.sakina.app.data.Method
import com.sakina.app.data.StaticData
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** حساب مواقيت الصلاة فلكياً (نفس معادلات النموذج التصميمي). */
object PrayerTimes {
    const val FAJR = 0
    const val SUNRISE = 1
    const val DHUHR = 2
    const val ASR = 3
    const val MAGHRIB = 4
    const val ISHA = 5

    val NAMES = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
    val PRAYERS = listOf(0, 2, 3, 4, 5)

    private const val RAD = PI / 180.0

    fun lat(): Double = Cfg.dbl("lat", 33.3152)
    fun lng(): Double = Cfg.dbl("lng", 44.3661)

    /** طريقة الحساب كما حسبتها اللوحة (زوايا الفجر والعشاء والمغرب) */
    fun method(): Method {
        if (Cfg.str("mf", "") != "") {
            val m1 = Cfg.dbl("mm1", 0.0)
            val mm = Cfg.dbl("mmm", 0.0)
            val i = Cfg.dbl("mi", 0.0)
            val im = Cfg.dbl("mim", 0.0)
            return Method(
                0, "اللوحة",
                f = Cfg.dbl("mf", 18.0),
                i = if (i > 0) i else null,
                im = if (im > 0) im else null,
                m = if (m1 > 0) m1 else null,
                mm = if (mm > 0) mm else null
            )
        }
        return StaticData.methods.firstOrNull { it.id == 3 } ?: StaticData.methods[0]
    }

    /** مواقيت يوم محدد بالدقائق منذ منتصف الليل: الفجر، الشروق، الظهر، العصر، المغرب، العشاء */
    fun compute(date: LocalDate): DoubleArray {
        val zone = ZoneId.systemDefault()
        val tz = date.atTime(12, 0).atZone(zone).offset.totalSeconds / 3600.0 + Cfg.int("dst", 0)
        val lat = lat()
        val lng = lng()
        val asrFactor = Cfg.int("asr", 1).toDouble()
        val m = method()

        val d = date.toEpochDay().toDouble() - 10957.0
        val g = (357.529 + 0.98560028 * d) % 360
        val q = (280.459 + 0.98564736 * d) % 360
        val L = (q + 1.915 * sin(g * RAD) + 0.02 * sin(2 * g * RAD)) % 360
        val e = 23.439 - 4e-7 * d
        val ra = (atan2(cos(e * RAD) * sin(L * RAD), cos(L * RAD)) / RAD / 15 + 24) % 24
        var eq = q / 15 - ra
        if (eq > 12) eq -= 24
        if (eq < -12) eq += 24
        val dec = asin(sin(e * RAD) * sin(L * RAD))
        val la = lat * RAD
        val nn = 12 + tz - lng / 15 - eq
        val den = cos(dec) * cos(la)

        fun t(a: Double): Double =
            acos((-sin(a * RAD) - sin(dec) * sin(la)) / den) / RAD / 15

        val asrAngle = -atan(1 / (asrFactor + tan(abs(la - dec))))

        val mAng = m.m
        val maghrib = if (mAng != null) nn + t(mAng) else nn + t(0.833) + (m.mm ?: 0.0) / 60
        val imsak = m.im
        val isha = if (imsak != null) maghrib + imsak / 60 else nn + t(m.i ?: 17.0)

        val r = doubleArrayOf(
            nn - t(m.f),
            nn - t(0.833),
            nn + 0.03,
            nn + acos((-sin(asrAngle) - sin(dec) * sin(la)) / den) / RAD / 15,
            maghrib,
            isha
        )
        val o = DoubleArray(6) { r[it] * 60 }
        val night = (o[1] + 1440) - o[4]
        if (o[0].isNaN() && !night.isNaN()) o[0] = o[1] - night / 7
        if (o[5].isNaN() && !night.isNaN()) o[5] = o[4] + night / 7
        for (k in 0..5) o[k] += Cfg.int("adj$k", 0).toDouble()
        return o
    }

    fun millis(date: LocalDate, minutes: Double): Long {
        val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return start + (minutes * 60000.0).toLong()
    }

    data class Slot(val k: Int, val at: Long)

    /** الصلاة القادمة والسابقة (للخمس صلوات). يعيد: القادمة، وقتها، وقت السابقة */
    fun surrounding(nowMs: Long): Triple<Int, Long, Long> {
        val today = LocalDate.now()
        val list = ArrayList<Slot>()
        for (off in -1..2) {
            val date = today.plusDays(off.toLong())
            val t = compute(date)
            for (k in PRAYERS) {
                if (!t[k].isNaN()) list.add(Slot(k, millis(date, t[k])))
            }
        }
        list.sortBy { it.at }
        var idx = list.indexOfFirst { it.at > nowMs }
        if (idx < 0) idx = list.size - 1
        if (idx < 0) return Triple(0, nowMs, nowMs)
        val next = list[idx]
        val prev = if (idx > 0) list[idx - 1].at else next.at - 3600_000L
        return Triple(next.k, next.at, prev)
    }
}
