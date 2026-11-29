package com.sakina.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.sakina.app.core.Hijri
import com.sakina.app.core.PrayerTimes
import com.sakina.app.core.ar
import com.sakina.app.core.fmtCountdown
import com.sakina.app.core.fmtMin
import com.sakina.app.data.Cfg
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val sk = LocalSk.current
    Cfg.rev.intValue

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val t = PrayerTimes.compute(today)
    val next = PrayerTimes.surrounding(now)
    val nextK = next.first
    val nextAt = next.second
    val prevAt = next.third
    val progress = if (nextAt > prevAt) ((now - prevAt).toFloat() / (nextAt - prevAt).toFloat()).coerceIn(0f, 1f) else 0f
    val nextLocal = Instant.ofEpochMilli(nextAt).atZone(zone)
    val nextTime = fmtMin((nextLocal.hour * 60 + nextLocal.minute).toDouble())

    Page(title = "سكينة", sub = Cfg.str("city", "بغداد")) {
        // رأس الصفحة يعرض التاريخ والعدّ التنازلي داخل بطاقة أولى
        SkCard {
            Tx(Hijri.label(today), size = 13.sp, color = sk.mu)
            Tx("الصلاة القادمة: " + PrayerTimes.NAMES[nextK] + " · " + nextTime, size = 15.sp, weight = FontWeight.Medium)
            Tx(
                fmtCountdown(nextAt - now),
                size = 44.sp, weight = FontWeight.Light,
                modifier = Modifier.fillMaxWidth(), align = TextAlign.Center
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().heightIn(min = 6.dp),
                color = sk.accent,
                trackColor = sk.ch
            )
        }

        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
            SkCard("الإشعارات متوقفة") {
                Tx("لن يصلك الأذان حتى تسمح للتطبيق بالإشعارات.", size = 13.sp, color = sk.mu)
                Btn("فتح إعدادات الإشعارات") {
                    val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(i)
                }
            }
        }

        SkCard("مواقيت اليوم") {
            val mask = Cfg.int("done_$today", 0)
            for (k in 0..5) {
                val isNext = k == nextK
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isNext) sk.accentLight else Color.Transparent)
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Tx(
                        PrayerTimes.NAMES[k], size = 16.sp,
                        weight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    Tx(fmtMin(t[k]), size = 16.sp, weight = FontWeight.Medium)
                    if (k != 1) {
                        val bit = PrayerTimes.PRAYERS.indexOf(k)
                        val done = (mask shr bit) and 1 == 1
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { Cfg.put("done_$today", mask xor (1 shl bit)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (done) sk.sage else Color.Transparent)
                                    .border(1.5.dp, if (done) sk.sage else sk.mu, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) Icon(Icons.Filled.Check, contentDescription = "تمت", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Spacer(Modifier.size(44.dp))
                    }
                }
            }
            Tx("اضغط الدائرة بعد أداء الصلاة لتُحسب في الإحصائيات.", size = 12.sp, color = sk.mu)
        }

        if (Cfg.bool("hmNt", true)) NightCard(today, now, t)
    }
}

@Composable
private fun NightCard(today: LocalDate, now: Long, t: DoubleArray) {
    val sk = LocalSk.current
    val start = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val nm = (now - start) / 60000.0
    val ms: Double
    val fj: Double
    if (nm < t[0]) {
        ms = PrayerTimes.compute(today.minusDays(1))[4] - 1440
        fj = t[0]
    } else {
        ms = t[4]
        fj = PrayerTimes.compute(today.plusDays(1))[0] + 1440
    }
    val len = fj - ms
    val mid = ms + len / 2
    val l3 = fj - len / 3
    val duha = t[1] + 15
    val inLast = nm >= l3 && nm < fj

    SkCard {
        Tx(
            if (inLast) "نحن الآن في الثلث الأخير من الليل" else "الثلث الأخير من الليل يبدأ " + fmtMin(l3),
            size = 16.sp, weight = FontWeight.Bold
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            NightCol("الضحى", fmtMin(duha))
            NightCol("منتصف الليل", fmtMin(mid))
            NightCol("الثلث الأخير", fmtMin(l3))
        }
        Tx(
            "«ينزل ربنا كل ليلة إلى السماء الدنيا حين يبقى ثلث الليل الآخر» — متفق عليه",
            size = 12.sp, color = sk.mu, lineHeight = 19.sp
        )
    }
}

@Composable
private fun NightCol(label: String, value: String) {
    val sk = LocalSk.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Tx(label, size = 12.sp, color = sk.mu)
        Tx(value, size = 15.sp, weight = FontWeight.Medium)
    }
}
