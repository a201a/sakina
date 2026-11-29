package com.sakina.app.core

import com.sakina.app.data.Cfg
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** التقويم الهجري (أم القرى) مع تعديل ±١ يوم */
object Hijri {
    val MONTHS = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    data class Occasion(val id: String, val month: Int, val day: Int, val name: String)

    val OCCASIONS = listOf(
        Occasion("new", 1, 1, "رأس السنة الهجرية"),
        Occasion("ash", 1, 10, "يوم عاشوراء"),
        Occasion("mol", 3, 12, "المولد النبوي (يختلف بين المذاهب)"),
        Occasion("ram", 9, 1, "بداية شهر رمضان"),
        Occasion("fit", 10, 1, "عيد الفطر"),
        Occasion("arf", 12, 9, "يوم عرفة"),
        Occasion("adh", 12, 10, "عيد الأضحى")
    )

    private fun adj(): Long = Cfg.int("adjd", 0).toLong()

    /** يعيد (سنة، شهر، يوم) هجرية، أو (0،0،0) إذا خارج النطاق */
    fun of(date: LocalDate): Triple<Int, Int, Int> {
        return try {
            val h = HijrahDate.from(date.plusDays(adj()))
            Triple(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH))
        } catch (e: Exception) {
            Triple(0, 0, 0)
        }
    }

    fun toGregorian(y: Int, m: Int, d: Int): LocalDate {
        return try {
            LocalDate.from(HijrahDate.of(y, m, d)).minusDays(adj())
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    fun monthLength(y: Int, m: Int): Int {
        return try { HijrahDate.of(y, m, 1).lengthOfMonth() } catch (e: Exception) { 30 }
    }

    fun occasionOf(h: Triple<Int, Int, Int>): Occasion? =
        OCCASIONS.firstOrNull { it.month == h.second && it.day == h.third }

    fun label(date: LocalDate): String {
        val h = of(date)
        val dow = date.dayOfWeek.value % 7
        val greg = ar(date.dayOfMonth) + " " + GREG_MONTHS[date.monthValue - 1] + " " + ar(date.year)
        if (h.first == 0) return WEEKDAYS[dow] + " · " + greg
        return WEEKDAYS[dow] + " " + ar(h.third) + " " + MONTHS[h.second - 1] + " " + ar(h.first) + " هـ · " + greg
    }
}
