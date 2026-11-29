package com.sakina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.core.GREG_MONTHS
import com.sakina.app.core.Hijri
import com.sakina.app.core.WEEKDAYS
import com.sakina.app.core.WEEKDAYS_SHORT
import com.sakina.app.core.ar
import com.sakina.app.data.Cfg
import java.time.LocalDate

private class Cell(val date: LocalDate, val h: Triple<Int, Int, Int>)

@Composable
fun CalendarScreen() {
    val sk = LocalSk.current
    Cfg.rev.intValue
    val mode = Cfg.str("mode", "h")
    val today = LocalDate.now()
    val th = Hijri.of(today)
    var cur by remember(mode) {
        mutableStateOf(if (mode == "h") Pair(th.first, th.second) else Pair(today.year, today.monthValue))
    }

    val first: LocalDate
    val len: Int
    if (mode == "h") {
        first = Hijri.toGregorian(cur.first, cur.second, 1)
        len = Hijri.monthLength(cur.first, cur.second)
    } else {
        first = LocalDate.of(cur.first, cur.second, 1)
        len = first.lengthOfMonth()
    }
    val cells = (0 until len).map { val d = first.plusDays(it.toLong()); Cell(d, Hijri.of(d)) }

    val title: String
    val subtitle: String
    if (mode == "h") {
        title = Hijri.MONTHS[(cur.second - 1).coerceIn(0, 11)] + " " + ar(cur.first) + " هـ"
        subtitle = "يقابل " + GREG_MONTHS[first.monthValue - 1] + " " + ar(first.year)
    } else {
        title = GREG_MONTHS[cur.second - 1] + " " + ar(cur.first)
        val h1 = cells.first().h
        subtitle = if (h1.first == 0) "" else "يقابل " + Hijri.MONTHS[h1.second - 1] + " " + ar(h1.first) + " هـ"
    }

    fun step(delta: Int) {
        var y = cur.first
        var m = cur.second + delta
        if (m > 12) { m = 1; y++ }
        if (m < 1) { m = 12; y-- }
        cur = Pair(y, m)
    }

    val weekStart = Cfg.int("first", 6)
    val offset = ((first.dayOfWeek.value % 7) - weekStart + 7) % 7
    val showBoth = Cfg.bool("both", true)
    val fri = Cfg.bool("fri", true)
    val white = Cfg.bool("bid", true)

    Page(title = "التقويم", sub = if (mode == "h") "التقويم الهجري (أم القرى)" else "التقويم الميلادي") {
        Seg(listOf("h" to "هجري", "g" to "ميلادي"), mode) { Cfg.put("mode", it) }

        SkCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { step(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الشهر السابق", tint = sk.ink)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Tx(title, size = 18.sp, weight = FontWeight.Bold)
                    if (subtitle.isNotBlank()) Tx(subtitle, size = 12.sp, color = sk.mu)
                }
                IconButton(onClick = { step(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "الشهر التالي", tint = sk.ink)
                }
            }

            Row(Modifier.fillMaxWidth()) {
                for (i in 0..6) {
                    val d = (weekStart + i) % 7
                    Tx(
                        WEEKDAYS_SHORT[d], size = 11.sp, color = sk.mu,
                        modifier = Modifier.weight(1f), align = TextAlign.Center
                    )
                }
            }

            val total = offset + len
            val rows = (total + 6) / 7
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (c in 0..6) {
                        val idx = r * 7 + c - offset
                        if (idx < 0 || idx >= len) {
                            Box(Modifier.weight(1f).aspectRatio(0.8f))
                        } else {
                            val cell = cells[idx]
                            val isToday = cell.date == today
                            val isFri = cell.date.dayOfWeek.value == 5
                            val isWhite = white && cell.h.first != 0 && cell.h.third in 13..15
                            val occ = Hijri.occasionOf(cell.h)
                            val bg = when {
                                isToday -> sk.accent
                                occ != null -> sk.accentLight
                                isWhite -> sk.sageLight
                                fri && isFri -> sk.ch
                                else -> Color.Transparent
                            }
                            val main = if (mode == "h") cell.h.third else cell.date.dayOfMonth
                            val second = if (mode == "h") cell.date.dayOfMonth else cell.h.third
                            Column(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(0.8f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Tx(
                                    ar(main), size = 16.sp, weight = FontWeight.Medium,
                                    color = if (isToday) Color(0xFF1B2543) else sk.ink
                                )
                                if (showBoth && second != 0) {
                                    Tx(
                                        ar(second), size = 10.sp,
                                        color = if (isToday) Color(0xFF1B2543) else sk.mu
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Tx("الأخضر الفاتح: الأيام البيض · الدافئ: مناسبة", size = 11.sp, color = sk.mu)
        }

        val occasions = cells.filter { Hijri.occasionOf(it.h) != null }
        SkCard("مناسبات الشهر") {
            if (occasions.isEmpty()) {
                Tx("لا توجد مناسبات في هذا الشهر.", size = 13.sp, color = sk.mu)
            } else {
                for (c in occasions) {
                    val o = Hijri.occasionOf(c.h)!!
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Tx(o.name, size = 15.sp, weight = FontWeight.Medium)
                            Tx(
                                WEEKDAYS[c.date.dayOfWeek.value % 7] + " " + ar(c.date.dayOfMonth) + " " +
                                    GREG_MONTHS[c.date.monthValue - 1] + " " + ar(c.date.year),
                                size = 12.sp, color = sk.mu
                            )
                        }
                    }
                }
            }
        }

        Btn("العودة إلى اليوم", filled = false) {
            cur = if (mode == "h") Pair(th.first, th.second) else Pair(today.year, today.monthValue)
        }
    }
}
