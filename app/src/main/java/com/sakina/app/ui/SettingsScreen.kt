package com.sakina.app.ui

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.core.PrayerTimes
import com.sakina.app.core.WEEKDAYS_SHORT
import com.sakina.app.core.ar
import com.sakina.app.core.fmtDouble
import com.sakina.app.core.fmtMin
import com.sakina.app.data.Cfg
import com.sakina.app.data.Method
import com.sakina.app.data.StaticData
import java.time.LocalDate

fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
}

@Composable
fun SettingsScreen() {
    var sub by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = sub.isNotEmpty()) { sub = "" }
    val back = { sub = "" }
    when (sub) {
        "pray" -> PrayerSettings(back)
        "loc" -> LocationSettings(back)
        "alr" -> AlertSettings(back)
        "adn" -> AdhanSettings(back)
        "cal" -> CalendarSettings(back)
        "qib" -> QiblaSettings(back)
        "look" -> LookSettings(back)
        "stats" -> StatsPage(back)
        "gen" -> GeneralSettings(back)
        else -> Page(title = "الإعدادات", sub = "سكينة") {
            SkCard {
                NavRow("الصلاة والمواقيت", "طريقة الحساب والمذهب والتعديل اليدوي") { sub = "pray" }
                NavRow("الموقع", Cfg.str("city", "بغداد")) { sub = "loc" }
                NavRow("التنبيهات والأذونات", "الأذان على الصامت، التذكيرات، حالة الجدولة") { sub = "alr" }
                NavRow("صوت الأذان", "اختيار الملف، مستوى الصوت، التجربة") { sub = "adn" }
            }
            SkCard {
                NavRow("التقويم", "هجري/ميلادي، التعديل، بداية الأسبوع") { sub = "cal" }
                NavRow("القبلة", "وضع البوصلة") { sub = "qib" }
                NavRow("الإحصائيات", "متابعة أداء الصلوات") { sub = "stats" }
            }
            SkCard {
                NavRow("المظهر", "الوضع الداكن ولون التمييز") { sub = "look" }
                NavRow("عام", "نظام الساعة وعن التطبيق") { sub = "gen" }
            }
        }
    }
}

private fun summary(m: Method): String {
    val sb = StringBuilder("الفجر " + fmtDouble(m.f) + "°")
    sb.append(" · ")
    val mAng = m.m
    if (mAng != null) sb.append("المغرب " + fmtDouble(mAng) + "°")
    else if ((m.mm ?: 0.0) > 0) sb.append("المغرب +" + fmtDouble(m.mm ?: 0.0) + " د")
    else sb.append("المغرب عند الغروب")
    sb.append(" · ")
    val im = m.im
    if (im != null) sb.append("العشاء +" + fmtDouble(im) + " د") else sb.append("العشاء " + fmtDouble(m.i ?: 17.0) + "°")
    return sb.toString()
}

@Composable
private fun PrayerSettings(onBack: () -> Unit) {
    val sk = LocalSk.current
    Cfg.rev.intValue
    val sel = Cfg.int("meth", 3)
    val t = PrayerTimes.compute(LocalDate.now())
    Page("الصلاة والمواقيت", "تغيير الطريقة يعيد حساب الأذان تلقائياً", onBack) {
        SkCard("طريقة الحساب") {
            for (m in StaticData.methods) {
                val on = sel == m.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) sk.accentLight else Color.Transparent)
                        .clickable { Cfg.put("meth", m.id) }
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Tx(m.name, size = 14.sp, weight = FontWeight.Medium)
                        Tx(summary(m), size = 11.sp, color = sk.mu)
                    }
                    if (on) Icon(Icons.Filled.Check, contentDescription = "محددة", tint = sk.sage)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (sel == 99) sk.accentLight else Color.Transparent)
                    .clickable { Cfg.put("meth", 99) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Tx("مخصّصة", size = 14.sp, weight = FontWeight.Medium)
                    Tx("زوايا ودقائق من اختيارك", size = 11.sp, color = sk.mu)
                }
                if (sel == 99) Icon(Icons.Filled.Check, contentDescription = "محددة", tint = sk.sage)
            }
        }

        if (sel == 99) {
            SkCard("الحساب المخصص") {
                CustomRow("زاوية الفجر", "cf", 18.0, 0.5, 5.0, 30.0)
                CustomRow("زاوية العشاء", "ci", 17.0, 0.5, 5.0, 30.0)
                CustomRow("دقائق بعد الغروب للمغرب", "cm", 0.0, 1.0, 0.0, 30.0)
            }
        }

        SkCard("المذهب في وقت العصر") {
            Seg(
                listOf("1" to "الجمهور", "2" to "الحنفي"),
                Cfg.int("asr", 1).toString()
            ) { Cfg.put("asr", it.toInt()) }
        }

        SkCard("تعديل يدوي بالدقائق") {
            for (k in 0..5) {
                val a = Cfg.int("adj$k", 0)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Tx(PrayerTimes.NAMES[k], size = 15.sp, weight = FontWeight.Medium)
                        Tx(fmtMin(t[k]), size = 12.sp, color = sk.mu)
                    }
                    Stepper(
                        (if (a > 0) "+" else "") + ar(a),
                        { if (a > -30) Cfg.put("adj$k", a - 1) },
                        { if (a < 30) Cfg.put("adj$k", a + 1) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomRow(label: String, key: String, def: Double, step: Double, min: Double, max: Double) {
    val v = Cfg.dbl(key, def)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Tx(label, size = 14.sp, modifier = Modifier.weight(1f))
        Stepper(
            fmtDouble(v),
            { if (v - step >= min - 0.0001 || key == "cm") Cfg.putDouble(key, (v - step).coerceAtLeast(if (key == "cm") 0.0 else min)) },
            { if (v + step <= max + 0.0001) Cfg.putDouble(key, v + step) }
        )
    }
}

private fun useGps(ctx: Context) {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    var best: Location? = null
    for (p in lm.getProviders(true)) {
        val l = try {
            lm.getLastKnownLocation(p)
        } catch (e: SecurityException) {
            null
        }
        if (l != null && (best == null || l.accuracy < best.accuracy)) best = l
    }
    if (best == null) {
        toast(ctx, "تعذّر تحديد الموقع. فعّل الموقع في هاتفك، وافتح خرائط جوجل مرة ثم أعد المحاولة.")
        return
    }
    Cfg.putDouble("lat", best.latitude)
    Cfg.putDouble("lng", best.longitude)
    Cfg.put("city", "موقعي الحالي")
    toast(ctx, "تم تحديد موقعك")
}

@Composable
private fun LocationSettings(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val sk = LocalSk.current
    Cfg.rev.intValue
    val city = Cfg.str("city", "بغداد")
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) useGps(ctx) else toast(ctx, "لم يُمنح إذن الموقع. يمكنك اختيار المحافظة يدوياً.")
    }
    var manual by remember { mutableStateOf(false) }
    var mName by remember { mutableStateOf("") }
    var mLat by remember { mutableStateOf("") }
    var mLng by remember { mutableStateOf("") }

    Page("الموقع", "يُحسب الأذان والقبلة حسب موقعك", onBack) {
        SkCard("الموقع الحالي") {
            Tx(city, size = 18.sp, weight = FontWeight.Bold)
            Tx(
                "خط العرض " + fmtDouble(PrayerTimes.lat()) + " · خط الطول " + fmtDouble(PrayerTimes.lng()),
                size = 12.sp, color = sk.mu
            )
            Btn("تحديد موقعي بالـ GPS") { perm.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            Btn("إدخال إحداثيات يدوياً", filled = false) { manual = true }
        }
        SkCard("محافظات العراق") {
            for (p in StaticData.provinces) {
                val on = Cfg.str("prov", "") == p.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) sk.accentLight else Color.Transparent)
                        .clickable {
                            Cfg.putDouble("lat", p.lat)
                            Cfg.putDouble("lng", p.lng)
                            Cfg.put("city", p.city)
                            Cfg.put("prov", p.id)
                        }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Tx(p.n + " — " + p.city, size = 14.sp, modifier = Modifier.weight(1f))
                    if (on) Icon(Icons.Filled.Check, contentDescription = "محددة", tint = sk.sage)
                }
            }
        }
    }

    if (manual) {
        AlertDialog(
            onDismissRequest = { manual = false },
            title = { Tx("موقع يدوي", size = 18.sp, weight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mName, onValueChange = { mName = it }, label = { Tx("اسم المدينة", size = 13.sp) }, singleLine = true)
                    OutlinedTextField(
                        value = mLat, onValueChange = { mLat = it },
                        label = { Tx("خط العرض مثل 33.3152", size = 13.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                    )
                    OutlinedTextField(
                        value = mLng, onValueChange = { mLng = it },
                        label = { Tx("خط الطول مثل 44.3661", size = 13.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val la = mLat.trim().toDoubleOrNull()
                    val lo = mLng.trim().toDoubleOrNull()
                    if (la == null || lo == null || la < -90 || la > 90 || lo < -180 || lo > 180) {
                        toast(ctx, "الإحداثيات غير صحيحة")
                    } else {
                        Cfg.putDouble("lat", la)
                        Cfg.putDouble("lng", lo)
                        Cfg.put("city", mName.ifBlank { "موقع مخصص" })
                        Cfg.put("prov", "")
                        manual = false
                    }
                }) { Tx("حفظ", size = 15.sp) }
            },
            dismissButton = { TextButton(onClick = { manual = false }) { Tx("إلغاء", size = 15.sp) } }
        )
    }
}

@Composable
private fun CalendarSettings(onBack: () -> Unit) {
    Cfg.rev.intValue
    Page("التقويم", "", onBack) {
        SkCard("العرض") {
            Tx("التقويم الافتراضي", size = 14.sp, weight = FontWeight.Medium)
            Seg(listOf("h" to "هجري", "g" to "ميلادي"), Cfg.str("mode", "h")) { Cfg.put("mode", it) }
            Tx("بداية الأسبوع", size = 14.sp, weight = FontWeight.Medium)
            Seg(
                listOf("6" to WEEKDAYS_SHORT[6], "0" to WEEKDAYS_SHORT[0], "1" to WEEKDAYS_SHORT[1]),
                Cfg.int("first", 6).toString()
            ) { Cfg.put("first", it.toInt()) }
            SwitchRow("إظهار التاريخين في الخلية", "الهجري والميلادي معاً", Cfg.bool("both", true)) { Cfg.put("both", it) }
            SwitchRow("تمييز يوم الجمعة", "", Cfg.bool("fri", true)) { Cfg.put("fri", it) }
            SwitchRow("تمييز الأيام البيض", "١٣ و١٤ و١٥ من كل شهر هجري", Cfg.bool("bid", true)) { Cfg.put("bid", it) }
        }
        SkCard("تعديل التاريخ الهجري") {
            val a = Cfg.int("adjd", 0)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Tx("حسب رؤية الهلال في بلدك", size = 14.sp, modifier = Modifier.weight(1f))
                Stepper(
                    (if (a > 0) "+" else "") + ar(a) + " يوم",
                    { if (a > -2) Cfg.put("adjd", a - 1) },
                    { if (a < 2) Cfg.put("adjd", a + 1) }
                )
            }
        }
    }
}

@Composable
private fun QiblaSettings(onBack: () -> Unit) {
    Cfg.rev.intValue
    Page("القبلة", "", onBack) {
        SkCard("وضع البوصلة") {
            Seg(listOf("auto" to "بوصلة حيّة", "off" to "زاوية فقط"), Cfg.str("qmode", "auto")) { Cfg.put("qmode", it) }
        }
    }
}

@Composable
private fun LookSettings(onBack: () -> Unit) {
    val sk = LocalSk.current
    Cfg.rev.intValue
    Page("المظهر", "", onBack) {
        SkCard("الوضع") {
            Seg(listOf("auto" to "تلقائي", "light" to "فاتح", "dark" to "داكن"), Cfg.str("theme", "auto")) { Cfg.put("theme", it) }
        }
        SkCard("لون التمييز") {
            val opts = listOf(
                Triple("pe", "خوخي", Color(0xFFE0A57E)),
                Triple("sage", "أخضر", Color(0xFF5E8F7E)),
                Triple("rose", "وردي", Color(0xFFD98F9B)),
                Triple("gold", "ذهبي", Color(0xFFD4AC5B))
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for ((id, name, col) in opts) {
                    val on = Cfg.str("acc", "pe") == id
                    Column(
                        Modifier.clickable { Cfg.put("acc", id) }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(col),
                            contentAlignment = Alignment.Center
                        ) { if (on) Icon(Icons.Filled.Check, contentDescription = "محدد", tint = Color(0xFF1B2543)) }
                        Tx(name, size = 12.sp, weight = if (on) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        SkCard("الرئيسية") {
            SwitchRow("بطاقة الثلث الأخير من الليل", "تظهر أسفل مواقيت اليوم", Cfg.bool("hmNt", true)) { Cfg.put("hmNt", it) }
        }
    }
}

@Composable
private fun GeneralSettings(onBack: () -> Unit) {
    val sk = LocalSk.current
    Cfg.rev.intValue
    Page("عام", "", onBack) {
        SkCard("الوقت") {
            SwitchRow("نظام ٢٤ ساعة", "", Cfg.int("h24", 0) == 1) { Cfg.put("h24", if (it) 1 else 0) }
        }
        SkCard("عن التطبيق") {
            Tx("سكينة — مواقيت الصلاة والأذان", size = 15.sp, weight = FontWeight.Medium)
            Tx("الإصدار ١٫٠", size = 13.sp, color = sk.mu)
            Tx(
                "الأذان يُجدول عبر منبّه النظام الدقيق فيعمل حتى لو أُغلق التطبيق، وتُعاد الجدولة بعد إعادة تشغيل الهاتف. لا يمكن لأي تطبيق تشغيل الأذان والهاتف مطفأ تماماً.",
                size = 12.sp, color = sk.mu, lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun StatsPage(onBack: () -> Unit) {
    val sk = LocalSk.current
    Cfg.rev.intValue
    val today = LocalDate.now()
    fun cnt(d: LocalDate): Int = Integer.bitCount(Cfg.int("done_$d", 0) and 31)

    var streak = 0
    var d = if (cnt(today) == 5) today else today.minusDays(1)
    while (cnt(d) == 5 && streak < 3650) {
        streak++
        d = d.minusDays(1)
    }
    var month = 0
    for (i in 1..today.dayOfMonth) month += cnt(today.withDayOfMonth(i))
    val last7 = (6 downTo 0).map { today.minusDays(it.toLong()) }

    Page("الإحصائيات", "تُسجَّل عند الضغط على دائرة الصلاة في الرئيسية", onBack) {
        SkCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatBox("اليوم", ar(cnt(today)) + " / ٥")
                StatBox("أيام متتالية", ar(streak))
                StatBox("هذا الشهر", ar(month) + " / " + ar(today.dayOfMonth * 5))
            }
        }
        SkCard("آخر ٧ أيام") {
            Row(
                Modifier.fillMaxWidth().height(130.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                for (day in last7) {
                    val c = cnt(day)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Tx(ar(c), size = 12.sp, color = sk.mu)
                        Box(
                            Modifier
                                .padding(vertical = 4.dp)
                                .size(width = 28.dp, height = (8 + c * 16).dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (c == 5) sk.sage else sk.accent)
                        )
                        Tx(WEEKDAYS_SHORT[day.dayOfWeek.value % 7], size = 10.sp, color = sk.mu, align = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String) {
    val sk = LocalSk.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Tx(value, size = 22.sp, weight = FontWeight.Bold)
        Tx(label, size = 12.sp, color = sk.mu)
    }
}
