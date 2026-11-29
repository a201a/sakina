package com.sakina.app.core

import com.sakina.app.data.Cfg
import kotlin.math.floor
import kotlin.math.roundToInt

private const val DIGITS = "٠١٢٣٤٥٦٧٨٩"

/** تحويل الأرقام إلى الهندية (٠١٢٣…) */
fun ar(v: Any): String {
    val s = v.toString()
    val sb = StringBuilder()
    for (c in s) {
        if (c in '0'..'9') sb.append(DIGITS[c - '0']) else sb.append(c)
    }
    return sb.toString()
}

/** تنسيق وقت بالدقائق منذ منتصف الليل */
fun fmtMin(minutes: Double): String {
    if (minutes.isNaN()) return "—"
    val m = (((minutes.roundToInt() % 1440) + 1440) % 1440)
    val h = m / 60
    val mm = m % 60
    return if (Cfg.int("h24", 0) == 1) {
        ar(h.toString().padStart(2, '0') + ":" + mm.toString().padStart(2, '0'))
    } else {
        val h12 = if (h % 12 == 0) 12 else h % 12
        ar("$h12:" + mm.toString().padStart(2, '0')) + " " + (if (h < 12) "ص" else "م")
    }
}

/** عدّ تنازلي HH:MM:SS */
fun fmtCountdown(ms: Long): String {
    val total = if (ms < 0) 0 else ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return ar(
        h.toString().padStart(2, '0') + ":" +
            m.toString().padStart(2, '0') + ":" +
            s.toString().padStart(2, '0')
    )
}

fun fmtDouble(v: Double): String {
    val r = (v * 10).roundToInt() / 10.0
    return ar(if (r == floor(r)) r.toInt().toString() else r.toString()).replace(".", "٫")
}

val WEEKDAYS = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
val WEEKDAYS_SHORT = listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")
val GREG_MONTHS = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)
