package com.sakina.app.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.core.PrayerTimes
import com.sakina.app.core.Qibla
import com.sakina.app.core.ar
import com.sakina.app.data.Cfg
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen() {
    val ctx = LocalContext.current
    val sk = LocalSk.current
    Cfg.rev.intValue
    val lat = PrayerTimes.lat()
    val lng = PrayerTimes.lng()
    val bearing = Qibla.bearing(lat, lng).toFloat()
    val dist = Qibla.distanceKm(lat, lng).roundToInt()
    val auto = Cfg.str("qmode", "auto") == "auto"

    var heading by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(auto, lat, lng) {
        if (!auto) return@DisposableEffect onDispose { }
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            hasSensor = false
            return@DisposableEffect onDispose { }
        }
        hasSensor = true
        val decl = try {
            GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
        } catch (e: Exception) {
            0f
        }
        val rot = FloatArray(9)
        val ori = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                SensorManager.getOrientation(rot, ori)
                val az = (Math.toDegrees(ori[0].toDouble()).toFloat() + decl + 360f) % 360f
                val d = ((az - heading + 540f) % 360f) - 180f
                heading = (heading + d * 0.25f + 360f) % 360f
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val live = auto && hasSensor
    val shown = if (live) heading else 0f
    val diff = ((bearing - shown + 540f) % 360f) - 180f
    val aligned = live && abs(diff) < 3f
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(aligned) {
        if (aligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Page(title = "القبلة", sub = Cfg.str("city", "بغداد")) {
        SkCard {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxSize().rotate(-shown)) {
                            val ringColor = sk.mu
                            Canvas(Modifier.fillMaxSize()) {
                                val c = center
                                val r = size.minDimension / 2
                                drawCircle(ringColor, radius = r - 2.dp.toPx(), style = Stroke(2.dp.toPx()))
                                for (i in 0 until 72) {
                                    val a = Math.toRadians(i * 5.0)
                                    val l = if (i % 9 == 0) 16.dp.toPx() else 8.dp.toPx()
                                    val s = Offset(c.x + (r - l) * sin(a).toFloat(), c.y - (r - l) * cos(a).toFloat())
                                    val e = Offset(c.x + (r - 3.dp.toPx()) * sin(a).toFloat(), c.y - (r - 3.dp.toPx()) * cos(a).toFloat())
                                    drawLine(ringColor, s, e, strokeWidth = 2.dp.toPx())
                                }
                            }
                            Tx("ش", Modifier.align(Alignment.TopCenter).padding(top = 22.dp), size = 18.sp, weight = FontWeight.Bold, color = sk.accent)
                            Tx("ج", Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp), size = 16.sp, color = sk.mu)
                            Tx("ق", Modifier.align(Alignment.CenterEnd).padding(end = 22.dp), size = 16.sp, color = sk.mu)
                            Tx("غ", Modifier.align(Alignment.CenterStart).padding(start = 22.dp), size = 16.sp, color = sk.mu)
                            Box(Modifier.fillMaxSize().rotate(bearing), contentAlignment = Alignment.TopCenter) {
                                Box(
                                    Modifier
                                        .padding(top = 40.dp)
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF1B1B1B)),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Box(
                                        Modifier
                                            .padding(top = 8.dp)
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(Color(0xFFD4AC5B))
                                    )
                                }
                            }
                        }
                        val ptr = sk.accent
                        Canvas(Modifier.fillMaxSize()) {
                            val c = center
                            val p = Path()
                            p.moveTo(c.x - 10.dp.toPx(), 0f)
                            p.lineTo(c.x + 10.dp.toPx(), 0f)
                            p.lineTo(c.x, 18.dp.toPx())
                            p.close()
                            drawPath(p, ptr)
                        }
                    }
                }
            }
            Tx(
                if (aligned) "أنت تواجه القبلة" else "اتجاه القبلة " + ar(bearing.roundToInt()) + "° من الشمال",
                size = 17.sp, weight = FontWeight.Bold,
                color = if (aligned) sk.sage else sk.ink,
                modifier = Modifier.fillMaxWidth(), align = TextAlign.Center
            )
            Tx(
                "المسافة إلى الكعبة: " + ar(dist) + " كم",
                size = 13.sp, color = sk.mu, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center
            )
        }
        if (!auto) {
            SkCard { Tx("وضع البوصلة مُعطّل. الدرجة أعلاه تقاس من الشمال، والكعبة تظهر على القرص عند هذه الزاوية.", size = 13.sp, color = sk.mu) }
        } else if (!hasSensor) {
            SkCard { Tx("لا يوجد حسّاس بوصلة في هذا الهاتف. استعمل الدرجة المكتوبة أعلاه مع بوصلة خارجية.", size = 13.sp, color = sk.mu) }
        } else {
            SkCard { Tx("ضع الهاتف أفقياً ومسطّحاً وأبعده عن المعادن والمغناطيس. حرّكه على شكل ٨ لمعايرة الحسّاس إن بدت القراءة غير دقيقة.", size = 13.sp, color = sk.mu, lineHeight = 20.sp) }
        }
    }
}
