package com.sakina.app.data

import android.content.Context
import android.content.SharedPreferences

/** مخزن الإعدادات الأصلي. تملؤه اللوحة (الواجهة) عبر الجسر، ويقرؤه الأذان والإشعارات. */
object Cfg {
    private lateinit var sp: SharedPreferences

    fun init(ctx: Context) {
        if (!::sp.isInitialized) {
            sp = ctx.applicationContext.getSharedPreferences("sakina", Context.MODE_PRIVATE)
        }
    }

    fun int(k: String, d: Int): Int =
        try { sp.getInt(k, d) } catch (e: ClassCastException) { d }

    fun bool(k: String, d: Boolean): Boolean =
        try { sp.getBoolean(k, d) } catch (e: ClassCastException) { d }

    fun str(k: String, d: String): String =
        try { sp.getString(k, d) ?: d } catch (e: ClassCastException) { d }

    fun dbl(k: String, d: Double): Double =
        try { (sp.getString(k, null) ?: return d).toDouble() } catch (e: Exception) { d }

    fun put(k: String, v: Int) { sp.edit().putInt(k, v).apply() }
    fun put(k: String, v: Boolean) { sp.edit().putBoolean(k, v).apply() }
    fun put(k: String, v: String) { sp.edit().putString(k, v).apply() }
    fun putDouble(k: String, v: Double) { sp.edit().putString(k, v.toString()).apply() }
}
