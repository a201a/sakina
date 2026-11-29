package com.sakina.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf

/** مخزن الإعدادات الوحيد. أي تغيير يزيد rev فتتحدث الواجهة تلقائياً. */
object Cfg {
    private lateinit var sp: SharedPreferences
    val rev = mutableIntStateOf(0)

    fun init(ctx: Context) {
        if (!::sp.isInitialized) {
            sp = ctx.applicationContext.getSharedPreferences("sakina", Context.MODE_PRIVATE)
        }
    }

    fun int(k: String, d: Int): Int {
        rev.intValue
        return try { sp.getInt(k, d) } catch (e: ClassCastException) { d }
    }

    fun bool(k: String, d: Boolean): Boolean {
        rev.intValue
        return try { sp.getBoolean(k, d) } catch (e: ClassCastException) { d }
    }

    fun str(k: String, d: String): String {
        rev.intValue
        return try { sp.getString(k, d) ?: d } catch (e: ClassCastException) { d }
    }

    fun dbl(k: String, d: Double): Double {
        rev.intValue
        return try { (sp.getString(k, null) ?: return d).toDouble() } catch (e: Exception) { d }
    }

    fun put(k: String, v: Int) { sp.edit().putInt(k, v).apply(); rev.intValue++ }
    fun put(k: String, v: Boolean) { sp.edit().putBoolean(k, v).apply(); rev.intValue++ }
    fun put(k: String, v: String) { sp.edit().putString(k, v).apply(); rev.intValue++ }
    fun putDouble(k: String, v: Double) { sp.edit().putString(k, v.toString()).apply(); rev.intValue++ }
    fun remove(k: String) { sp.edit().remove(k).apply(); rev.intValue++ }
}
