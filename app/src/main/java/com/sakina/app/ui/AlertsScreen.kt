package com.sakina.app.ui

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.sakina.app.core.PrayerTimes
import com.sakina.app.core.ar
import com.sakina.app.core.fmtMin
import com.sakina.app.data.Cfg
import com.sakina.app.notify.AdhanService
import com.sakina.app.notify.Notifier
import com.sakina.app.notify.Scheduler
import kotlinx.coroutines.delay
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun evLabel(type: String, k: Int): String = when (type) {
    "adhan" -> "أذان " + PrayerTimes.NAMES[k]
    "pre" -> "تذكير قبل " + PrayerTimes.NAMES[k]
    "after" -> "تذكير بعد " + PrayerTimes.NAMES[k]
    "duha" -> "صلاة الضحى"
    "adkM" -> "أذكار الصباح"
    "adkE" -> "أذكار المساء"
    "witr" -> "صلاة الوتر"
    else -> type
}

@Composable
fun AlertSettings(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val sk = LocalSk.current
    Cfg.rev.intValue
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            tick++
        }
    }
    val refresh = tick

    val notifOn = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    val battOk = pm.isIgnoringBatteryOptimizations(ctx.packageName)
    var help by remember { mutableStateOf(false) }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val t = PrayerTimes.compute(today)
    val nextEv = Scheduler.events().firstOrNull { it.at > System.currentTimeMillis() }
    val nextText = if (nextEv == null) {
        "لا يوجد تنبيه مجدول"
    } else {
        val dt = Instant.ofEpochMilli(nextEv.at).atZone(zone)
        val day = when (dt.toLocalDate()) {
            today -> "اليوم"
            today.plusDays(1) -> "غداً"
            else -> "لاحقاً"
        }
        evLabel(nextEv.type, nextEv.k) + " · " + day + " " + fmtMin((dt.hour * 60 + dt.minute).toDouble())
    }

    Page("التنبيهات والأذونات", "تحكّم بكيفية تنبيهك لكل صلاة", onBack) {
        SkCard("الأذان على الصامت") {
            SwitchRow(
                "الأذان حتى في الوضع الصامت",
                "يُشغَّل الصوت كمنبّه فيُسمع رغم الصامت",
                Cfg.bool("byp", true)
            ) { Cfg.put("byp", it) }
            SwitchRow(
                "رفع صوت المنبّه تلقائياً",
                "إذا كان منخفضاً يُرفع مؤقتاً أثناء الأذان ثم يعود",
                Cfg.bool("boost", true)
            ) { Cfg.put("boost", it) }
            SwitchRow("الاهتزاز مع الأذان", "", Cfg.bool("vibn", true)) { Cfg.put("vibn", it) }
            Tx(
                "لا يمكن لأي تطبيق تشغيل الأذان والهاتف مطفأ تماماً. وبعد تشغيله تُعاد الجدولة تلقائياً.",
                size = 12.sp, color = sk.mu, lineHeight = 19.sp
            )
        }

        SkCard("نمط الأذان لكل صلاة") {
            for (k in PrayerTimes.PRAYERS) {
                val on = Cfg.bool("a$k", true)
                SwitchRow(PrayerTimes.NAMES[k], fmtMin(t[k]), on) { Cfg.put("a$k", it) }
                if (on) {
                    Seg(
                        listOf("full" to "أذان كامل", "note" to "إشعار فقط", "mute" to "صامت"),
                        Cfg.str("m$k", "full")
                    ) { Cfg.put("m$k", it) }
                }
            }
            Tx("أذان كامل: يؤذن بالصوت · إشعار فقط: نغمة قصيرة · صامت: إشعار بلا صوت.", size = 12.sp, color = sk.mu)
        }

        SkCard("قبل الصلاة وبعدها") {
            SwitchRow("التنبيه عند وقت الأذان", "", Cfg.bool("atime", true)) { Cfg.put("atime", it) }
            Tx("تذكير قبل الصلاة", size = 14.sp, weight = FontWeight.Medium)
            Seg(
                listOf("0" to "بدون", "5" to "٥ د", "10" to "١٠ د", "15" to "١٥ د", "30" to "٣٠ د"),
                Cfg.int("before", 10).toString()
            ) { Cfg.put("before", it.toInt()) }
            SwitchRow("تذكير بعد الأذان", "بعد ٢٠ دقيقة: هل صلّيتَ؟", Cfg.bool("after", false)) { Cfg.put("after", it) }
            SwitchRow("نغمة للتذكيرات", "إيقافها يجعل التذكيرات صامتة", Cfg.bool("snd", true)) { Cfg.put("snd", it) }
        }

        SkCard("تنبيهات إضافية") {
            SwitchRow("صلاة الضحى", "بعد الشروق بربع ساعة", Cfg.bool("duha", false)) { Cfg.put("duha", it) }
            SwitchRow("صلاة الوتر", "عند منتصف الليل", Cfg.bool("wit", false)) { Cfg.put("wit", it) }
            SwitchRow("أذكار الصباح", "بعد الفجر بنصف ساعة", Cfg.bool("rmM", true)) { Cfg.put("rmM", it) }
            SwitchRow("أذكار المساء", "بعد العصر بنصف ساعة", Cfg.bool("rmE", true)) { Cfg.put("rmE", it) }
        }

        SkCard("شكل الإشعار") {
            SwitchRow("الظهور من أعلى الشاشة", "إشعار منبثق عند وقت الأذان", Cfg.bool("heads", true)) { Cfg.put("heads", it) }
            SwitchRow("الظهور على شاشة القفل", "", Cfg.bool("lockN", true)) { Cfg.put("lockN", it) }
            SwitchRow("زر «إيقاف الأذان»", "يوقف الصوت ويبقى الإشعار في القائمة", Cfg.bool("stopB", true)) { Cfg.put("stopB", it) }
            Tx("بعض هواتف أندرويد تحتفظ بإعدادات القنوات؛ إن لم يظهر الإشعار منبثقاً فافتح إعدادات الإشعارات وفعّل «الظهور المنبثق» لقناة الأذان.", size = 12.sp, color = sk.mu, lineHeight = 19.sp)
        }

        SkCard("الحالة والأذونات") {
            StatusRow("الإشعارات", if (notifOn) "مفعّلة" else "متوقفة", notifOn)
            StatusRow("استثناء توفير البطارية", if (battOk) "مفعّل" else "يُنصح بالتفعيل", battOk)
            StatusRow("التنبيه القادم", nextText, nextEv != null)
            Btn("فتح إعدادات الإشعارات") {
                val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(i)
            }
            Btn("استثناء من توفير البطارية", filled = false) {
                try {
                    ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                    toast(ctx, "افتح إعدادات الهاتف ← البطارية ← سكينة ← بدون قيود")
                }
            }
            Btn("تجربة الأذان الآن", filled = false) {
                Notifier.startAdhan(ctx, PrayerTimes.surrounding(System.currentTimeMillis()).first)
            }
            Btn("إصلاح مشاكل الإشعارات", filled = false) { help = true }
        }
    }

    if (help) {
        AlertDialog(
            onDismissRequest = { help = false },
            title = { Tx("إصلاح مشاكل الإشعارات", size = 18.sp, weight = FontWeight.Bold) },
            text = {
                Tx(
                    "١) اسمح بالإشعارات للتطبيق.\n" +
                        "٢) استثنِ التطبيق من توفير البطارية (بدون قيود).\n" +
                        "٣) في إعدادات قناة «الأذان» فعّل الظهور المنبثق.\n" +
                        "٤) في بعض الهواتف (شاومي/أوبو/فيفو/هواوي) فعّل «التشغيل التلقائي» وثبّت التطبيق في قائمة التطبيقات الحديثة.\n" +
                        "٥) تأكد أن صوت المنبّه في الهاتف غير مكتوم.\n" +
                        "٦) إن بقيت المشكلة جرّب «تجربة الأذان الآن» وأخبرني بما يحدث.",
                    size = 13.sp, lineHeight = 22.sp
                )
            },
            confirmButton = { TextButton(onClick = { help = false }) { Tx("حسناً", size = 15.sp) } }
        )
    }
}

@Composable
private fun StatusRow(label: String, value: String, good: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Tx(label, size = 14.sp, modifier = Modifier.weight(1f))
        Chip(value, good)
    }
}

@Composable
fun AdhanSettings(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val sk = LocalSk.current
    Cfg.rev.intValue
    var slot by remember { mutableStateOf(AdhanService.ADHAN_GEN) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    File(ctx.filesDir, slot).outputStream().use { out -> input.copyTo(out) }
                }
                Cfg.put("sndv", System.currentTimeMillis().toString())
                toast(ctx, "تم حفظ ملف الأذان")
            } catch (e: Exception) {
                toast(ctx, "تعذّر قراءة الملف")
            }
        }
    }
    Cfg.str("sndv", "")
    val genFile = File(ctx.filesDir, AdhanService.ADHAN_GEN)
    val fajrFile = File(ctx.filesDir, AdhanService.ADHAN_FAJR)
    var vol by remember { mutableFloatStateOf(Cfg.int("vol", 80).toFloat()) }

    Page("صوت الأذان", "اختر الأذان الذي تحبه من ملفات هاتفك", onBack) {
        SkCard("ملف الأذان") {
            Tx(
                "الصوت الافتراضي نغمة بسيطة مؤقتة. اختر ملف الأذان (mp3 أو غيره) من هاتفك ليُستعمل في كل الصلوات.",
                size = 12.sp, color = sk.mu, lineHeight = 19.sp
            )
            StatusRow("الأذان العام", if (genFile.exists() && genFile.length() > 0) "ملفك المخصص" else "الافتراضي", genFile.exists() && genFile.length() > 0)
            Btn("اختيار ملف الأذان العام") {
                slot = AdhanService.ADHAN_GEN
                picker.launch(arrayOf("audio/*"))
            }
            if (genFile.exists()) {
                Btn("حذف الملف المخصص", filled = false) { genFile.delete(); Cfg.put("sndv", System.currentTimeMillis().toString()) }
            }
        }
        SkCard("أذان الفجر") {
            SwitchRow("أذان خاص بالفجر", "يُستعمل ملف الفجر إن اخترته، وإلا الأذان العام", Cfg.bool("fajrAdn", true)) { Cfg.put("fajrAdn", it) }
            StatusRow("ملف الفجر", if (fajrFile.exists() && fajrFile.length() > 0) "ملفك المخصص" else "غير محدد", fajrFile.exists() && fajrFile.length() > 0)
            Btn("اختيار ملف أذان الفجر", filled = false) {
                slot = AdhanService.ADHAN_FAJR
                picker.launch(arrayOf("audio/*"))
            }
            if (fajrFile.exists()) {
                Btn("حذف ملف الفجر", filled = false) { fajrFile.delete(); Cfg.put("sndv", System.currentTimeMillis().toString()) }
            }
        }
        SkCard("مستوى الصوت") {
            Tx(ar(vol.toInt()) + "٪", size = 15.sp, weight = FontWeight.Medium)
            Slider(
                value = vol,
                onValueChange = { vol = it },
                onValueChangeFinished = { Cfg.put("vol", vol.toInt()) },
                valueRange = 10f..100f
            )
            Tx("منفصل عن صوت الوسائط، ويتبع صوت المنبّه في الهاتف.", size = 12.sp, color = sk.mu)
        }
        SkCard("تجربة") {
            Btn("تجربة الأذان الآن") {
                Notifier.startAdhan(ctx, PrayerTimes.surrounding(System.currentTimeMillis()).first)
            }
            Tx("سيظهر إشعار فيه زر «إيقاف الأذان».", size = 12.sp, color = sk.mu)
        }
    }
}
