package com.sakina.app.core

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Qibla {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262
    private const val RAD = PI / 180.0

    /** زاوية القبلة بالدرجات من الشمال الحقيقي (0..360) */
    fun bearing(lat: Double, lng: Double): Double {
        val p1 = lat * RAD
        val p2 = KAABA_LAT * RAD
        val dl = (KAABA_LNG - lng) * RAD
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return (atan2(y, x) / RAD + 360) % 360
    }

    fun distanceKm(lat: Double, lng: Double): Double {
        val p1 = lat * RAD
        val p2 = KAABA_LAT * RAD
        val dp = (KAABA_LAT - lat) * RAD
        val dl = (KAABA_LNG - lng) * RAD
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 6371.0 * 2 * asin(sqrt(a))
    }
}
