package com.sakina.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.webkit.WebViewAssetLoader
import com.sakina.app.core.PrayerTimes
import com.sakina.app.core.fmtMin
import com.sakina.app.data.Cfg
import com.sakina.app.notify.AdhanService
import com.sakina.app.notify.Channels
import com.sakina.app.notify.Notifier
import com.sakina.app.notify.Scheduler
import com.sakina.app.widget.NextPrayerWidget
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * الواجهة هي لوحة «سكينة — بعد الفحص» نفسها (assets/index.html) داخل WebView،
 * والجزء الأصلي هنا يتولى الأذان والمنبّهات والإشعارات الحقيقية.
 */
class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var geoCallback: GeolocationPermissions.Callback? = null
    private var geoOrigin: String? = null
    private var pickSlot = AdhanService.ADHAN_GEN

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val locLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            geoCallback?.invoke(geoOrigin, ok, false)
            geoCallback = null
        }

    private val picker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) copyAdhan(uri)
            js("window.onNativeResume&&onNativeResume()")
        }

    private fun js(code: String) {
        runOnUiThread { if (::web.isInitialized) web.evaluateJavascript(code, null) }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cfg.init(this)
        Channels.ensure(this)
        Scheduler.scheduleNext(this)

        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this)
        web.setBackgroundColor(Color.parseColor("#F7F2EA"))
        setContentView(web)

        val st = web.settings
        st.javaScriptEnabled = true
        st.domStorageEnabled = true
        st.mediaPlaybackRequiresUserGesture = false
        st.allowFileAccess = false
        st.allowContentAccess = false
        st.setGeolocationEnabled(true)
        st.textZoom = 100

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    callback.invoke(origin, true, false)
                } else {
                    geoOrigin = origin
                    geoCallback = callback
                    locLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            }
        }
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("(window.nativeBack&&nativeBack())===true") { r ->
                    if (r != "true") moveTaskToBack(true)
                }
            }
        })

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        js("window.onNativeResume&&onNativeResume()")
    }

    private fun copyAdhan(uri: Uri) {
        val f = File(filesDir, pickSlot)
        try {
            contentResolver.openInputStream(uri)?.use { input ->
                f.outputStream().use { out -> input.copyTo(out) }
            }
            // نتأكد أن الملف صوت صالح
            val mp = MediaPlayer()
            try {
                mp.setDataSource(f.absolutePath)
                mp.prepare()
            } finally {
                mp.release()
            }
            Toast.makeText(this, "تم حفظ ملف الأذان", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            f.delete()
            Toast.makeText(this, "الملف غير صالح كصوت", Toast.LENGTH_LONG).show()
        }
    }

    private fun nextLabel(): String {
        val ev = Scheduler.events().firstOrNull { it.at > System.currentTimeMillis() } ?: return ""
        val name = when (ev.type) {
            "adhan" -> "أذان " + PrayerTimes.NAMES[ev.k]
            "pre" -> "تذكير قبل " + PrayerTimes.NAMES[ev.k]
            "after" -> "تذكير بعد " + PrayerTimes.NAMES[ev.k]
            "duha" -> "صلاة الضحى"
            "adkM" -> "أذكار الصباح"
            "adkE" -> "أذكار المساء"
            "witr" -> "صلاة الوتر"
            else -> ev.type
        }
        val dt = Instant.ofEpochMilli(ev.at).atZone(ZoneId.systemDefault())
        val today = LocalDate.now()
        val day = when (dt.toLocalDate()) {
            today -> "اليوم"
            today.plusDays(1) -> "غداً"
            else -> "لاحقاً"
        }
        return name + " · " + day + " " + fmtMin((dt.hour * 60 + dt.minute).toDouble())
    }

    inner class Bridge {
        private val doubles = setOf("lat", "lng", "mf", "mm1", "mmm", "mi", "mim")

        /** تستقبل إعدادات اللوحة وتجدول الأذان */
        @JavascriptInterface
        fun sync(json: String) {
            try {
                val o = JSONObject(json)
                val it = o.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    val v = o.get(k)
                    when {
                        k in doubles -> Cfg.putDouble(k, (v as Number).toDouble())
                        v is Boolean -> Cfg.put(k, v)
                        v is Number -> Cfg.put(k, v.toInt())
                        else -> Cfg.put(k, v.toString())
                    }
                }
                Scheduler.scheduleNext(applicationContext)
                NextPrayerWidget.refresh(applicationContext)
            } catch (e: Exception) {
            }
        }

        @JavascriptInterface
        fun notifEnabled(): Boolean = NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled()

        @JavascriptInterface
        fun requestNotif() {
            runOnUiThread {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotifSettings()
                }
            }
        }

        @JavascriptInterface
        fun openNotifSettings() {
            runOnUiThread {
                val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                startActivity(i)
            }
        }

        @JavascriptInterface
        fun openBattery() {
            runOnUiThread {
                try {
                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "افتح إعدادات الهاتف ← البطارية ← سكينة ← بدون قيود", Toast.LENGTH_LONG).show()
                }
            }
        }

        @JavascriptInterface
        fun status(): String {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val o = JSONObject()
            o.put("notif", NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled())
            o.put("batt", pm.isIgnoringBatteryOptimizations(packageName))
            o.put("next", nextLabel())
            return o.toString()
        }

        @JavascriptInterface
        fun testAdhan() {
            val k = PrayerTimes.surrounding(System.currentTimeMillis()).first
            Notifier.startAdhan(applicationContext, k)
        }

        @JavascriptInterface
        fun stopAdhan() {
            startService(Intent(this@MainActivity, AdhanService::class.java).setAction(AdhanService.ACTION_STOP))
        }

        @JavascriptInterface
        fun hasCustom(slot: String): Boolean {
            val f = File(filesDir, if (slot == "fajr") AdhanService.ADHAN_FAJR else AdhanService.ADHAN_GEN)
            return f.exists() && f.length() > 0
        }

        @JavascriptInterface
        fun clearCustom(slot: String) {
            File(filesDir, if (slot == "fajr") AdhanService.ADHAN_FAJR else AdhanService.ADHAN_GEN).delete()
        }

        @JavascriptInterface
        fun pickAdhan(slot: String) {
            runOnUiThread {
                pickSlot = if (slot == "fajr") AdhanService.ADHAN_FAJR else AdhanService.ADHAN_GEN
                picker.launch(arrayOf("audio/*"))
            }
        }

        @JavascriptInterface
        fun setBars(statusHex: String, navHex: String, darkTheme: Boolean) {
            runOnUiThread {
                try {
                    window.statusBarColor = Color.parseColor(statusHex)
                    window.navigationBarColor = Color.parseColor(navHex)
                    val c = WindowCompat.getInsetsController(window, window.decorView)
                    c.isAppearanceLightStatusBars = false
                    c.isAppearanceLightNavigationBars = !darkTheme
                } catch (e: Exception) {
                }
            }
        }
    }
}
